package vn.hcmus.uniflow.feature.career.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import vn.hcmus.uniflow.feature.career.data.datasource.CareerDataSource
import vn.hcmus.uniflow.feature.career.data.mapper.toDomain
import vn.hcmus.uniflow.feature.career.data.mapper.toDto
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.CareerGoal
import vn.hcmus.uniflow.feature.career.domain.model.CareerPosition
import vn.hcmus.uniflow.feature.career.domain.model.CareerRoadmap
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.model.PortfolioItem
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository

class CareerRepositoryImpl(
    private val dataSource: CareerDataSource
) : CareerRepository {

    override fun observePositions(ownerUid: String): Flow<List<CareerPosition>> =
        dataSource.observePositions(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observeGoals(ownerUid: String): Flow<List<CareerGoal>> =
        dataSource.observeGoals(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observeSkills(ownerUid: String): Flow<List<UserSkill>> =
        dataSource.observeSkills(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observeJobDescriptions(ownerUid: String): Flow<List<SavedJobDescription>> =
        dataSource.observeJobDescriptions(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observeRoadmap(ownerUid: String): Flow<CareerRoadmap?> =
        dataSource.observeRoadmap(ownerUid).map { it?.toDomain() }

    override fun observeVisibleOpportunities(ownerUid: String): Flow<List<Opportunity>> =
        dataSource.observeOpportunities().map { list ->
            list.map { it.toDomain() }
                .filter { opp ->
                    (opp.visibility == OpportunityVisibility.PUBLIC && opp.status == OpportunityStatus.APPROVED) ||
                        (opp.visibility == OpportunityVisibility.PRIVATE && opp.ownerUid == ownerUid)
                }
        }

    override fun observeSavedOpportunityIds(ownerUid: String): Flow<Set<String>> =
        dataSource.observeSavedOpportunityIds(ownerUid)

    override fun observeApplications(ownerUid: String): Flow<List<ApplicationRecord>> =
        dataSource.observeApplications(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observePortfolioItems(ownerUid: String): Flow<List<PortfolioItem>> =
        dataSource.observePortfolioItems(ownerUid).map { list -> list.map { it.toDomain() } }

    override fun observeCertificates(ownerUid: String): Flow<List<CertificateRecord>> =
        dataSource.observeCertificates(ownerUid).map { list -> list.map { it.toDomain() } }

    override suspend fun addCustomPosition(ownerUid: String, position: CareerPosition) {
        dataSource.upsertPosition(position.copy(isCustom = true).toDto(ownerUid))
    }

    override suspend fun upsertGoal(goal: CareerGoal) {
        dataSource.upsertGoal(goal.toDto())
    }

    override suspend fun deleteGoal(ownerUid: String, goalId: String) {
        dataSource.deleteGoal(ownerUid, goalId)
    }

    override suspend fun upsertSkill(skill: UserSkill) {
        dataSource.upsertSkill(skill.toDto())
    }

    override suspend fun deleteSkill(ownerUid: String, skillId: String) {
        dataSource.deleteSkill(ownerUid, skillId)
    }

    override suspend fun upsertJobDescription(jd: SavedJobDescription) {
        dataSource.upsertJobDescription(jd.toDto())
    }

    override suspend fun deleteJobDescription(ownerUid: String, jdId: String) {
        dataSource.deleteJobDescription(ownerUid, jdId)
    }

    override suspend fun upsertRoadmap(roadmap: CareerRoadmap) {
        dataSource.upsertRoadmap(roadmap.toDto())
    }

    override suspend fun deleteRoadmap(ownerUid: String) {
        dataSource.deleteRoadmap(ownerUid)
    }

    override suspend fun toggleBookmark(ownerUid: String, opportunityId: String) {
        dataSource.toggleBookmark(ownerUid, opportunityId)
    }

    override suspend fun saveOpportunity(opportunity: Opportunity) {
        dataSource.upsertOpportunity(opportunity.toDto())
    }

    override suspend fun upsertApplication(application: ApplicationRecord) {
        dataSource.upsertApplication(application.toDto())
    }

    override suspend fun deleteApplication(ownerUid: String, applicationId: String) {
        dataSource.deleteApplication(ownerUid, applicationId)
    }

    override suspend fun upsertPortfolioItem(item: PortfolioItem) {
        dataSource.upsertPortfolioItem(item.toDto())
    }

    override suspend fun deletePortfolioItem(ownerUid: String, itemId: String) {
        dataSource.deletePortfolioItem(ownerUid, itemId)
    }

    override suspend fun upsertCertificate(certificate: CertificateRecord) {
        dataSource.upsertCertificate(certificate.toDto())
    }

    override suspend fun deleteCertificate(ownerUid: String, certificateId: String) {
        dataSource.deleteCertificate(ownerUid, certificateId)
    }
}
