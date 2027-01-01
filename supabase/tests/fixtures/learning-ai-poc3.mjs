export const docRef = { docId: "fixture-graph-theory", versionId: "v1" };
export const source = {
  ...docRef,
  pages: {
    1: "Đồ thị liên thông khi có đường đi giữa mọi cặp đỉnh.",
    2: "Một cây có n đỉnh thì có n - 1 cạnh.",
  },
};
export const qa = {
  requestId: "fixture-qa", mode: "QA", docRef,
  question: "Đồ thị liên thông nghĩa là gì?", pageRanges: [{ start: 1, end: 3 }],
};
export const selfExplain = {
  requestId: "fixture-self-explain", mode: "SELF_EXPLAIN", docRef,
  studentExplanation: "Cây bốn đỉnh có ba cạnh.", pageRanges: [{ start: 2, end: 2 }],
};
export function citation(page, excerpt) {
  return { ...docRef, page, excerpt };
}
