package vn.hcmus.uniflow.feature.career.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import vn.hcmus.uniflow.core.model.LinkedEvent
import vn.hcmus.uniflow.core.model.LinkedEventRepository
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators

/**
 * Exposes opt-in career application deadlines/interviews and roadmap milestone deadlines to TV1 (Academic Calendar)
 * via core/model/LinkedEventRepository.
 * Unique (sourceType, sourceId) pair prevents duplicate calendar entries.
 */
class CareerLinkedEventRepository(
    private val careerRepository: CareerRepository
) : LinkedEventRepository {

    override fun observeEvents(uid: String): Flow<List<LinkedEvent>> {
        return combine(
            careerRepository.observeApplications(uid),
            careerRepository.observeRoadmap(uid)
        ) { applications, roadmap ->
            val seen = mutableSetOf<Pair<String, String>>()
            val events = mutableListOf<LinkedEvent>()

            applications.filter { it.syncToCalendar }.forEach { app ->
                app.deadlineDate
                    ?.let { CareerValidators.parseIsoDateStartOfDayUtcMs(it) }
                    ?.let { deadlineEpochMs ->
                        val key = SOURCE_TYPE_DEADLINE to app.id
                        if (seen.add(key)) {
                            events.add(
                                LinkedEvent(
                                    sourceType = SOURCE_TYPE_DEADLINE,
                                    sourceId = app.id,
                                    atEpochMs = deadlineEpochMs
                                )
                            )
                        }
                    }

                app.interviewAtEpochMs?.let { interviewEpochMs ->
                    val key = SOURCE_TYPE_INTERVIEW to app.id
                    if (seen.add(key)) {
                        events.add(
                            LinkedEvent(
                                sourceType = SOURCE_TYPE_INTERVIEW,
                                sourceId = app.id,
                                atEpochMs = interviewEpochMs
                            )
                        )
                    }
                }
            }

            roadmap?.items
                ?.filter { !it.completed && it.syncToCalendar }
                ?.forEach { item ->
                    item.deadlineDate
                        ?.let { CareerValidators.parseIsoDateStartOfDayUtcMs(it) }
                        ?.let { deadlineEpochMs ->
                            val key = SOURCE_TYPE_ROADMAP_DEADLINE to item.id
                            if (seen.add(key)) {
                                events.add(
                                    LinkedEvent(
                                        sourceType = SOURCE_TYPE_ROADMAP_DEADLINE,
                                        sourceId = item.id,
                                        atEpochMs = deadlineEpochMs
                                    )
                                )
                            }
                        }
                }

            events.sortedBy { it.atEpochMs }
        }
    }

    companion object {
        const val SOURCE_TYPE_DEADLINE = "CAREER_APPLICATION_DEADLINE"
        const val SOURCE_TYPE_INTERVIEW = "CAREER_APPLICATION_INTERVIEW"
        const val SOURCE_TYPE_ROADMAP_DEADLINE = "CAREER_ROADMAP_DEADLINE"
    }
}
