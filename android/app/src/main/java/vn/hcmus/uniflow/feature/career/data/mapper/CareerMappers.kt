package vn.hcmus.uniflow.feature.career.data.mapper

import vn.hcmus.uniflow.feature.career.data.dto.ApplicationRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerGoalDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerPositionDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerRoadmapDto
import vn.hcmus.uniflow.feature.career.data.dto.CertificateRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.ChecklistItemDto
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.data.dto.PortfolioItemDto
import vn.hcmus.uniflow.feature.career.data.dto.RoadmapItemDto
import vn.hcmus.uniflow.feature.career.data.dto.SavedJobDescriptionDto
import vn.hcmus.uniflow.feature.career.data.dto.UserSkillDto
import vn.hcmus.uniflow.feature.career.domain.model.AcademicStage
import vn.hcmus.uniflow.feature.career.domain.model.AchievementType
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStage
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStatus
import vn.hcmus.uniflow.feature.career.domain.model.CareerGoal
import vn.hcmus.uniflow.feature.career.domain.model.CareerPosition
import vn.hcmus.uniflow.feature.career.domain.model.CareerRoadmap
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.ChecklistItem
import vn.hcmus.uniflow.feature.career.domain.model.GoalStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.model.PortfolioItem
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapItem
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.SkillCategory
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill

private inline fun <reified T : Enum<T>> safeEnum(name: String, default: T): T {
    return enumValues<T>().firstOrNull { it.name == name } ?: default
}

fun CareerPositionDto.toDomain(): CareerPosition = CareerPosition(
    id = id,
    title = title,
    category = category,
    summary = summary,
    suggestedSkills = suggestedSkills,
    resourceUrl = resourceUrl,
    isCustom = isCustom
)

fun CareerPosition.toDto(ownerUid: String?): CareerPositionDto = CareerPositionDto(
    id = id,
    title = title,
    category = category,
    summary = summary,
    suggestedSkills = suggestedSkills,
    resourceUrl = resourceUrl,
    isCustom = isCustom,
    ownerUid = ownerUid
)

