package ua.kpi.practical_work.pr4.pz13

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

/**
 * Об'єднаний стан потокової телеметрії Smart Grid (результат combine двох гарячих потоків).
 */
data class GridStreamState(
    val sensorLoadMw: Double = 0.0,
    val generationReserveMw: Double = 0.0,
    val netBalanceMw: Double = 0.0,
    val frequencyHz: Double = 50.00,
    val statusMessage: String = "Ініціалізація потоків Flow...",
    val retryCount: Int = 0,
    val historyLog: List<String> = emptyList()
)

class Pz13ViewModel : ViewModel() {

    // Прапор для демонстрації збою потоку та автоматичного відновлення через retryWhen
    private val injectFaultOnce = AtomicBoolean(false)

    private val _isStreaming = MutableStateFlow(true)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _uiState = MutableStateFlow(GridStreamState())
    val uiState: StateFlow<GridStreamState> = _uiState.asStateFlow()

    /**
     * Гарячий потік №1 (shareIn): телеметрія споживання енергосистеми з датчиків ПС.
     * Включає оператори map (калібрування втрат 3%) та filter (відсікання нульових викидів).
     */
    private val substationLoadHotFlow: SharedFlow<Double> = flow {
        while (true) {
            delay(1000L)
            if (!_isStreaming.value) continue
            if (injectFaultOnce.compareAndSet(true, false)) {
                throw IllegalStateException("Короткочасний збій датчика телеметрії SCADA")
            }
            val rawLoad = 180.0 + Random.nextDouble(-18.0, 35.0)
            emit(rawLoad)
        }
    }
        .map { raw -> raw * 1.03 } // Врахування технологічних втрат у мережі (+3%)
        .filter { calibrated -> calibrated > 100.0 } // Фільтрація некоректних вимірів
        .retryWhen { cause, attempt ->
            _uiState.update { state ->
                state.copy(
                    statusMessage = "Збій потоку: ${cause.message}. Автоповтор #${attempt + 1} через 1.5 с...",
                    retryCount = state.retryCount + 1,
                    historyLog = (listOf("⚠ Помилка: ${cause.message} (retry #${attempt + 1})") + state.historyLog).take(6)
                )
            }
            delay(1500L)
            true // Автоматичне перезапускання збору даних
        }
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            replay = 1
        )

    /**
     * Гарячий потік №2 (shareIn): доступна генерація та резерв накопичувачів BESS.
     */
    private val generationForecastHotFlow: SharedFlow<Double> = flow {
        while (true) {
            delay(1400L)
            if (!_isStreaming.value) continue
            val availableGen = 210.0 + Random.nextDouble(-12.0, 22.0)
            emit(availableGen)
        }
    }
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            replay = 1
        )

    init {
        startCombiningFlows()
    }

    /**
     * Об'єднання двох незалежних потоків даних за допомогою оператора combine.
     */
    private fun startCombiningFlows() {
        viewModelScope.launch {
            combine(substationLoadHotFlow, generationForecastHotFlow) { loadMw, genMw ->
                val balance = genMw - loadMw
                // Пропорційне відхилення частоти від номіналу 50.00 Гц залежно від дисбалансу
                val freq = 50.0 + (balance / 1000.0).coerceIn(-0.15, 0.15)
                Triple(loadMw, genMw, balance to freq)
            }
                .catch { e ->
                    _uiState.update { it.copy(statusMessage = "Критична помилка потоку: ${e.message}") }
                }
                .collect { (loadMw, genMw, pair) ->
                    val (balance, freq) = pair
                    val stateTag = if (balance >= 0) "ПРОФІЦИТ (+${"%.1f".format(balance)} МВт)"
                    else "ДЕФІЦИТ (${"%.1f".format(balance)} МВт)"
                    val logEntry = "Навант.: ${"%.1f".format(loadMw)} | Генер.: ${"%.1f".format(genMw)} | $stateTag"

                    _uiState.update { current ->
                        current.copy(
                            sensorLoadMw = loadMw,
                            generationReserveMw = genMw,
                            netBalanceMw = balance,
                            frequencyHz = freq,
                            statusMessage = "Потоки успішно об'єднані (combine) • Стан: $stateTag",
                            historyLog = (listOf(logEntry) + current.historyLog).take(6)
                        )
                    }
                }
        }
    }

    fun toggleStreaming() {
        _isStreaming.value = !_isStreaming.value
        if (!_isStreaming.value) {
            _uiState.update { it.copy(statusMessage = "Збір телеметрії призупинено користувачем") }
        }
    }

    fun simulateSensorError() {
        injectFaultOnce.set(true)
    }
}