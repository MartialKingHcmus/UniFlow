package vn.hcmus.uniflow.feature.career.data.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import vn.hcmus.uniflow.feature.career.data.dto.ApplicationRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerGoalDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerPositionDto
import vn.hcmus.uniflow.feature.career.data.dto.CareerRoadmapDto
import vn.hcmus.uniflow.feature.career.data.dto.CertificateRecordDto
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.data.dto.PortfolioItemDto
import vn.hcmus.uniflow.feature.career.data.dto.SavedJobDescriptionDto
import vn.hcmus.uniflow.feature.career.data.dto.UserSkillDto

class InMemoryCareerDataSource(
    initialPositions: List<CareerPositionDto> = emptyList(),
    initialGoals: List<CareerGoalDto> = emptyList(),
    initialSkills: List<UserSkillDto> = emptyList(),
    initialJobDescriptions: List<SavedJobDescriptionDto> = emptyList(),
    initialRoadmaps: List<CareerRoadmapDto> = emptyList(),
    initialOpportunities: List<OpportunityDto> = emptyList(),
    initialSavedIdsByUser: Map<String, Set<String>> = emptyMap(),
    initialApplications: List<ApplicationRecordDto> = emptyList(),
    initialPortfolioItems: List<PortfolioItemDto> = emptyList(),
    initialCertificates: List<CertificateRecordDto> = emptyList()
) : CareerDataSource {

    private val positionsFlow = MutableStateFlow(initialPositions)
    private val goalsFlow = MutableStateFlow(initialGoals)
    private val skillsFlow = MutableStateFlow(initialSkills)
    private val jobDescriptionsFlow = MutableStateFlow(initialJobDescriptions)
    private val roadmapsFlow = MutableStateFlow(initialRoadmaps)
    private val opportunitiesFlow = MutableStateFlow(initialOpportunities)
    private val savedIdsFlow = MutableStateFlow(initialSavedIdsByUser)
    private val applicationsFlow = MutableStateFlow(initialApplications)
    private val portfolioFlow = MutableStateFlow(initialPortfolioItems)
    private val certificatesFlow = MutableStateFlow(initialCertificates)

    override fun observePositions(ownerUid: String): Flow<List<CareerPositionDto>> =
        positionsFlow.map { list -> list.filter { it.ownerUid == null || it.ownerUid == ownerUid } }

    override fun observeGoals(ownerUid: String): Flow<List<CareerGoalDto>> =
        goalsFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override fun observeSkills(ownerUid: String): Flow<List<UserSkillDto>> =
        skillsFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override fun observeJobDescriptions(ownerUid: String): Flow<List<SavedJobDescriptionDto>> =
        jobDescriptionsFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override fun observeRoadmap(ownerUid: String): Flow<CareerRoadmapDto?> =
        roadmapsFlow.map { list -> list.firstOrNull { it.ownerUid == ownerUid } }

    override fun observeOpportunities(): Flow<List<OpportunityDto>> = opportunitiesFlow

    override fun observeSavedOpportunityIds(ownerUid: String): Flow<Set<String>> =
        savedIdsFlow.map { map -> map[ownerUid].orEmpty() }

    override fun observeApplications(ownerUid: String): Flow<List<ApplicationRecordDto>> =
        applicationsFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override fun observePortfolioItems(ownerUid: String): Flow<List<PortfolioItemDto>> =
        portfolioFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override fun observeCertificates(ownerUid: String): Flow<List<CertificateRecordDto>> =
        certificatesFlow.map { list -> list.filter { it.ownerUid == ownerUid } }

    override suspend fun upsertPosition(position: CareerPositionDto) {
        positionsFlow.update { current -> upsertById(current, position) { it.id } }
    }

    override suspend fun upsertGoal(goal: CareerGoalDto) {
        goalsFlow.update { current -> upsertById(current, goal) { it.id } }
    }

    override suspend fun deleteGoal(ownerUid: String, goalId: String) {
        goalsFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == goalId } }
    }

    override suspend fun upsertSkill(skill: UserSkillDto) {
        skillsFlow.update { current -> upsertById(current, skill) { it.id } }
    }

    override suspend fun deleteSkill(ownerUid: String, skillId: String) {
        skillsFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == skillId } }
    }

    override suspend fun upsertJobDescription(jd: SavedJobDescriptionDto) {
        jobDescriptionsFlow.update { current -> upsertById(current, jd) { it.id } }
    }

    override suspend fun deleteJobDescription(ownerUid: String, jdId: String) {
        jobDescriptionsFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == jdId } }
    }

    override suspend fun upsertRoadmap(roadmap: CareerRoadmapDto) {
        roadmapsFlow.update { current ->
            val withoutOwner = current.filterNot { it.ownerUid == roadmap.ownerUid }
            listOf(roadmap) + withoutOwner
        }
    }

    override suspend fun deleteRoadmap(ownerUid: String) {
        roadmapsFlow.update { current -> current.filterNot { it.ownerUid == ownerUid } }
    }

    override suspend fun toggleBookmark(ownerUid: String, opportunityId: String) {
        savedIdsFlow.update { current ->
            val updatedSet = current[ownerUid].orEmpty().toMutableSet()
            if (!updatedSet.add(opportunityId)) {
                updatedSet.remove(opportunityId)
            }
            current + (ownerUid to updatedSet.toSet())
        }
    }

    override suspend fun upsertOpportunity(opportunity: OpportunityDto) {
        opportunitiesFlow.update { current -> upsertById(current, opportunity) { it.id } }
    }

    override suspend fun upsertApplication(application: ApplicationRecordDto) {
        applicationsFlow.update { current -> upsertById(current, application) { it.id } }
    }

    override suspend fun deleteApplication(ownerUid: String, applicationId: String) {
        applicationsFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == applicationId } }
    }

    override suspend fun upsertPortfolioItem(item: PortfolioItemDto) {
        portfolioFlow.update { current -> upsertById(current, item) { it.id } }
    }

    override suspend fun deletePortfolioItem(ownerUid: String, itemId: String) {
        portfolioFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == itemId } }
    }

    override suspend fun upsertCertificate(certificate: CertificateRecordDto) {
        certificatesFlow.update { current -> upsertById(current, certificate) { it.id } }
    }

    override suspend fun deleteCertificate(ownerUid: String, certificateId: String) {
        certificatesFlow.update { current -> current.filterNot { it.ownerUid == ownerUid && it.id == certificateId } }
    }

    private inline fun <T> upsertById(list: List<T>, item: T, idSelector: (T) -> String): List<T> {
        val targetId = idSelector(item)
        val index = list.indexOfFirst { idSelector(it) == targetId }
        return if (index >= 0) {
            list.toMutableList().apply { set(index, item) }
        } else {
            listOf(item) + list
        }
    }
}
