package vn.hcmus.uniflow.feature.career.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.CareerGoal
import vn.hcmus.uniflow.feature.career.domain.model.CareerPosition
import vn.hcmus.uniflow.feature.career.domain.model.CareerRoadmap
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.PortfolioItem
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill

interface CareerRepository {
    fun observePositions(ownerUid: String): Flow<List<CareerPosition>>
    fun observeGoals(ownerUid: String): Flow<List<CareerGoal>>
    fun observeSkills(ownerUid: String): Flow<List<UserSkill>>
    fun observeJobDescriptions(ownerUid: String): Flow<List<SavedJobDescription>>
    fun observeRoadmap(ownerUid: String): Flow<CareerRoadmap?>
    fun observeVisibleOpportunities(ownerUid: String): Flow<List<Opportunity>>
    fun observeSavedOpportunityIds(ownerUid: String): Flow<Set<String>>
    fun observeApplications(ownerUid: String): Flow<List<ApplicationRecord>>
    fun observePortfolioItems(ownerUid: String): Flow<List<PortfolioItem>>
    fun observeCertificates(ownerUid: String): Flow<List<CertificateRecord>>

    suspend fun addCustomPosition(ownerUid: String, position: CareerPosition)
    suspend fun upsertGoal(goal: CareerGoal)
    suspend fun deleteGoal(ownerUid: String, goalId: String)
    suspend fun upsertSkill(skill: UserSkill)
    suspend fun deleteSkill(ownerUid: String, skillId: String)
    suspend fun upsertJobDescription(jd: SavedJobDescription)
    suspend fun deleteJobDescription(ownerUid: String, jdId: String)
    suspend fun upsertRoadmap(roadmap: CareerRoadmap)
    suspend fun deleteRoadmap(ownerUid: String)
    suspend fun toggleBookmark(ownerUid: String, opportunityId: String)
    suspend fun saveOpportunity(opportunity: Opportunity)
    suspend fun upsertApplication(application: ApplicationRecord)
    suspend fun deleteApplication(ownerUid: String, applicationId: String)
    suspend fun upsertPortfolioItem(item: PortfolioItem)
    suspend fun deletePortfolioItem(ownerUid: String, itemId: String)
    suspend fun upsertCertificate(certificate: CertificateRecord)
    suspend fun deleteCertificate(ownerUid: String, certificateId: String)
}
