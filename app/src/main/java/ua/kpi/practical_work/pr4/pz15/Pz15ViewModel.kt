package ua.kpi.practical_work.pr4.pz15

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import ua.kpi.practical_work.pr4.core.GridObjectStatus
import ua.kpi.practical_work.pr4.core.GridObjectType
import ua.kpi.practical_work.pr4.core.SmartGridDataset
import ua.kpi.practical_work.pr4.core.SmartGridObject

enum class GridSortOption(val label: String) {
    NAME_ASC("Назва (А–Я)"),
    LOAD_DESC("Потужність (МВт ↓)"),
    LOAD_PERCENT_DESC("Завантаження (% ↓)"),
    UPDATED_DESC("Останнє оновлення")
}

class Pz15ViewModel : ViewModel() {

    private val allObjects = MutableStateFlow(SmartGridDataset.objects)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedType = MutableStateFlow<GridObjectType?>(null) // null = усі типи
    val selectedType: StateFlow<GridObjectType?> = _selectedType.asStateFlow()

    private val _selectedStatus = MutableStateFlow<GridObjectStatus?>(null) // null = усі статуси
    val selectedStatus: StateFlow<GridObjectStatus?> = _selectedStatus.asStateFlow()

    private val _minLoadMw = MutableStateFlow(0f)
    val minLoadMw: StateFlow<Float> = _minLoadMw.asStateFlow()

    private val _sortOption = MutableStateFlow(GridSortOption.LOAD_DESC)
    val sortOption: StateFlow<GridSortOption> = _sortOption.asStateFlow()

    private val _selectedObjectId = MutableStateFlow<Int?>(null)
    val selectedObjectId: StateFlow<Int?> = _selectedObjectId.asStateFlow()

    /**
     * Реактивний конвеєр багаторівневої фільтрації та сортування списку Smart Grid.
     */
    val filteredObjects: StateFlow<List<SmartGridObject>> = combine(
        allObjects,
        _searchQuery,
        _selectedType,
        _selectedStatus,
        combine(_minLoadMw, _sortOption) { minLoad, sort -> minLoad to sort }
    ) { list, query, type, status, (minLoad, sort) ->
        val filtered = list.filter { item ->
            val matchesQuery = query.isBlank() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.region.contains(query, ignoreCase = true) ||
                    item.code.contains(query, ignoreCase = true)
            val matchesType = type == null || item.type == type
            val matchesStatus = status == null || item.status == status
            val matchesMinLoad = item.loadMw >= minLoad.toDouble()
            matchesQuery && matchesType && matchesStatus && matchesMinLoad
        }

        when (sort) {
            GridSortOption.NAME_ASC -> filtered.sortedBy { it.name }
            GridSortOption.LOAD_DESC -> filtered.sortedByDescending { it.loadMw }
            GridSortOption.LOAD_PERCENT_DESC -> filtered.sortedByDescending { it.loadPercent }
            GridSortOption.UPDATED_DESC -> filtered.sortedByDescending { it.lastUpdated }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SmartGridDataset.objects
    )

    fun onSearchChange(value: String) { _searchQuery.value = value }
    fun onTypeSelect(type: GridObjectType?) { _selectedType.value = type }
    fun onStatusSelect(status: GridObjectStatus?) { _selectedStatus.value = status }
    fun onMinLoadChange(value: Float) { _minLoadMw.value = value }
    fun onSortSelect(option: GridSortOption) { _sortOption.value = option }

    fun toggleSelection(id: Int) {
        _selectedObjectId.value = if (_selectedObjectId.value == id) null else id
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedType.value = null
        _selectedStatus.value = null
        _minLoadMw.value = 0f
        _sortOption.value = GridSortOption.LOAD_DESC
    }
}