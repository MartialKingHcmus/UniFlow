import assert from "node:assert/strict";
import { decodeCallableData } from "../functions/project-api/callable.ts";

const long = (value: string) => ({ "@type": "type.googleapis.com/google.protobuf.Int64Value", value });
const unsigned = (value: string) => ({ "@type": "type.googleapis.com/google.protobuf.UInt64Value", value });

Deno.test("Android project creation preserves optional course and decodes deadline Long", () => {
  assert.deepEqual(decodeCallableData({ payload: { title: "Project", description: "", courseId: null, deadlineAt: long("1797782400000"), version: 0 } }),
    { payload: { title: "Project", description: "", courseId: null, deadlineAt: 1797782400000, version: 0 } });
  assert.deepEqual(decodeCallableData({ courseId: null, deadlineAt: null }), { courseId: null, deadlineAt: null });
});
Deno.test("Android five-MiB PDF byte count becomes the number required by domain validation", () => {
  assert.equal(decodeCallableData({ file: { fileName: "Đề bài (1).pdf", sizeBytes: long("5242880") } }).file.sizeBytes, 5242880);
});
Deno.test("nested arrays decode longs while preserving JSON primitives", () => {
  assert.deepEqual(decodeCallableData({ values: [true, "text", null, 1.5, { begin: long("0"), end: unsigned("9007199254740991") }] }),
    { values: [true, "text", null, 1.5, { begin: 0, end: 9007199254740991 }] });
});
Deno.test("unknown callable types remain maps", () => {
  assert.deepEqual(decodeCallableData({ "@type": "custom.Value", value: long("42") }), { "@type": "custom.Value", value: 42 });
});
Deno.test("malformed and imprecise callable integers are rejected", () => {
  for (const value of ["", "1.5", "NaN", "42tail", "9007199254740992", "-9007199254740992"]) {
    assert.throws(() => decodeCallableData(long(value)), { code: "invalid-argument" });
  }
  for (const value of [unsigned("-1"), long(null as unknown as string), { ...long("5"), extra: true }]) {
    assert.throws(() => decodeCallableData(value), { code: "invalid-argument" });
  }
});
Deno.test("deeply nested input is rejected with a typed callable error", () => {
  let value: unknown = null;
  for (let i = 0; i < 66; i++) value = { nested: value };
  assert.throws(() => decodeCallableData(value), { code: "invalid-argument" });
});
