/**
 * Imports
 */

import { describe, expect, it } from "vitest";
import { jsDocFilter } from "./jsdoc-filter";

/**
 * Tests
 */

describe("jsDocFilter", () => {
  it.each([null, undefined])("should return an empty array for schema %s", (schema) => {
    expect(jsDocFilter(schema)).toEqual([]);
  });

  it("should keep every allowlisted property and drop the others", () => {
    const allowlisted = {
      description: "Weight of one egg",
      title: "Egg weight",
      summary: "Weight in gram",
      format: "double",
      nullable: true,
      maxLength: 100,
      minLength: 1,
      pattern: "^[a-z]+$",
      minimum: 0,
      maximum: 100,
      exclusiveMinimum: true,
      exclusiveMaximum: false,
      multipleOf: 0.5,
      minItems: 1,
      maxItems: 10,
      uniqueItems: true,
      enum: ["small", "large"],
      default: 60,
      deprecated: true,
      "x-deprecated-reason": "Use eggWeightInGram",
      example: 58,
      "x-source-kotlin-type": "it.neckar.template.react.service.model.EggWeight",
      "x-source-location": "src/main/kotlin/Model.kt:42",
      "x-unit": "g",
      "x-unit-symbol": "g",
      "x-unit-name": "gram",
      "x-german-term": "Eigewicht",
    };

    const result = jsDocFilter({
      ...allowlisted,
      type: "number",
      properties: { name: { type: "string" } },
      additionalProperties: false,
      "x-unknown-extension": "ignored",
    });

    expect(new Set(result.map((entry) => entry.key))).toEqual(new Set(Object.keys(allowlisted)));
  });

  it("should render each value as a string", () => {
    const result = jsDocFilter({ uniqueItems: true, minimum: 0, enum: ["active", "inactive"], default: { unit: "g" } });

    expect(result).toEqual([
      { key: "default", value: '{"unit":"g"}' },
      { key: "enum", value: "active, inactive" },
      { key: "minimum", value: "0" },
      { key: "uniqueItems", value: "true" },
    ]);
  });

  it("should order documentation, deprecation, type, source, unit, example, enum, then constraints", () => {
    const result = jsDocFilter({
      maxLength: 10,
      enum: ["a"],
      example: "a",
      "x-german-term": "Name",
      "x-source-kotlin-type": "kotlin.String",
      format: "text",
      deprecated: true,
      description: "Name of the hen",
    });

    expect(result.map((entry) => entry.key)).toEqual([
      "description",
      "deprecated",
      "format",
      "x-source-kotlin-type",
      "x-german-term",
      "example",
      "enum",
      "maxLength",
    ]);
  });
});
