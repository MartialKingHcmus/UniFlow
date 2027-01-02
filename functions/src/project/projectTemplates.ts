import { check } from "./validation";

const starter = (en: string, vi: string, tasks: Array<[string, string]>) => ({ en, vi, tasks });
const templates = {
  standard: { instruction: "Use a lightweight plan suited to the student's project.", starters: [] },
  scrum: {
    instruction: "Treat each plan window as a one-week Sprint (the final Sprint may be shorter). Give each Sprint a specific Sprint Goal and a usable Increment. Include Product Backlog ordering, Sprint Planning, Daily Scrum coordination, Sprint Review for feedback and a Retrospective for a team improvement. Identify Product Owner and Scrum Master responsibilities within the team size; never create people or change access permissions. Put the Definition of Done into acceptance checks.",
    starters: [
      starter("Product Goal and backlog", "Mục tiêu sản phẩm và backlog", [
        ["Define the Product Goal and order the Product Backlog", "Xác định mục tiêu sản phẩm và sắp thứ tự Product Backlog"],
        ["Agree on the Definition of Done and Scrum responsibilities", "Thống nhất Definition of Done và trách nhiệm trong Scrum"]
      ]),
      starter("Sprint 1 increment", "Kết quả Sprint 1", [
        ["Set the Sprint Goal and plan Sprint Backlog items", "Chốt Sprint Goal và lập Sprint Backlog"],
        ["Prepare an Increment for Sprint Review", "Chuẩn bị kết quả để trình bày tại Sprint Review"],
        ["Record a team improvement after the Retrospective", "Ghi một việc cải thiện sau Retrospective"]
      ])
    ]
  },
  kanban: {
    instruction: "Plan continuous pull-based flow, using the time windows as checkpoints and never calling them Sprints. Specify started and finished states and pull policies, agree a WIP limit, make work item age and blocked work visible, and propose an initial service level expectation as an estimate to check against observed cycle time. Use meetings to unblock or inspect flow.",
    starters: [
      starter("Kanban workflow", "Luồng công việc Kanban", [
        ["Define the workflow, including start, finish and pull rules", "Xác định điểm bắt đầu, điểm hoàn thành và quy tắc kéo việc"],
        ["Agree on WIP limits and a starting service level expectation", "Thống nhất giới hạn WIP và dự báo thời gian xử lý ban đầu"]
      ]),
      starter("Flow review", "Rà soát luồng công việc", [
        ["Review blocked work, work item age and cycle time", "Rà việc bị chặn, thời gian đã chờ và thời gian xử lý"]
      ])
    ]
  },
  scrumban: {
    instruction: "Combine regular planning, review and retrospective cadence with pull policies, explicit WIP limits, backlog replenishment and attention to aging and blocked work. Keep delivery continuous inside the cadence. Put WIP and pull policies into checklist items and use meetings for replenishment, review or flow improvements.",
    starters: [
      starter("Backlog and pull policies", "Backlog và quy tắc kéo việc", [
        ["Set a replenishment trigger and order ready tasks", "Đặt ngưỡng bổ sung backlog và sắp thứ tự việc đã sẵn sàng"],
        ["Agree on workflow, WIP limits and review cadence", "Thống nhất luồng làm việc, giới hạn WIP và nhịp review"]
      ]),
      starter("First delivery and flow review", "Bàn giao đầu tiên và rà luồng", [
        ["Review the latest delivery and unblock or replenish work", "Rà bản bàn giao mới nhất, gỡ việc tắc hoặc bổ sung backlog"]
      ])
    ]
  },
  xp: {
    instruction: "Plan Extreme Programming with small releases. Include test-first development, pairing where team size permits, continuous integration and refactoring. Each window should deliver a thin tested slice. Use checklist steps to show a failing automated test before implementation, a passing CI run, and refactoring with green tests. A solo owner substitutes a self-review for pairing.",
    starters: [
      starter("Walking skeleton and continuous integration", "Bản chạy tối thiểu và tích hợp liên tục", [
        ["Automate build and tests before integrating changes", "Tự động hóa build và kiểm thử trước khi tích hợp thay đổi"],
        ["Write a failing test for the first feature", "Viết test thất bại cho tính năng đầu tiên"]
      ]),
      starter("Small tested release", "Bản phát hành nhỏ đã kiểm thử", [
        ["Implement in pairs when possible, then refactor with green tests", "Lập trình cặp nếu có thể, rồi refactor khi test đã qua"],
        ["Release a tested slice and collect feedback", "Phát hành một phần đã kiểm thử và lấy phản hồi"]
      ])
    ]
  },
  waterfall: {
    instruction: "Use the exact sequential phases assigned per window in phaseByWindow. Keep tasks and meeting purposes inside the assigned phase. Never schedule implementation before design or verification before implementation. Use milestone outcomes and meetings to capture each phase's deliverable, exit criteria, and recorded sign-off before moving forward. Release and handoff include a maintenance or support plan.",
    starters: [
      starter("Requirements", "Yêu cầu", [["Baseline the scope and acceptance criteria", "Chốt phạm vi và tiêu chí nghiệm thu"]]),
      starter("Design", "Thiết kế", [["Review architecture and test design", "Duyệt kiến trúc và thiết kế kiểm thử"]]),
      starter("Implementation", "Triển khai", [["Build the approved design and document changes", "Triển khai thiết kế đã duyệt và ghi lại thay đổi"]]),
      starter("Verification", "Kiểm chứng", [["Run acceptance tests and record sign-off", "Chạy kiểm thử nghiệm thu và ghi nhận phê duyệt"]]),
      starter("Release and handoff", "Phát hành và bàn giao", [["Prepare rollout, documentation and maintenance ownership", "Chuẩn bị triển khai, tài liệu và người phụ trách bảo trì"]])
    ]
  }
} as const;

export type ProjectTemplateId = keyof typeof templates;

export function projectTemplate(value: unknown): ProjectTemplateId {
  if (value == null) return "standard"; // Existing clients and projects use the generic workflow.
  check(typeof value === "string" && Object.hasOwn(templates, value), "Unknown project template");
  return value as ProjectTemplateId;
}

export function templateLocale(value: unknown): "en" | "vi" {
  if (value == null) return "en";
  check(value === "en" || value === "vi", "Unsupported template language");
  return value;
}

export const templateInstruction = (template: ProjectTemplateId) => templates[template].instruction;

export function templateStarters(template: ProjectTemplateId, locale: "en" | "vi") {
  return templates[template].starters.map(item => ({
    title: item[locale], tasks: item.tasks.map(([en, vi]) => locale === "vi" ? vi : en)
  }));
}
