import { check, text } from "./validation";

export const MAX_PROJECT_FILE_BYTES = 20 * 1024 * 1024;
const extensions: Record<string, string[]> = {
  "application/pdf": ["pdf"], "text/plain": ["txt"], "image/jpeg": ["jpg", "jpeg"],
  "image/png": ["png"], "image/webp": ["webp"], "application/zip": ["zip"],
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document": ["docx"],
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": ["xlsx"],
  "application/vnd.openxmlformats-officedocument.presentationml.presentation": ["pptx"],
};
export function validateProjectFile(value: any) {
  check(value && typeof value === "object" && !Array.isArray(value), "Invalid file metadata");
  const fileName = text(value.fileName, "Filename", 160), mimeType = text(value.mimeType, "File type", 120);
  check(fileName === value.fileName && !/[\\/\u0000-\u001f\u007f]/.test(fileName), "Invalid filename");
  check(fileName.lastIndexOf(".") > 0 && extensions[mimeType]?.includes(fileName.split(".").pop()!.toLowerCase()), "Unsupported file type or extension");
  check(Number.isSafeInteger(value.sizeBytes) && value.sizeBytes > 0 && value.sizeBytes < MAX_PROJECT_FILE_BYTES, "File must be smaller than 20 MiB");
  check(typeof value.sha256 === "string" && /^[a-f0-9]{64}$/.test(value.sha256), "Invalid file checksum");
  return { fileName, mimeType, sizeBytes: value.sizeBytes as number, sha256: value.sha256 as string };
}
