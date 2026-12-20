package vn.hcmus.uniflow.feature.project

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.core.settings.meetingReminderOptions
import vn.hcmus.uniflow.feature.project.notifications.MeetingReminder
import vn.hcmus.uniflow.feature.project.notifications.pending
import vn.hcmus.uniflow.feature.project.notifications.remindAt

class MeetingReminderTest {
    @Test fun everySupportedLeadTimeUsesTheConfirmedMeetingStart() {
        val meeting = MeetingReminder("project/meeting/start", "Sprint", 7_200_000)
        assertEquals(listOf(6_900_000L, 6_600_000L, 6_300_000L, 5_400_000L, 3_600_000L),
            meetingReminderOptions.map(meeting::remindAt))
    }

    @Test fun theNextAlarmSkipsStartedMeetingsAndRemindersAlreadyDelivered() {
        val started = MeetingReminder("old", "Past", 300_000)
        val delivered = MeetingReminder("sent", "Already sent", 700_000)
        val upcoming = MeetingReminder("next", "Upcoming", 900_000)
        val pending = listOf(started, delivered, upcoming).pending(setOf(delivered.key), 300_000)
        assertEquals(listOf(upcoming), pending)
        assertEquals(600_000L, pending.minOf { it.remindAt(5) })
    }
}
