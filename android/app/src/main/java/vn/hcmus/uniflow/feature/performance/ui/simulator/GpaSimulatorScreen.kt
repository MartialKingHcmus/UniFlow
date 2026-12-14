package vn.hcmus.uniflow.feature.performance.ui.simulator

import vn.hcmus.uniflow.core.settings.*
import vn.hcmus.uniflow.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.ui.localizedLabel
import vn.hcmus.uniflow.core.ui.resolve
import vn.hcmus.uniflow.core.ui.localizedNumber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpaSimulatorScreen(
    viewModel: SimulatorViewModel = remember { SimulatorViewModel() }
) {
    val strings = LocalResources.current
    val layout = LocalUserSettings.current
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = if (layout.density == DisplayDensity.COMPACT) 48.dp else 56.dp,
                title = {
                    Text(
                        text = strings.getString(R.string.perf_simulator_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is SimulatorUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is SimulatorUiState.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentState.message.resolve(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is SimulatorUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentState.message.resolve(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.retry() }) {
                        Text(strings.getString(R.string.common_retry))
                    }
                }
            }
            is SimulatorUiState.Success -> {
                val data = currentState.data
                val sim = data.simulation

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(layout.inset),
                    verticalArrangement = Arrangement.spacedBy(layout.gap)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(layout.inset)) {
                                Text(
                                    text = strings.getString(R.string.perf_current_gpa, localizedNumber(sim.currentGpa)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.getString(R.string.perf_credits_summary, sim.completedCredits, data.goal.totalRequiredCredits, sim.remainingCredits),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.getString(R.string.perf_choose_goal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                GraduationClassification.EXCELLENT,
                                GraduationClassification.GOOD,
                                GraduationClassification.FAIR
                            ).forEach { cls ->
                                FilterChip(
                                    selected = data.goal.classification == cls,
                                    onClick = { viewModel.selectClassification(cls) },
                                    label = { Text("${cls.localizedLabel()} (${localizedNumber(cls.minGpa)})") }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.getString(R.string.perf_program_credits),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(130, 138, 140).forEach { credits ->
                                FilterChip(
                                    selected = data.goal.totalRequiredCredits == credits,
                                    onClick = { viewModel.updateTotalRequiredCredits(credits) },
                                    label = { Text(strings.getString(R.string.perf_credits, credits)) }
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (sim.isFeasible) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(layout.inset)) {
                                Text(
                                    text = strings.getString(R.string.perf_result_title, data.goal.classification.localizedLabel()),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.getString(R.string.perf_required_average, sim.remainingCredits, localizedNumber(sim.requiredAverage)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sim.isFeasible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (sim.isFeasible) {
                                        strings.getString(R.string.perf_feasible)
                                    } else {
                                        strings.getString(R.string.perf_infeasible)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (sim.isFeasible) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.getString(R.string.perf_gpa_history),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    items(data.semesterHistory) { point ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(point.semester, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = localizedNumber(point.gpa),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (point.gpa / 4.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

