// @ts-check

/**
 * @typedef {{ type: string, parent?: AstNode, [key: string]: any }} AstNode
 * @typedef {{ filename: string, report: (d: { node: AstNode, message: string }) => void }} RuleContext
 */

const MESSAGE =
  "Render this entity property through its entity property renderer (<Entity><Property>, <Entity>DisplayName, <Entity><SubPage>Title) instead of reading the field here.";

/**
 * Oxlint JS plugins have no type information: a file that imports from `generated/open-api` handles entities,
 * and every member read in it counts as an entity property.
 */
const ENTITY_IMPORT_SOURCE = "generated/open-api";

const EXEMPT_ROOTS = new Set(["props", "field", "i18n"]);
const EXEMPT_PROPERTIES = new Set(["children", "length"]);
/** Fields of an error, a server error response, a rejection of the server and a Zod issue are interpolated by the error translation. */
const EXEMPT_INTERPOLATION_ROOTS = new Set(["error", "issue", "rejection", "response"]);
/** `defaultValue` is the fallback of an enum label: `t(enumTranslationKeys(book.status, "BookStatus"), { defaultValue: book.status })`. */
const EXEMPT_INTERPOLATION_KEYS = new Set(["count", "defaultValue"]);
/** Tests render fixtures, stories render examples; neither is a page of the frontend. */
const EXEMPT_FILE = /\.(test|spec|stories)\.[cm]?[jt]sx?$/;
const DISPLAYED_ATTRIBUTES = new Set(["alt", "aria-label", "title"]);
const EQUALITY_OPERATORS = new Set(["===", "!==", "==", "!="]);
const RENDERER_FACTORY = "entityPropertyRenderer";
const FUNCTION_TYPES = new Set(["ArrowFunctionExpression", "FunctionDeclaration", "FunctionExpression"]);

/**
 * @param {AstNode | undefined | null} node
 * @returns {string | null}
 */
function identifierName(node) {
  return node?.type === "Identifier" && typeof node.name === "string" ? node.name : null;
}

/**
 * @param {AstNode} memberExpression
 * @returns {AstNode}
 */
function rootObject(memberExpression) {
  let current = memberExpression;
  while (current.type === "MemberExpression") {
    current = current.object;
  }
  return current;
}

/**
 * The member expressions whose value `expression` displays as is.
 *
 * @param {AstNode | undefined | null} expression
 * @returns {AstNode[]}
 */
function rawPropertyReads(expression) {
  if (!expression) return [];
  switch (expression.type) {
    case "ChainExpression":
    case "TSAsExpression":
    case "TSNonNullExpression":
    case "TSSatisfiesExpression":
      return rawPropertyReads(expression.expression);
    case "LogicalExpression":
      // `book.archived && <Badge />` renders nothing for a boolean left side, so only `??` and `||` display it.
      return expression.operator === "&&"
        ? rawPropertyReads(expression.right)
        : [...rawPropertyReads(expression.left), ...rawPropertyReads(expression.right)];
    case "ConditionalExpression":
      // `book.title !== null ? book.title : "–"` displays the field in either branch; the test itself displays nothing.
      return [...rawPropertyReads(expression.consequent), ...rawPropertyReads(expression.alternate)];
    case "BinaryExpression":
      // `"Zug " + turn.number` displays the field; `turn.player + 1` computes a new value.
      return isStringConcatenation(expression) ? [...rawPropertyReads(expression.left), ...rawPropertyReads(expression.right)] : [];
    case "TemplateLiteral":
      return (expression.expressions ?? []).flatMap(rawPropertyReads);
    case "MemberExpression":
      return isExemptRead(expression) ? [] : [expression];
    default:
      return [];
  }
}

/**
 * @param {AstNode} expression
 * @returns {boolean}
 */
function isStringConcatenation(expression) {
  if (expression.operator !== "+") return false;
  return [expression.left, expression.right].some(
    /** @param {AstNode} side */
    (side) => side?.type === "TemplateLiteral" || (side?.type === "Literal" && typeof side.value === "string") || (side?.type === "BinaryExpression" && isStringConcatenation(side)),
  );
}

/**
 * @param {AstNode} memberExpression
 * @returns {boolean}
 */
function isExemptRead(memberExpression) {
  if (memberExpression.computed === true) return true;
  const property = identifierName(memberExpression.property);
  if (property !== null && EXEMPT_PROPERTIES.has(property)) return true;
  // Only the direct read: `props.children` displays a prop, `props.book.title` a field of the entity in that prop.
  const object = identifierName(memberExpression.object);
  return object !== null && EXEMPT_ROOTS.has(object);
}

/**
 * `t(…)` and `<x>.t(…)`.
 *
 * @param {AstNode | undefined | null} node
 * @returns {boolean}
 */
function isTranslationCall(node) {
  if (node?.type !== "CallExpression") return false;
  const callee = node.callee;
  if (identifierName(callee) === "t") return true;
  return callee?.type === "MemberExpression" && callee.computed !== true && identifierName(callee.property) === "t";
}

/**
 * @param {AstNode} property
 * @returns {boolean}
 */
function isExemptInterpolationProperty(property) {
  if (property.type !== "Property" || property.computed === true) return false;
  const key = identifierName(property.key);
  return key !== null && EXEMPT_INTERPOLATION_KEYS.has(key);
}

/**
 * A null check that only picks between two fixed texts (`address == null ? t("capture") : t("edit")`) displays no field;
 * the exempt keys `count` and `defaultValue` count as fixed text here too.
 *
 * @param {AstNode | undefined | null} node
 * @returns {boolean}
 */