fun CareerGoalDto.toDomain(): CareerGoal = CareerGoal(
    id = id,
    ownerUid = ownerUid,
    positionId = positionId,
    targetTitle = targetTitle,
    targetDate = targetDate,
    status = safeEnum(status, GoalStatus.PLANNING),
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun CareerGoal.toDto(): CareerGoalDto = CareerGoalDto(
    id = id,
    ownerUid = ownerUid,
    positionId = positionId,
    targetTitle = targetTitle,
    targetDate = targetDate,
    status = status.name,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun UserSkillDto.toDomain(): UserSkill = UserSkill(
    id = id,
    ownerUid = ownerUid,
    normalizedKey = normalizedKey,
    name = name,
    category = safeEnum(category, SkillCategory.TECHNICAL),
    proficiency = safeEnum(proficiency, SkillProficiency.BEGINNER),
    evidenceUrl = evidenceUrl,
    linkedDocumentId = linkedDocumentId,
    linkedCourseId = linkedCourseId
)

fun UserSkill.toDto(): UserSkillDto = UserSkillDto(
    id = id,
    ownerUid = ownerUid,
    normalizedKey = normalizedKey,
    name = name,
    category = category.name,
    proficiency = proficiency.name,
    evidenceUrl = evidenceUrl,
    linkedDocumentId = linkedDocumentId,
    linkedCourseId = linkedCourseId
)

fun SavedJobDescriptionDto.toDomain(): SavedJobDescription = SavedJobDescription(
    id = id,
    ownerUid = ownerUid,
    company = company,
    positionTitle = positionTitle,
    sourceUrl = sourceUrl,
    rawContent = rawContent,
    requiredSkills = requiredSkills,
    preferredSkills = preferredSkills,
    savedAtEpochMs = savedAtEpochMs
)

fun SavedJobDescription.toDto(): SavedJobDescriptionDto = SavedJobDescriptionDto(
    id = id,
    ownerUid = ownerUid,
    company = company,
    positionTitle = positionTitle,
    sourceUrl = sourceUrl,
    rawContent = rawContent,
    requiredSkills = requiredSkills,
    preferredSkills = preferredSkills,
    savedAtEpochMs = savedAtEpochMs
)

fun RoadmapItemDto.toDomain(): RoadmapItem = RoadmapItem(
    id = id,
    title = title,
    stage = safeEnum(stage, AcademicStage.YEAR_1_2),
    orderIndex = orderIndex,
    prerequisiteItemId = prerequisiteItemId,
    deadlineDate = deadlineDate,
    completed = completed,
    syncToCalendar = syncToCalendar
)

fun RoadmapItem.toDto(): RoadmapItemDto = RoadmapItemDto(
    id = id,
    title = title,
    stage = stage.name,
    orderIndex = orderIndex,
    prerequisiteItemId = prerequisiteItemId,
    deadlineDate = deadlineDate,
    completed = completed,
    syncToCalendar = syncToCalendar
)

fun CareerRoadmapDto.toDomain(): CareerRoadmap = CareerRoadmap(
    id = id,
    ownerUid = ownerUid,
    templateId = templateId,
    title = title,
    targetRoleTitle = targetRoleTitle,
    items = items.map { it.toDomain() }.sortedBy { it.orderIndex },
    updatedAtEpochMs = updatedAtEpochMs
)

fun CareerRoadmap.toDto(): CareerRoadmapDto = CareerRoadmapDto(
    id = id,
    ownerUid = ownerUid,
    templateId = templateId,
    title = title,
    targetRoleTitle = targetRoleTitle,
    items = items.map { it.toDto() },
    updatedAtEpochMs = updatedAtEpochMs
)

fun OpportunityDto.toDomain(): Opportunity = Opportunity(
    id = id,
    title = title,
    category = safeEnum(category, OpportunityCategory.SCHOLARSHIP),
    organizer = organizer,
    sourceId = sourceId,
    externalId = externalId,
    sourceUrl = sourceUrl,
    summary = summary,
    deadlineDate = deadlineDate,
    status = safeEnum(status, OpportunityStatus.PENDING_REVIEW),
    visibility = safeEnum(visibility, OpportunityVisibility.PUBLIC),
    ownerUid = ownerUid,
    createdAtEpochMs = createdAtEpochMs,
    isSampleFixture = isSampleFixture,
    minGpa = minGpa,
    gpaScale = gpaScale,
    minConductScore = minConductScore,
    minEarnedCredits = minEarnedCredits,
    eligibleMajors = eligibleMajors,
    eligibleYearLevels = eligibleYearLevels,
    requiredSkills = requiredSkills,
    requiredCertificates = requiredCertificates
)

fun Opportunity.toDto(): OpportunityDto = OpportunityDto(
    id = id,
    title = title,
    category = category.name,
    organizer = organizer,
    sourceId = sourceId,
    externalId = externalId,
    sourceUrl = sourceUrl,
    summary = summary,
    deadlineDate = deadlineDate,
    status = status.name,
    visibility = visibility.name,
    ownerUid = ownerUid,
    createdAtEpochMs = createdAtEpochMs,
    isSampleFixture = isSampleFixture,
    minGpa = minGpa,
    gpaScale = gpaScale,
    minConductScore = minConductScore,
    minEarnedCredits = minEarnedCredits,
    eligibleMajors = eligibleMajors,
    eligibleYearLevels = eligibleYearLevels,
    requiredSkills = requiredSkills,
    requiredCertificates = requiredCertificates
)

fun ChecklistItemDto.toDomain(): ChecklistItem = ChecklistItem(
    id = id,
    label = label,
    completed = completed,
    isSensitiveIdentityDoc = isSensitiveIdentityDoc
)

fun ChecklistItem.toDto(): ChecklistItemDto = ChecklistItemDto(
    id = id,
    label = label,
    completed = completed,
    isSensitiveIdentityDoc = isSensitiveIdentityDoc
)

fun ApplicationRecordDto.toDomain(): ApplicationRecord = ApplicationRecord(
    id = id,
    ownerUid = ownerUid,
    opportunityId = opportunityId,
    opportunityTitle = opportunityTitle,
    status = safeEnum(status, ApplicationStatus.SAVED),
    stage = safeEnum(stage, ApplicationStage.NONE),
    checklist = checklist.map { it.toDomain() },
    deadlineDate = deadlineDate,
    interviewAtEpochMs = interviewAtEpochMs,
    interviewNotes = interviewNotes,
    linkedDocumentIds = linkedDocumentIds,
    syncToCalendar = syncToCalendar,
    createdAtEpochMs = createdAtEpochMs,
    submittedAtEpochMs = submittedAtEpochMs
)

fun ApplicationRecord.toDto(): ApplicationRecordDto = ApplicationRecordDto(
    id = id,
    ownerUid = ownerUid,
    opportunityId = opportunityId,
    opportunityTitle = opportunityTitle,
    status = status.name,
    stage = stage.name,
    checklist = checklist.map { it.toDto() },
    deadlineDate = deadlineDate,
    interviewAtEpochMs = interviewAtEpochMs,
    interviewNotes = interviewNotes,
    linkedDocumentIds = linkedDocumentIds,
    syncToCalendar = syncToCalendar,
    createdAtEpochMs = createdAtEpochMs,
    submittedAtEpochMs = submittedAtEpochMs
)

fun PortfolioItemDto.toDomain(): PortfolioItem = PortfolioItem(
    id = id,
    ownerUid = ownerUid,
    title = title,
    role = role,
    summary = summary,
    linkedProjectId = linkedProjectId,
    githubUrl = githubUrl,
    evidenceDocumentId = evidenceDocumentId,
    skillTags = skillTags,
    isPublic = isPublic,
    createdAtEpochMs = createdAtEpochMs
)

fun PortfolioItem.toDto(): PortfolioItemDto = PortfolioItemDto(
    id = id,
    ownerUid = ownerUid,
    title = title,
    role = role,
    summary = summary,
    linkedProjectId = linkedProjectId,
    githubUrl = githubUrl,
    evidenceDocumentId = evidenceDocumentId,
    skillTags = skillTags,
    isPublic = isPublic,
    createdAtEpochMs = createdAtEpochMs
)

fun CertificateRecordDto.toDomain(): CertificateRecord = CertificateRecord(
    id = id,
    ownerUid = ownerUid,
    title = title,
    issuer = issuer,
    type = safeEnum(type, AchievementType.CERTIFICATE),
    issuedDate = issuedDate,
    expiresDate = expiresDate,
    credentialUrl = credentialUrl,
    evidenceDocumentId = evidenceDocumentId
)

fun CertificateRecord.toDto(): CertificateRecordDto = CertificateRecordDto(
    id = id,
    ownerUid = ownerUid,
    title = title,
    issuer = issuer,
    type = type.name,
    issuedDate = issuedDate,
    expiresDate = expiresDate,
    credentialUrl = credentialUrl,
    evidenceDocumentId = evidenceDocumentId
)
