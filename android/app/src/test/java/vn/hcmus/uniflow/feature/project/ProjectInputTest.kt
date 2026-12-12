package vn.hcmus.uniflow.feature.project

import org.junit.Assert.*
import org.junit.Test
import vn.hcmus.uniflow.feature.project.domain.ChecklistItem
import vn.hcmus.uniflow.feature.project.domain.ProjectInput
import java.math.BigDecimal
import java.util.TimeZone

class ProjectInputTest {
    @Test fun namesSupportVietnameseAndEmojiButRejectInvisibleAndBrokenUnicode() {
        assertNull(ProjectInput.titleError("  Đồ án học kỳ 🚀  "))
        for (name in listOf("", "  ", "\u00A0\u200B\uFEFF", "\u200C\u200D", "a\nb", "a\u2028b", "a\u0000b", "\uD83D", "\uDE80"))
            assertNotNull(name, ProjectInput.titleError(name))
        assertEquals("Đồ án", ProjectInput.clean("\u00A0 Đồ án \u200B"))
    }
    @Test fun nameBoundariesMatchBackendUtf16Length() {
        assertNull(ProjectInput.titleError("x".repeat(200)))
        assertNotNull(ProjectInput.titleError("x".repeat(201)))
        assertNull(ProjectInput.titleError("🚀".repeat(100)))
        assertNotNull(ProjectInput.titleError("🚀".repeat(101)))
    }
    @Test fun descriptionsAllowParagraphsButRejectOverLimitAndControlCharacters() {
        assertNull(ProjectInput.descriptionError(""))
        assertNull(ProjectInput.descriptionError("Dòng 1\nDòng 2\tGhi chú"))
        assertNull(ProjectInput.descriptionError("x".repeat(4000)))
        assertNotNull(ProjectInput.descriptionError("x".repeat(4001)))
        assertNotNull(ProjectInput.descriptionError("abc\u0000"))
        assertNotNull(ProjectInput.descriptionError("\uD83D"))
    }
    @Test fun hoursAcceptLocaleDecimalsIncludingBothBoundaries() {
        for (value in listOf("0", "1000", "1000,000", " 2,5 ", "2.50")) assertNull(value, ProjectInput.hoursError(value))
        assertEquals(2.5, ProjectInput.hours("2,5"), 0.0)
        assertEquals(1000.0, ProjectInput.hours("1000.000"), 0.0)
        val tiny = BigDecimal.valueOf(Double.MIN_VALUE).toPlainString()
        assertNull(ProjectInput.hoursError(tiny))
        assertEquals(Double.MIN_VALUE, ProjectInput.hours(tiny), 0.0)
    }
    @Test fun hoursRejectNaNInfinityNegativeOverflowAndAmbiguousSeparators() {
        for (value in listOf("", " ", "-1", "-0", "1000.001", "NaN", "Infinity", "1e3", "1,000.5", "2..5", ".5", "2,", "1".repeat(10000), "0." + "0".repeat(400) + "1"))
            assertNotNull(value.take(40), ProjectInput.hoursError(value))
    }
    @Test fun pastedInviteCodesNormalizeWithoutAcceptingForeignCharacters() {
        val copied = " abcd-ef01 2345\n6789\u00A0"
        assertEquals("ABCDEF0123456789", ProjectInput.inviteCode(copied))
        assertNull(ProjectInput.inviteError(copied))
        for (value in listOf("", "ABC", "0".repeat(17), "GBCDEF0123456789", "ΑBCDEF0123456789", "https://example.com/ABCDEF0123456789"))
            assertNotNull(value, ProjectInput.inviteError(value))
    }
    @Test fun checklistDetectsDuplicateNamesAndDoesNotSilentlyExceedThirty() {
        val existing = listOf(ChecklistItem("Thiết kế"), ChecklistItem("Café"))
        assertNotNull(ProjectInput.checklistItemError("  THIẾT   KẾ ", existing))
        assertNotNull(ProjectInput.checklistItemError("Cafe\u0301", existing))
        assertNull(ProjectInput.checklistItemError("Lập trình", existing))
        assertNotNull(ProjectInput.checklistItemError(" ", existing))
        assertNotNull(ProjectInput.checklistItemError("Mới", List(30) { ChecklistItem("Mục $it") }))
    }
    @Test fun datesAreStrictOptionalAndMayIntentionallyBeInThePast() {
        val utc = TimeZone.getTimeZone("UTC")
        assertNull(ProjectInput.deadline("", utc))
        assertNull(ProjectInput.deadlineError("29/02/2024 23:59", utc))
        assertNull(ProjectInput.deadlineError("01/01/2020 12:00", utc))
        assertEquals(0L, ProjectInput.deadline("01/01/1970 00:00", utc))
        for (value in listOf("29/02/2025 12:00", "31/04/2026 12:00", "13/13/2026 12:00", "13/12/2026 24:00", "13/12/2026 12:60", "13/12/2026 12:00abc", "1/1/2026 12:00", "31/12/1969 23:59"))
            assertNotNull(value, ProjectInput.deadlineError(value, utc))
    }
    @Test fun datePickerRoundTripsLocalDayWithoutUtcDateShift() {
        for (zone in listOf("Asia/Ho_Chi_Minh", "America/Los_Angeles")) {
            val tz = TimeZone.getTimeZone(zone)
            val local = ProjectInput.deadline("13/12/2026 00:30", tz)!!
            val utcDay = ProjectInput.pickerDay(local, tz)
            assertEquals("13/12/2026 00:00", ProjectInput.deadlineText(utcDay, TimeZone.getTimeZone("UTC")))
            assertEquals(local, ProjectInput.fromPicker(utcDay, 0, 30, tz))
        }
    }
    @Test fun impossibleDaylightSavingTimeIsRejectedRatherThanShifted() {
        val ny = TimeZone.getTimeZone("America/New_York")
        assertNotNull(ProjectInput.deadlineError("10/03/2024 02:30", ny))
        val day = ProjectInput.deadline("10/03/2024 00:00", TimeZone.getTimeZone("UTC"))!!
        assertThrows(IllegalArgumentException::class.java) { ProjectInput.fromPicker(day, 2, 30, ny) }
    }
    @Test fun searchSupportsVietnameseWithoutModifyingStoredNames() {
        assertEquals("do an nhom", ProjectInput.searchKey(" ĐỒ  ÁN nhóm "))
        assertTrue(ProjectInput.searchKey("Ứng dụng UniFlow").contains(ProjectInput.searchKey("ung dung")))
    }
}