function isInterpolatingTranslationCall(node) {
  if (!isTranslationCall(node)) return false;
  const options = node?.arguments?.[1];
  if (!options || options.type === "Literal") return false;
  if (options.type !== "ObjectExpression") return true;
  return (options.properties ?? []).some(
    /** @param {AstNode} property */
    (property) => !isExemptInterpolationProperty(property),
  );
}

/**
 * @param {AstNode | undefined | null} node
 * @returns {boolean}
 */
function isNullish(node) {
  if (!node) return false;
  if (node.type === "Literal" && node.value === null && node.raw === "null") return true;
  return identifierName(node) === "undefined";
}

/**
 * The member reads a test compares with `null` or `undefined`, also inside `a.b === undefined || a.b === null`.
 *
 * @param {AstNode | undefined | null} test
 * @returns {AstNode[]}
 */
function nullCheckedReads(test) {
  if (test?.type === "LogicalExpression") return [...nullCheckedReads(test.left), ...nullCheckedReads(test.right)];
  if (test?.type !== "BinaryExpression" || !EQUALITY_OPERATORS.has(test.operator)) return [];
  if (isNullish(test.right)) return rawPropertyReads(test.left);
  if (isNullish(test.left)) return rawPropertyReads(test.right);
  return [];
}

/**
 * @param {AstNode | undefined | null} callee
 * @returns {boolean}
 */
function isRendererFactory(callee) {
  if (!callee) return false;
  if (identifierName(callee) === RENDERER_FACTORY) return true;
  return callee.type === "CallExpression" && isRendererFactory(callee.callee);
}

/**
 * Every read inside the arguments of `entityPropertyRenderer("book")<Book>({ … })` belongs to the renderer.
 *
 * @param {AstNode} node
 * @returns {boolean}
 */
function isInsideRenderer(node) {
  for (let current = node.parent; current; current = current.parent) {
    if (current.type === "CallExpression" && isRendererFactory(current.callee)) return true;
  }
  return false;
}

/**
 * The sentence of one variant of a message union, `switch (note.type) { case "runs-cut": return t("…", { limit: note.limit }); }`,
 * interpolates the payload of that message; the message has no entity property renderer.
 *
 * @param {AstNode} read
 * @returns {boolean}
 */
function isMessageVariantField(read) {
  const root = identifierName(rootObject(read));
  if (root === null) return false;
  for (let current = read.parent; current && !FUNCTION_TYPES.has(current.type); current = current.parent) {
    if (current.type !== "SwitchStatement") continue;
    const discriminant = current.discriminant;
    if (
      discriminant?.type === "MemberExpression" &&
      identifierName(discriminant.object) === root &&
      identifierName(discriminant.property) === "type"
    ) {
      return true;
    }
  }
  return false;
}

/**
 * A field the error translation or the sentence of a message variant reads, inside a translation or the null check before one.
 *
 * @param {AstNode} read
 * @returns {boolean}
 */
function isExemptTranslationRead(read) {
  const root = identifierName(rootObject(read));
  return (root !== null && EXEMPT_INTERPOLATION_ROOTS.has(root)) || isMessageVariantField(read);
}

/**
 * @param {AstNode} program
 * @returns {boolean}
 */
function importsEntityTypes(program) {
  return (program.body ?? []).some(
    /** @param {AstNode} statement */
    (statement) =>
      statement.type === "ImportDeclaration" &&
      typeof statement.source?.value === "string" &&
      statement.source.value.includes(ENTITY_IMPORT_SOURCE),
  );
}

export const noRawEntityProperty = {
  meta: {
    type: "problem",
    docs: {
      description: "Forbid displaying an entity property outside its entity property renderer.",
    },
  },
  /** @param {RuleContext} context */
  create(context) {
    let checksFile = false;

    /** @param {AstNode[]} reads */
    function report(reads) {
      for (const read of reads) {
        if (isInsideRenderer(read)) continue;
        context.report({ node: read, message: MESSAGE });
      }
    }

    return {
      /** @param {AstNode} node */
      Program(node) {
        checksFile = !EXEMPT_FILE.test(context.filename) && importsEntityTypes(node);
      },
      /** @param {AstNode} node */
      CallExpression(node) {
        if (!checksFile || !isTranslationCall(node)) return;
        const options = node.arguments?.[1];
        if (options?.type !== "ObjectExpression") return;
        for (const property of options.properties ?? []) {
          if (property.type !== "Property" || isExemptInterpolationProperty(property)) continue;
          report(rawPropertyReads(property.value).filter((read) => !isExemptTranslationRead(read)));
        }
      },
      /** @param {AstNode} node */
      JSXExpressionContainer(node) {
        if (!checksFile) return;
        const parentType = node.parent?.type;
        if (parentType !== "JSXElement" && parentType !== "JSXFragment") return;
        report(rawPropertyReads(node.expression));
      },
      /** @param {AstNode} node */
      JSXAttribute(node) {
        if (!checksFile) return;
        const name = node.name?.type === "JSXIdentifier" ? node.name.name : null;
        if (name === null || !DISPLAYED_ATTRIBUTES.has(name)) return;
        if (node.value?.type !== "JSXExpressionContainer") return;
        report(rawPropertyReads(node.value.expression));
      },
      /** @param {AstNode} node */
      ConditionalExpression(node) {
        if (!checksFile) return;
        if (!isInterpolatingTranslationCall(node.consequent) && !isInterpolatingTranslationCall(node.alternate)) return;
        report(nullCheckedReads(node.test).filter((read) => !isExemptTranslationRead(read)));
      },
    };
  },
};
