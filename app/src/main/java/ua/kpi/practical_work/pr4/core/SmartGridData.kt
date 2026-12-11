package ua.kpi.practical_work.pr4.core

import kotlin.math.*

/**
 * Типи енергетичних об'єктів системи розподілу електроенергії (Smart Grid).
 */
enum class GridObjectType(val label: String) {
    TRUNK_SUBSTATION("Магістральна ПС"),
    DISTRIBUTION_SUBSTATION("Розподільча ПС"),
    BATTERY_STORAGE("Накопичувач BESS"),
    SMART_HUB("Інтелектуальний вузол")
}

/**
 * Поточний експлуатаційний стан об'єкта.
 */
enum class GridObjectStatus(val label: String) {
    NORMAL("Норма"),
    OVERLOAD("Перевантаження"),
    MAINTENANCE("Обслуговування")
}

/**
 * Основна модель енергетичного об'єкта Smart Grid з географічними координатами.
 */
data class SmartGridObject(
    val id: Int,
    val code: String,
    val name: String,
    val type: GridObjectType,
    val region: String,
    val voltageKv: Double,
    val loadMw: Double,
    val capacityMw: Double,
    val status: GridObjectStatus,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val lastUpdated: String
) {
    val loadPercent: Double
        get() = if (capacityMw > 0.0) (loadMw / capacityMw) * 100.0 else 0.0
}

/**
 * Координатна точка (аналог LatLng для геоінформаційних обчислень).
 */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

/**
 * Тестовий набір вузлів розподілу електроенергії Київського енерговузла.
 */
object SmartGridDataset {
    // Базова координата користувача (КПІ ім. Ігоря Сікорського, Київ)
    val defaultUserLocation = GeoPoint(50.4495, 30.4567)

    val objects: List<SmartGridObject> = listOf(
        SmartGridObject(
            id = 1,
            code = "SG-KV-330",
            name = "ПС-330 кВ «Північна»",
            type = GridObjectType.TRUNK_SUBSTATION,
            region = "Оболонський район",
            voltageKv = 330.0,
            loadMw = 248.5,
            capacityMw = 300.0,
            status = GridObjectStatus.NORMAL,
            latitude = 50.5142,
            longitude = 30.4890,
            description = "Опорна магістральна підстанція північного кільця з автоматичним балансуванням фаз.",
            lastUpdated = "2026-12-11 09:45"
        ),
        SmartGridObject(
            id = 2,
            code = "SG-KV-110-S",
            name = "ПС-110 кВ «Солом'янська»",
            type = GridObjectType.DISTRIBUTION_SUBSTATION,
            region = "Солом'янський район",
            voltageKv = 110.0,
            loadMw = 104.8,
            capacityMw = 110.0,
            status = GridObjectStatus.OVERLOAD,
            latitude = 50.4325,
            longitude = 30.4612,
            description = "Міський розподільчий вузол із підвищеним піковим споживанням у житловому секторі.",
            lastUpdated = "2026-12-11 10:12"
        ),
        SmartGridObject(
            id = 3,
            code = "SG-KV-BESS-1",
            name = "СНЕ «Шулявський резерв»",
            type = GridObjectType.BATTERY_STORAGE,
            region = "Солом'янський район",
            voltageKv = 35.0,
            loadMw = 42.0,
            capacityMw = 60.0,
            status = GridObjectStatus.NORMAL,
            latitude = 50.4551,
            longitude = 30.4455,
            description = "Система накопичення енергії (BESS) для згладжування піків і частотного регулювання.",
            lastUpdated = "2026-12-11 10:18"
        ),
        SmartGridObject(
            id = 4,
            code = "SG-KV-110-P",
            name = "ПС-110 кВ «Подільська»",
            type = GridObjectType.DISTRIBUTION_SUBSTATION,
            region = "Подільський район",
            voltageKv = 110.0,
            loadMw = 98.4,
            capacityMw = 105.0,
            status = GridObjectStatus.OVERLOAD,
            latitude = 50.4718,
            longitude = 30.5145,
            description = "Вузол живлення центрально-подільського кластера з телеметрією IEC 61850.",
            lastUpdated = "2026-12-11 10:05"
        ),
        SmartGridObject(
            id = 5,
            code = "SG-KV-220-D",
            name = "ПС-220 кВ «Дніпровська»",
            type = GridObjectType.TRUNK_SUBSTATION,
            region = "Дніпровський район",
            voltageKv = 220.0,
            loadMw = 152.0,
            capacityMw = 220.0,
            status = GridObjectStatus.NORMAL,
            latitude = 50.4540,
            longitude = 30.6015,
            description = "Лівобережна магістральна підстанція з двосторонніми перетоками потужності.",
            lastUpdated = "2026-12-11 09:58"
        ),
        SmartGridObject(
            id = 6,
            code = "SG-KV-HUB-2",
            name = "Вузол «Голосіївський Smart Hub»",
            type = GridObjectType.SMART_HUB,
            region = "Голосіївський район",
            voltageKv = 35.0,
            loadMw = 18.5,
            capacityMw = 50.0,
            status = GridObjectStatus.MAINTENANCE,
            latitude = 50.3985,
            longitude = 30.5060,
            description = "Інтелектуальний розподільчий пункт на плановій профілактиці релейного захисту.",
            lastUpdated = "2026-12-11 08:30"
        ),
        SmartGridObject(
            id = 7,
            code = "SG-KV-BESS-2",
            name = "СНЕ «Позняки-Енерго»",
            type = GridObjectType.BATTERY_STORAGE,
            region = "Дарницький район",
            voltageKv = 35.0,
            loadMw = 51.2,
            capacityMw = 65.0,
            status = GridObjectStatus.NORMAL,
            latitude = 50.4022,
            longitude = 30.6320,
            description = "Лівобережний буферний накопичувач для підтримки вечірнього піку споживання.",
            lastUpdated = "2026-12-11 10:15"
        )
    )

    /**
     * Обчислення географічної відстані між двома точками на Землі (формула гаверсинуса), км.
     */
    fun distanceKm(from: GeoPoint, toLat: Double, toLng: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(toLat - from.latitude)
        val dLng = Math.toRadians(toLng - from.longitude)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(toLat)) *
                sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}