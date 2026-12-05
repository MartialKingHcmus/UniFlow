package vn.hcmus.uniflow.feature.career.domain.model

enum class GoalStatus {
    PLANNING,
    ACTIVE,
    COMPLETED,
    PAUSED
}

enum class SkillCategory {
    TECHNICAL,
    SOFT_SKILL,
    LANGUAGE,
    TOOL
}

enum class SkillProficiency {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED
}

enum class OpportunityCategory {
    SCHOLARSHIP,
    COMPETITION,
    RESEARCH,
    EXCHANGE,
    ACTIVITY,
    INTERNSHIP
}

/** Matches docs/schema/career-and-opportunities.md */
enum class OpportunityStatus {
    PENDING_REVIEW,
    APPROVED,
    REJECTED
}

enum class OpportunityVisibility {
    PUBLIC,
    PRIVATE
}

/** Matches docs/schema/career-and-opportunities.md */
enum class ApplicationStatus {
    SAVED,
    PREPARING,
    SUBMITTED,
    CLOSED
}

/** Detailed stage/outcome preserved alongside ApplicationStatus for F5.14 */
enum class ApplicationStage {
    NONE,
    INTERVIEW,
    ACCEPTED,
    REJECTED,
    WITHDRAWN
}

/** Matches docs/schema/career-and-opportunities.md */
enum class EligibilityStatus {
    ELIGIBLE,
    INELIGIBLE,
    UNKNOWN
}

/** Per-criterion status prepared for P1 Eligibility Checker (F5.12) */
enum class CriterionStatus {
    MET,
    NOT_MET,
    UNKNOWN
}

enum class AchievementType {
    CERTIFICATE,
    AWARD,
    ACTIVITY
}
