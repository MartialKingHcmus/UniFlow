import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";

const signed = "type.googleapis.com/google.protobuf.Int64Value";
const unsigned = "type.googleapis.com/google.protobuf.UInt64Value";

/** Firebase Android wraps Long values (dates, byte counts) in callable JSON. */
export function decodeCallableData(value: any, depth = 0): any {
  if (depth > 64) throw new HttpsError("invalid-argument", "Request nesting is too deep");
  if (value === null || typeof value !== "object") return value;
  if (Array.isArray(value)) return value.map(item => decodeCallableData(item, depth + 1));
  if (value["@type"] === signed || value["@type"] === unsigned) {
    const raw = value.value;
    if (typeof raw !== "string" || !/^-?\d+$/.test(raw) ||
        Object.keys(value).some(key => key !== "@type" && key !== "value")) {
      throw new HttpsError("invalid-argument", "Invalid callable integer");
    }
    const number = Number(raw);
    if (!Number.isSafeInteger(number) || (value["@type"] === unsigned && raw.startsWith("-"))) {
      throw new HttpsError("invalid-argument", "Callable integer is out of range");
    }
    return number;
  }
  // Unknown @type values stay maps, as required by the callable protocol.
  return Object.fromEntries(Object.entries(value).map(([key, item]) => [key, decodeCallableData(item, depth + 1)]));
}
