package ua.kpi.practical_work.pr4.pz13

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

@Composable
fun Pz13Screen(vm: Pz13ViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val isStreaming by vm.isStreaming.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "ПЗ №13: Flow та Coroutines (Smart Grid)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Гарячі потоки (shareIn) + map/filter + combine + retryWhen",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Картка поточного статусу та об'єднаних показників
        item {
            val isDeficit = state.netBalanceMw < 0
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDeficit) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Оперативний баланс мережі (реальний час)", fontWeight = FontWeight.Bold)
                    Text(
                        String.format(
                            Locale.US,
                            "Потік 1 — Навантаження підстанцій (map +3%%): %.2f МВт",
                            state.sensorLoadMw
                        )
                    )
                    Text(
                        String.format(
                            Locale.US,
                            "Потік 2 — Генерація та резерв BESS: %.2f МВт",
                            state.generationReserveMw
                        )
                    )
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text(
                        String.format(
                            Locale.US,
                            "Комбінований баланс: %+.2f МВт | Частота: %.3f Гц",
                            state.netBalanceMw,
                            state.frequencyHz
                        ),
                        fontWeight = FontWeight.Bold
                    )
                    Text("Статус: ${state.statusMessage}", style = MaterialTheme.typography.bodySmall)
                    Text("Кількість автовідновлень (retryWhen): ${state.retryCount}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Керування потоками та симуляція збою для тестування retryWhen
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { vm.toggleStreaming() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isStreaming) "Пауза потоку" else "Відновити потік")
                }
                OutlinedButton(
                    onClick = { vm.simulateSensorError() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Змоделювати збій")
                }
            }
        }

        // Стрічка останніх пакетів телеметрії
        item {
            Text("Останні оброблені пакети Flow:", fontWeight = FontWeight.SemiBold)
        }

        items(state.historyLog) { entry ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = entry,
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}