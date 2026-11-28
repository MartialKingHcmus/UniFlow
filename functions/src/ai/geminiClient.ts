/** Shared AI boundary for four approved pipelines. No live provider is wired in foundation. */
export type AiOperation =
  | "INFORMATION_EXTRACTION"
  | "DOCUMENT_ASSISTANT"
  | "LEARNING_GENERATOR"
  | "PROJECT_ANALYZER";

export interface GeminiRequest {
  operation: AiOperation;
  uid: string;
  input: string;
  promptVersion: string;
}

export interface GeminiResult {
  draft: unknown;
  modelVersion: string;
}

export interface GeminiClient {
  generate(request: GeminiRequest): Promise<GeminiResult>;
}

/** Only tests may use this; production DI must supply a secured provider implementation. */
export class UnavailableGeminiClient implements GeminiClient {
  async generate(_request: GeminiRequest): Promise<GeminiResult> {
    throw new Error("AI_UNAVAILABLE");
  }
}
