package ua.kpi.practical_work.pr4.pz14

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ua.kpi.practical_work.pr4.core.GridObjectStatus
import ua.kpi.practical_work.pr4.core.SmartGridDataset
import ua.kpi.practical_work.pr4.core.SmartGridObject
import java.util.Locale

@Composable
fun Pz14Screen() {
    val objects = remember { SmartGridDataset.objects }
    var selectedObject by remember { mutableStateOf<SmartGridObject?>(objects.first()) }
    var detailObject by remember { mutableStateOf<SmartGridObject?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Екран детальної інформації (вимога середнього рівня складності)
    if (detailObject != null) {
        val obj = detailObject!!
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = { detailObject = null }) {
                Text("← Назад до списку та мапи")
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${obj.code} • ${obj.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Тип об'єкта: ${obj.type.label}")
                    Text("Район: ${obj.region}")
                    Text("Клас напруги: ${obj.voltageKv} кВ")
                    Text(
                        String.format(
                            Locale.US,
                            "Навантаження: %.1f / %.1f МВт (%.1f%%)",
                            obj.loadMw, obj.capacityMw, obj.loadPercent
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Стан: ${obj.status.label}")
                    Text(
                        String.format(Locale.US, "Координати: %.4f° N, %.4f° E", obj.latitude, obj.longitude),
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider()
                    Text("Опис: ${obj.description}")
                    Text("Останнє оновлення: ${obj.lastUpdated}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "ПЗ №14: LazyColumn + інтерактивна мапа Smart Grid",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Верхня частина — інтерактивна схематична мапа Київського енерговузла
        SmartGridInteractiveMiniMap(
            objects = objects,
            selectedObject = selectedObject,
            onMarkerClick = { clicked ->
                selectedObject = clicked
                val idx = objects.indexOfFirst { it.id == clicked.id }
                if (idx >= 0) {
                    coroutineScope.launch { listState.animateScrollToItem(idx) }
                }
            }
        )

        selectedObject?.let { sel ->
            Text(
                "Фокус мапи: ${sel.name} (${sel.latitude}, ${sel.longitude})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Нижня частина — динамічний список карток (LazyColumn), синхронізований із мапою
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(objects, key = { _, item -> item.id }) { _, item ->
                val isSelected = selectedObject?.id == item.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedObject = item },
                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold)
                            Text("${item.type.label} • ${item.status.label}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                String.format(Locale.US, "Навант.: %.1f / %.1f МВт", item.loadMw, item.capacityMw),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { detailObject = item }) {
                            Text("Деталі")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartGridInteractiveMiniMap(
    objects: List<SmartGridObject>,
    selectedObject: SmartGridObject?,
    onMarkerClick: (SmartGridObject) -> Unit
) {
    // Межі координат Київського енерговузла для відображення на мапі
    val minLat = 50.38
    val maxLat = 50.53
    val minLng = 30.42
    val maxLng = 30.66

    Card(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE8F1F5))
        ) {
            val widthDp = maxWidth
            val heightDp = maxHeight

            // Сітка координат та лінії електропередач між вузлами Smart Grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = Color(0xFFCFDCE3)
                for (i in 1..4) {
                    val x = size.width * i / 5f
                    val y = size.height * i / 5f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Умовна магістральна ЛЕП, що з'єднує підстанції
                val points = objects.map { obj ->
                    val nx = ((obj.longitude - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.08f, 0.92f)
                    val ny = (1f - (obj.latitude - minLat) / (maxLat - minLat)).toFloat().coerceIn(0.12f, 0.88f)
                    Offset(nx * size.width, ny * size.height)
                }
                for (i in 0 until points.size - 1) {
                    drawLine(
                        color = Color(0xFF607D8B),
                        start = points[i],
                        end = points[i + 1],
                        strokeWidth = 3f
                    )
                }
            }

            // Інтерактивні маркери підстанцій
            objects.forEach { obj ->
                val nx = ((obj.longitude - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.08f, 0.88f)
                val ny = (1f - (obj.latitude - minLat) / (maxLat - minLat)).toFloat().coerceIn(0.10f, 0.82f)
                val isSelected = selectedObject?.id == obj.id

                val markerColor = when {
                    isSelected -> Color(0xFF1565C0)
                    obj.status == GridObjectStatus.OVERLOAD -> Color(0xFFC62828)
                    obj.status == GridObjectStatus.MAINTENANCE -> Color(0xFFEF6C00)
                    else -> Color(0xFF2E7D32)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = markerColor,
                    shadowElevation = if (isSelected) 8.dp else 2.dp,
                    modifier = Modifier
                        .offset(x = widthDp * nx - 28.dp, y = heightDp * ny - 14.dp)
                        .clickable { onMarkerClick(obj) }
                ) {
                    Text(
                        text = if (isSelected) "★ ${obj.code}" else obj.code,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}