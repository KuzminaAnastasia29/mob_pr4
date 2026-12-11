package ua.kpi.practical_work.pr4.pz15

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_work.pr4.core.GridObjectStatus
import ua.kpi.practical_work.pr4.core.GridObjectType
import java.util.Locale

@Composable
fun Pz15Screen(vm: Pz15ViewModel = viewModel()) {
    val items by vm.filteredObjects.collectAsState()
    val query by vm.searchQuery.collectAsState()
    val selectedType by vm.selectedType.collectAsState()
    val selectedStatus by vm.selectedStatus.collectAsState()
    val minLoad by vm.minLoadMw.collectAsState()
    val sortOption by vm.sortOption.collectAsState()
    val selectedId by vm.selectedObjectId.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "ПЗ №15: Фільтрація, сортування та пошук",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { vm.resetFilters() }) {
                Text("Скинути")
            }
        }

        // Поле пошуку в реальному часі
        OutlinedTextField(
            value = query,
            onValueChange = { vm.onSearchChange(it) },
            label = { Text("Пошук за назвою, кодом або районом") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Фільтр рівня 1: тип енергетичного об'єкта
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { vm.onTypeSelect(null) },
                    label = { Text("Усі типи") }
                )
            }
            items(GridObjectType.entries) { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { vm.onTypeSelect(if (selectedType == type) null else type) },
                    label = { Text(type.label) }
                )
            }
        }

        // Фільтр рівня 2: експлуатаційний статус
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { vm.onStatusSelect(null) },
                    label = { Text("Усі статуси") }
                )
            }
            items(GridObjectStatus.entries) { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { vm.onStatusSelect(if (selectedStatus == status) null else status) },
                    label = { Text(status.label) }
                )
            }
        }

        // Фільтр рівня 3: поріг мінімального навантаження (МВт)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Мін. навант.: ${minLoad.toInt()} МВт", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = minLoad,
                onValueChange = { vm.onMinLoadChange(it) },
                valueRange = 0f..250f,
                modifier = Modifier.weight(1f)
            )
        }

        // Панель сортування за критеріями
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GridSortOption.entries) { option ->
                AssistChip(
                    onClick = { vm.onSortSelect(option) },
                    label = {
                        Text(
                            if (sortOption == option) "✓ ${option.label}" else option.label,
                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Text(
            "Знайдено об'єктів: ${items.size} (натисніть картку для розширених параметрів)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        if (items.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "За заданими критеріями об'єктів Smart Grid не знайдено.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { obj ->
                    val isExpanded = selectedId == obj.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.toggleSelection(obj.id) },
                        border = if (isExpanded) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(obj.name, fontWeight = FontWeight.Bold)
                                Text(
                                    obj.status.label,
                                    color = if (obj.status == GridObjectStatus.OVERLOAD) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                "${obj.type.label} • ${obj.region} • ${"%.1f".format(Locale.US, obj.loadMw)} МВт (${"%.0f".format(Locale.US, obj.loadPercent)}%)",
                                style = MaterialTheme.typography.bodySmall
                            )

                            // Додаткові параметри при виборі елемента користувачем
                            if (isExpanded) {
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                Text("Код об'єкта: ${obj.code} | Напруга: ${obj.voltageKv} кВ", style = MaterialTheme.typography.bodySmall)
                                Text("Номінальна потужність: ${obj.capacityMw} МВт", style = MaterialTheme.typography.bodySmall)
                                Text("Останнє оновлення телеметрії: ${obj.lastUpdated}", style = MaterialTheme.typography.bodySmall)
                                Text("Опис: ${obj.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}