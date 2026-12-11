package ua.kpi.practical_work.pr4.pz16

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import ua.kpi.practical_work.pr4.core.*

enum class MapSortMode(val label: String) {
    DISTANCE("Найближчі (км)"),
    LOAD_DESC("Потужність ↓"),
    STATUS("За статусом")
}

class Pz16ViewModel(application: Application) : AndroidViewModel(application) {

    private val locationTracker = LocationTracker(application)

    private val _userLocation = MutableStateFlow(SmartGridDataset.defaultUserLocation)
    val userLocation: StateFlow<GeoPoint> = _userLocation.asStateFlow()

    private val _gpsStatus = MutableStateFlow("Очікування дозволу геолокації...")
    val gpsStatus: StateFlow<String> = _gpsStatus.asStateFlow()

    private val _permissionGranted = MutableStateFlow(locationTracker.hasLocationPermission())
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _typeFilter = MutableStateFlow<GridObjectType?>(null)
    val typeFilter: StateFlow<GridObjectType?> = _typeFilter.asStateFlow()

    private val _statusFilter = MutableStateFlow<GridObjectStatus?>(null)
    val statusFilter: StateFlow<GridObjectStatus?> = _statusFilter.asStateFlow()

    private val _sortMode = MutableStateFlow(MapSortMode.DISTANCE)
    val sortMode: StateFlow<MapSortMode> = _sortMode.asStateFlow()

    private val _selectedObject = MutableStateFlow<SmartGridObject?>(null)
    val selectedObject: StateFlow<SmartGridObject?> = _selectedObject.asStateFlow()

    // Координати фокусу камери мапи (автоматично зміщуються при виборі об'єкта)
    private val _cameraTarget = MutableStateFlow(SmartGridDataset.defaultUserLocation)
    val cameraTarget: StateFlow<GeoPoint> = _cameraTarget.asStateFlow()

    val visibleObjects: StateFlow<List<SmartGridObject>> = combine(
        _userLocation,
        _typeFilter,
        _statusFilter,
        _sortMode
    ) { userPos, type, status, sort ->
        val filtered = SmartGridDataset.objects.filter { obj ->
            (type == null || obj.type == type) &&
                    (status == null || obj.status == status)
        }
        when (sort) {
            MapSortMode.DISTANCE -> filtered.sortedBy {
                SmartGridDataset.distanceKm(userPos, it.latitude, it.longitude)
            }
            MapSortMode.LOAD_DESC -> filtered.sortedByDescending { it.loadMw }
            MapSortMode.STATUS -> filtered.sortedBy { it.status.ordinal }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SmartGridDataset.objects
    )

    init {
        if (_permissionGranted.value) {
            startLocationListening()
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _permissionGranted.value = granted
        if (granted) {
            startLocationListening()
        } else {
            _gpsStatus.value = "Дозвіл GPS відхилено — використовуються координати Києва за замовчуванням"
        }
    }

    fun startLocationListening() {
        if (!locationTracker.isGpsEnabled()) {
            _gpsStatus.value = "Служба GPS вимкнена — використано базову точку (Київ, КПІ)"
            return
        }
        _gpsStatus.value = "Пошук GPS-сигналу... (базова точка: Київ, КПІ)"
        locationTracker.startUpdates { point, providerInfo ->
            // Якщо емулятор за замовчуванням видав координати США (Маунтін-В'ю),
            // показуємо реальну точку, але дозволяємо одним натисканням повернутися в Київ
            _userLocation.value = point
            _gpsStatus.value = providerInfo
        }
    }

    /**
     * Переміщення тестової GPS-позиції диспетчера у межах Києва (для перевірки на емуляторі).
     */
    fun simulateDispatcherMove() {
        val presets = listOf(
            GeoPoint(50.4495, 30.4567) to "КПІ (Солом'янський р-н)",
            GeoPoint(50.4680, 30.5170) to "Поділ (Контрактова пл.)",
            GeoPoint(50.4520, 30.5980) to "Лівий берег (Дніпровський р-н)"
        )
        val currentIdx = presets.indexOfFirst {
            kotlin.math.abs(it.first.latitude - _userLocation.value.latitude) < 0.002
        }
        val next = presets[(currentIdx + 1) % presets.size]
        _userLocation.value = next.first
        _cameraTarget.value = next.first
        _gpsStatus.value = "Симуляція GPS: ${next.second}"
    }

    fun selectObject(obj: SmartGridObject?) {
        _selectedObject.value = obj
        if (obj != null) {
            _cameraTarget.value = GeoPoint(obj.latitude, obj.longitude)
        }
    }

    fun focusOnUser() {
        _selectedObject.value = null
        _cameraTarget.value = _userLocation.value
    }

    fun setTypeFilter(type: GridObjectType?) { _typeFilter.value = type }
    fun setStatusFilter(status: GridObjectStatus?) { _statusFilter.value = status }
    fun setSortMode(mode: MapSortMode) { _sortMode.value = mode }

    override fun onCleared() {
        super.onCleared()
        locationTracker.stopUpdates()
    }
}