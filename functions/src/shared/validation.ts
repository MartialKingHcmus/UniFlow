/** Only validates the common callable envelope. Feature handlers validate their own fields. */
export function requireAuthUid(uid: unknown): string {
  if (typeof uid !== "string" || uid.length === 0) {
    throw new Error("UNAUTHENTICATED");
  }
  return uid;
}

export function requireId(value: unknown, field: string): string {
  if (typeof value !== "string" || value.length === 0 || value.length > 128) {
    throw new Error(`INVALID_ARGUMENT:${field}`);
  }
  return value;
}
