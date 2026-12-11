package ua.kpi.practical_work.pr4.pz16

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ua.kpi.practical_work.pr4.core.*
import java.util.Locale

@Composable
fun Pz16Screen(vm: Pz16ViewModel = viewModel()) {
    val objects by vm.visibleObjects.collectAsState()
    val userLocation by vm.userLocation.collectAsState()
    val gpsStatus by vm.gpsStatus.collectAsState()
    val permissionGranted by vm.permissionGranted.collectAsState()
    val typeFilter by vm.typeFilter.collectAsState()
    val statusFilter by vm.statusFilter.collectAsState()
    val sortMode by vm.sortMode.collectAsState()
    val selectedObject by vm.selectedObject.collectAsState()
    val cameraTarget by vm.cameraTarget.collectAsState()

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        vm.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "ПЗ №16: GPS та інтерактивна мапа об'єктів Smart Grid",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Рядок статусу GPS та кнопки керування геолокацією
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(gpsStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    String.format(Locale.US, "Моя позиція: %.4f° N, %.4f° E", userLocation.latitude, userLocation.longitude),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = { vm.focusOnUser() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Я тут", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { vm.simulateDispatcherMove() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Змістити GPS", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (!permissionGranted) {
            Button(
                onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Надати дозвіл на доступ до GPS")
            }
        }

        // Інтерактивна геомапа з автофокусом камери, позицією користувача та InfoWindow
        GeoSmartGridMap(
            objects = objects,
            userLocation = userLocation,
            selectedObject = selectedObject,
            cameraTarget = cameraTarget,
            onMarkerSelect = { clicked ->
                vm.selectObject(clicked)
                val idx = objects.indexOfFirst { it.id == clicked.id }
                if (idx >= 0) {
                    scope.launch { listState.animateScrollToItem(idx) }
                }
            },
            onDismissInfoWindow = { vm.selectObject(null) }
        )

        // Багаторівнева фільтрація та сортування для мапи і списку
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = statusFilter == null && typeFilter == null,
                    onClick = { vm.setTypeFilter(null); vm.setStatusFilter(null) },
                    label = { Text("Усі (${SmartGridDataset.objects.size})") }
                )
            }
            items(GridObjectStatus.entries) { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { vm.setStatusFilter(if (statusFilter == st) null else st) },
                    label = { Text(st.label) }
                )
            }
            items(GridObjectType.entries) { tp ->
                FilterChip(
                    selected = typeFilter == tp,
                    onClick = { vm.setTypeFilter(if (typeFilter == tp) null else tp) },
                    label = { Text(tp.label) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(MapSortMode.entries) { mode ->
                AssistChip(
                    onClick = { vm.setSortMode(mode) },
                    label = { Text(if (sortMode == mode) "✓ ${mode.label}" else mode.label) }
                )
            }
        }

        // Синхронізований список об'єктів із розрахунком відстані до користувача
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(objects, key = { _, obj -> obj.id }) { _, obj ->
                val isSelected = selectedObject?.id == obj.id
                val distKm = SmartGridDataset.distanceKm(userLocation, obj.latitude, obj.longitude)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectObject(obj) },
                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(obj.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${obj.type.label} • ${"%.1f".format(Locale.US, obj.loadMw)}/${"%.0f".format(Locale.US, obj.capacityMw)} МВт • ${obj.status.label}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            String.format(Locale.US, "%.1f км", distKm),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoSmartGridMap(
    objects: List<SmartGridObject>,
    userLocation: GeoPoint,
    selectedObject: SmartGridObject?,
    cameraTarget: GeoPoint,
    onMarkerSelect: (SmartGridObject) -> Unit,
    onDismissInfoWindow: () -> Unit
) {
    // Плавне переміщення центру мапи при виборі підстанції зі списку
    val animatedCenterLat by animateFloatAsState(targetValue = cameraTarget.latitude.toFloat(), label = "lat")
    val animatedCenterLng by animateFloatAsState(targetValue = cameraTarget.longitude.toFloat(), label = "lng")

    // Масштаб вікна перегляду мапи у градусах широти та довготи
    val latSpan = 0.14f
    val lngSpan = 0.24f

    Card(
        modifier = Modifier.fillMaxWidth().height(235.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE3F2FD))
        ) {
            val widthDp = maxWidth
            val heightDp = maxHeight

            // Координатна сітка та умовна річка Дніпро + лінії зв'язку
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = Color(0xFFBBDEFB)
                for (i in 1..5) {
                    val x = size.width * i / 6f
                    val y = size.height * i / 6f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Смуга русла Дніпра (приблизна довгота 30.55° E)
                val riverX = ((30.55f - (animatedCenterLng - lngSpan / 2f)) / lngSpan) * size.width
                if (riverX in -40f..(size.width + 40f)) {
                    drawLine(
                        color = Color(0xFF90CAF9),
                        start = Offset(riverX - 18f, 0f),
                        end = Offset(riverX + 22f, size.height),
                        strokeWidth = 24f
                    )
                }

                // Пряма лінія відстані від користувача до обраного об'єкта
                selectedObject?.let { sel ->
                    val ux = ((userLocation.longitude.toFloat() - (animatedCenterLng - lngSpan / 2f)) / lngSpan) * size.width
                    val uy = (1f - (userLocation.latitude.toFloat() - (animatedCenterLat - latSpan / 2f)) / latSpan) * size.height
                    val sx = ((sel.longitude.toFloat() - (animatedCenterLng - lngSpan / 2f)) / lngSpan) * size.width
                    val sy = (1f - (sel.latitude.toFloat() - (animatedCenterLat - latSpan / 2f)) / latSpan) * size.height
                    drawLine(Color(0xFF1565C0), Offset(ux, uy), Offset(sx, sy), strokeWidth = 3f)
                }
            }

            // Маркер поточної GPS-позиції користувача (синя точка)
            val userNx = ((userLocation.longitude.toFloat() - (animatedCenterLng - lngSpan / 2f)) / lngSpan)
            val userNy = 1f - ((userLocation.latitude.toFloat() - (animatedCenterLat - latSpan / 2f)) / latSpan)
            if (userNx in 0.02f..0.98f && userNy in 0.04f..0.96f) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0D47A1),
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset(x = widthDp * userNx - 10.dp, y = heightDp * userNy - 10.dp)
                        .size(20.dp)
                ) {}
            }

            // Маркери енергетичних об'єктів Smart Grid
            objects.forEach { obj ->
                val nx = ((obj.longitude.toFloat() - (animatedCenterLng - lngSpan / 2f)) / lngSpan)
                val ny = 1f - ((obj.latitude.toFloat() - (animatedCenterLat - latSpan / 2f)) / latSpan)
                if (nx in 0.02f..0.95f && ny in 0.04f..0.92f) {
                    val isSelected = selectedObject?.id == obj.id
                    val bgColor = when {
                        isSelected -> Color(0xFF1565C0)
                        obj.status == GridObjectStatus.OVERLOAD -> Color(0xFFC62828)
                        obj.status == GridObjectStatus.MAINTENANCE -> Color(0xFFEF6C00)
                        else -> Color(0xFF2E7D32)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = bgColor,
                        shadowElevation = if (isSelected) 8.dp else 2.dp,
                        modifier = Modifier
                            .offset(x = widthDp * nx - 26.dp, y = heightDp * ny - 12.dp)
                            .clickable { onMarkerSelect(obj) }
                    ) {
                        Text(
                            text = if (isSelected) "● ${obj.code}" else obj.code,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Спливаюче вікно (InfoWindow) при виборі маркера
            selectedObject?.let { sel ->
                val distKm = SmartGridDataset.distanceKm(userLocation, sel.latitude, sel.longitude)
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(sel.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${sel.type.label} • ${sel.status.label} • Відстань: ${"%.1f".format(Locale.US, distKm)} км",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(sel.description, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                        TextButton(onClick = onDismissInfoWindow) {
                            Text("✕")
                        }
                    }
                }
            }
        }
    }
}