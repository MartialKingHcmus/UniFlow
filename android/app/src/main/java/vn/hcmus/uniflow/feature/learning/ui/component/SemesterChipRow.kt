package vn.hcmus.uniflow.feature.learning.ui.component

import vn.hcmus.uniflow.core.designsystem.CompactFilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.Semester

@Composable
fun SemesterChipRow(
    semesters: List<Semester>,
    selectedSemesterId: String?,
    onSelectSemester: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(
            items = semesters,
            key = { it.semesterId },
        ) { semester ->
            val isSelected = semester.semesterId == selectedSemesterId
            CompactFilterChip(
                selected = isSelected,
                onClick = { onSelectSemester(semester.semesterId) },
                label = { Text(text = semester.name) },
                modifier = Modifier.semantics {
                    contentDescription = if (isSelected) {
                        "Học kỳ ${semester.name}, đang chọn"
                    } else {
                        "Chọn học kỳ ${semester.name}"
                    }
                },
            )
        }
    }
}
