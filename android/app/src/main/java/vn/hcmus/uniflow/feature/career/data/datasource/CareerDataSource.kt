package vn.hcmus.uniflow.feature.career.data.datasource

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.career.data.dto.ApplicationRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerGoalDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerPositionDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerRoadmapDto
import vn.hcmus.uniflow.feature.career.data.dto.CertificateRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.data.dto.PortfolioItemDto
import vn.hcmus.uniflow.feature.career.data.dto.SavedJobDescriptionDto
import vn.hcmus.uniflow.feature.career.data.dto.UserSkillDto

interface CareerDataSource {
    fun observePositions(ownerUid: String): Flow<List<CareerPositionDto>>
    fun observeGoals(ownerUid: String): Flow<List<CareerGoalDto>>
    fun observeSkills(ownerUid: String): Flow<List<UserSkillDto>>
    fun observeJobDescriptions(ownerUid: String): Flow<List<SavedJobDescriptionDto>>
    fun observeRoadmap(ownerUid: String): Flow<CareerRoadmapDto?>
    fun observeOpportunities(): Flow<List<OpportunityDto>>
    fun observeSavedOpportunityIds(ownerUid: String): Flow<Set<String>>
    fun observeApplications(ownerUid: String): Flow<List<ApplicationRecordDto>>
    fun observePortfolioItems(ownerUid: String): Flow<List<PortfolioItemDto>>
    fun observeCertificates(ownerUid: String): Flow<List<CertificateRecordDto>>

    suspend fun upsertPosition(position: CareerPositionDto)
    suspend fun upsertGoal(goal: CareerGoalDto)
    suspend fun deleteGoal(ownerUid: String, goalId: String)
    suspend fun upsertSkill(skill: UserSkillDto)
    suspend fun deleteSkill(ownerUid: String, skillId: String)
    suspend fun upsertJobDescription(jd: SavedJobDescriptionDto)
    suspend fun deleteJobDescription(ownerUid: String, jdId: String)
    suspend fun upsertRoadmap(roadmap: CareerRoadmapDto)
    suspend fun deleteRoadmap(ownerUid: String)
    suspend fun toggleBookmark(ownerUid: String, opportunityId: String)
    suspend fun upsertOpportunity(opportunity: OpportunityDto)
    suspend fun upsertApplication(application: ApplicationRecordDto)
    suspend fun deleteApplication(ownerUid: String, applicationId: String)
    suspend fun upsertPortfolioItem(item: PortfolioItemDto)
    suspend fun deletePortfolioItem(ownerUid: String, itemId: String)
    suspend fun upsertCertificate(certificate: CertificateRecordDto)
    suspend fun deleteCertificate(ownerUid: String, certificateId: String)
}
