/** Throws if `value` is another variant than `type`. */
export function variantOf<Union extends { type: string }, Type extends Union["type"]>(
  value: Union,
  type: Type,
): Extract<Union, { type: Type }> {
  if (value.type !== type) {
    throw new Error(`Expected a ${type}, the value is a ${value.type}`);
  }
  return value as Extract<Union, { type: Type }>;
}
