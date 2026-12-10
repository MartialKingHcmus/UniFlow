import assert from "node:assert/strict";
import test from "node:test";
import { requireAuthUid, requireId } from "../lib/shared/validation.js";

test("authentication requires a nonempty UID", () => {
  assert.equal(requireAuthUid("uid-1"), "uid-1");
  assert.throws(() => requireAuthUid(undefined), /UNAUTHENTICATED/);
  assert.throws(() => requireAuthUid(""), /UNAUTHENTICATED/);
});

test("document IDs reject malformed input", () => {
  assert.equal(requireId("doc-1", "documentId"), "doc-1");
  assert.throws(() => requireId("", "documentId"), /INVALID_ARGUMENT/);
  assert.throws(() => requireId(123, "documentId"), /INVALID_ARGUMENT/);
});
