package com.example.game

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

data class CityBuilding(
    val rect: Rect,
    val heightFactor: Float,
    val wallColor: Color,
    val roofColor: Color,
    val label: String? = null,
    val hasHelipad: Boolean = false
)

data class StuntRamp(
    val rect: Rect,
    val angleRad: Float,
    val label: String
)

data class WorldShop(
    val type: ShopType,
    val name: String,
    val x: Float,
    val y: Float
)

data class DistrictZone(
    val name: String,
    val rect: Rect,
    val groundColor: Color
)

object WorldData {
    const val WORLD_SIZE = 3600f
    const val OCEAN_WIDTH = 320f
    const val BEACH_END_X = 540f
    const val ROAD_WIDTH = 136f

    // Clean grid of avenues & streets so vehicles drive smoothly without collisions inside road lanes
    val verticalRoads = listOf(640f, 1280f, 1920f, 2560f, 3200f)
    val horizontalRoads = listOf(420f, 1060f, 1700f, 2340f, 2980f)

    val districts = listOf(
        DistrictZone("Vespucci Beach", Rect(0f, 0f, 560f, 2850f), Color(0xFFD6BA8A)),
        DistrictZone("Vinewood Hills", Rect(560f, 0f, 3600f, 980f), Color(0xFF283A2C)),
        DistrictZone("Downtown Los Santos", Rect(560f, 980f, 2480f, 2260f), Color(0xFF262C36)),
        DistrictZone("Palomino Industrial", Rect(2480f, 980f, 3600f, 2850f), Color(0xFF2E2B29)),
        DistrictZone("Grove District", Rect(560f, 2260f, 2480f, 2900f), Color(0xFF2A3229)),
        DistrictZone("LSIA Airport", Rect(340f, 2900f, 3600f, 3600f), Color(0xFF222831))
    )

    val buildings: List<CityBuilding> = buildList {
        // Vinewood Mansions & Studios (between 420 and 1060)
        add(CityBuilding(Rect(760f, 140f, 1120f, 310f), 0.25f, Color(0xFF4B3D30), Color(0xFF8A6F56), "VINEWOOD MANSION"))
        add(CityBuilding(Rect(1420f, 140f, 1780f, 310f), 0.28f, Color(0xFF3E4A59), Color(0xFF64748B), "GALILEO OBSERVATORY"))
        add(CityBuilding(Rect(2060f, 150f, 2420f, 310f), 0.24f, Color(0xFF475569), Color(0xFF94A3B8)))
        add(CityBuilding(Rect(2700f, 150f, 3080f, 320f), 0.26f, Color(0xFF4A3B32), Color(0xFF785C4B)))

        // Between y=420 and y=1060 (Row 1)
        add(CityBuilding(Rect(760f, 540f, 1150f, 920f), 0.38f, Color(0xFF334155), Color(0xFF475569), "SAFEHOUSE"))
        add(CityBuilding(Rect(1410f, 540f, 1790f, 920f), 0.45f, Color(0xFF293548), Color(0xFF3B4A62), "ECLIPSE TOWERS"))
        add(CityBuilding(Rect(2050f, 540f, 2430f, 920f), 0.36f, Color(0xFF3F3F46), Color(0xFF52525B), "VINEWOOD BOWL"))
        add(CityBuilding(Rect(2690f, 540f, 3080f, 920f), 0.30f, Color(0xFF374151), Color(0xFF4B5563)))

        // Between y=1060 and y=1700 (Downtown Core Row 2)
        add(CityBuilding(Rect(760f, 1180f, 1150f, 1560f), 0.55f, Color(0xFF1E293B), Color(0xFF334155), "DEL PERRO PLAZA"))
        add(CityBuilding(Rect(1410f, 1180f, 1790f, 1560f), 0.52f, Color(0xFF2C2338), Color(0xFF4C3A69), "VANGELICO"))
        add(CityBuilding(Rect(2050f, 1180f, 2430f, 1560f), 0.42f, Color(0xFF1E3A5F), Color(0xFF2D5382), "MISSION ROW PD", hasHelipad = true))
        add(CityBuilding(Rect(2690f, 1180f, 3080f, 1560f), 0.34f, Color(0xFF44403C), Color(0xFF57534E), "DOCKS DEPOT"))

        // Between y=1700 and y=2340 (Downtown South Row 3)
        add(CityBuilding(Rect(760f, 1820f, 1150f, 2200f), 0.44f, Color(0xFF374151), Color(0xFF4B5563), "VESPUCCI MALL"))
        add(CityBuilding(Rect(1410f, 1820f, 1790f, 2200f), 0.85f, Color(0xFF0F172A), Color(0xFF1E293B), "MAZE BANK", hasHelipad = true))
        add(CityBuilding(Rect(2050f, 1820f, 2430f, 2200f), 0.46f, Color(0xFF451A1A), Color(0xFF7F1D1D), "PILLBOX EMS", hasHelipad = true))
        add(CityBuilding(Rect(2690f, 1820f, 3080f, 2200f), 0.32f, Color(0xFF3B3026), Color(0xFF5C4B3B), "RAIL YARD"))

        // Between y=2340 and y=2980 (Grove & Industrial Row 4)
        add(CityBuilding(Rect(760f, 2460f, 1150f, 2830f), 0.28f, Color(0xFF3F3D34), Color(0xFF57534E), "LA PUERTA"))
        add(CityBuilding(Rect(1410f, 2460f, 1790f, 2830f), 0.22f, Color(0xFF213B2A), Color(0xFF2F543C), "GROVE STREET"))
        add(CityBuilding(Rect(2050f, 2460f, 2430f, 2830f), 0.26f, Color(0xFF363636), Color(0xFF525252), "LS CUSTOMS"))
        add(CityBuilding(Rect(2690f, 2460f, 3080f, 2830f), 0.30f, Color(0xFF27303D), Color(0xFF3E4C5E), "TERMINAL CARGO"))

        // Airport Hangars (South of 2980)
        add(CityBuilding(Rect(2060f, 3120f, 2430f, 3440f), 0.30f, Color(0xFF1F2937), Color(0xFF374151), "LSIA TERMINAL"))
        add(CityBuilding(Rect(2700f, 3120f, 3080f, 3440f), 0.28f, Color(0xFF334155), Color(0xFF475569), "HANGAR 4"))
    }

    val stuntRamps = listOf(
        StuntRamp(Rect(615f, 1340f, 665f, 1420f), -1.57f, "DEL PERRO LAUNCH"),
        StuntRamp(Rect(1540f, 1675f, 1620f, 1725f), 0f, "MAZE PLAZA JUMP"),
        StuntRamp(Rect(2535f, 2020f, 2585f, 2100f), -1.57f, "OLYMPIC FLYOVER"),
        StuntRamp(Rect(1140f, 3215f, 1230f, 3265f), 0f, "LSIA RUNWAY RAMP")
    )

    val shops = listOf(
        WorldShop(ShopType.AMMU_NATION, "Ammu-Nation Downtown", 1840f, 1610f),
        WorldShop(ShopType.AMMU_NATION, "Ammu-Nation Palomino", 2640f, 1020f),
        WorldShop(ShopType.LS_CUSTOMS, "LS Customs Garage", 1980f, 2400f),
        WorldShop(ShopType.LS_CUSTOMS, "LS Customs Airport", 1820f, 3040f)
    )

    val hospitalSpawn = Pair(2010f, 2290f)
    val policeSpawn = Pair(1990f, 1630f)

    fun districtAt(x: Float, y: Float): String {
        return districts.firstOrNull { x >= it.rect.left && x <= it.rect.right && y >= it.rect.top && y <= it.rect.bottom }?.name
            ?: "Los Santos"
    }

    fun initialPickups(): List<WorldPickup> = listOf(
        WorldPickup(1, PickupKind.HEALTH, 2020f, 2240f, 50),
        WorldPickup(2, PickupKind.ARMOR, 1890f, 1590f, 50),
        WorldPickup(3, PickupKind.CASH, 1340f, 2290f, 1500),
        WorldPickup(4, PickupKind.AMMO, 1220f, 1020f, 40),
        WorldPickup(5, PickupKind.CASH, 960f, 3240f, 3000),
        WorldPickup(6, PickupKind.HEALTH, 600f, 1700f, 50),
        WorldPickup(7, PickupKind.ARMOR, 2560f, 2340f, 50),
        WorldPickup(8, PickupKind.CASH, 2560f, 420f, 2000)
    )

    fun initialVehicles(ownedColor: Color): List<VehicleEntity> = listOf(
        VehicleEntity(1, VehicleType.SUPERCAR, 960f, 390f, 0f, color = Color(0xFFEF4444), isPlayerOwned = true),
        VehicleEntity(2, VehicleType.MUSCLE, 1330f, 2310f, -1.57f, color = ownedColor, isPlayerOwned = true),
        VehicleEntity(3, VehicleType.SPORTS_BIKE, 1210f, 520f, 0f, color = Color(0xFF38BDF8), isPlayerOwned = true),
        VehicleEntity(4, VehicleType.SUPERCAR, 920f, 3240f, 0f, color = Color(0xFFFACC15), isPlayerOwned = true),
        VehicleEntity(5, VehicleType.POLICE_CRUISER, 1980f, 1590f, 3.14f, color = Color(0xFF0F172A)),
        VehicleEntity(6, VehicleType.AMBULANCE, 2000f, 2280f, 1.57f, color = Color(0xFFF8FAFC)),
        VehicleEntity(7, VehicleType.SEDAN, 640f, 1060f, 1.57f, color = Color(0xFF94A3B8), isOccupiedByTraffic = true),
        VehicleEntity(8, VehicleType.MUSCLE, 1920f, 420f, 0f, color = Color(0xFFEA580C), isOccupiedByTraffic = true),
        VehicleEntity(9, VehicleType.SEDAN, 2560f, 1700f, -1.57f, color = Color(0xFF3B82F6), isOccupiedByTraffic = true),
        VehicleEntity(10, VehicleType.SUPERCAR, 1280f, 1700f, 0f, color = Color(0xFF22C55E), isOccupiedByTraffic = true),
        VehicleEntity(11, VehicleType.SEDAN, 1920f, 2980f, 3.14f, color = Color(0xFFE2E8F0), isOccupiedByTraffic = true),
        VehicleEntity(12, VehicleType.SPORTS_BIKE, 640f, 2100f, -1.57f, color = Color(0xFFEC4899), isOccupiedByTraffic = true)
    )

    fun initialNpcs(): List<NpcEntity> = listOf(
        NpcEntity(1, NpcRole.CIVILIAN, 560f, 1100f, 0.4f, 60f, 60f, Color(0xFFE2E8F0)),
        NpcEntity(2, NpcRole.CIVILIAN, 580f, 1650f, -1.1f, 60f, 60f, Color(0xFFFDE047)),
        NpcEntity(3, NpcRole.CIVILIAN, 1360f, 1620f, 2.1f, 60f, 60f, Color(0xFF93C5FD)),
        NpcEntity(4, NpcRole.CIVILIAN, 1860f, 1140f, 0f, 60f, 60f, Color(0xFFFCA5A5)),
        NpcEntity(5, NpcRole.GANGSTER, 1360f, 2410f, 1.2f, 90f, 90f, Color(0xFFA855F7)),
        NpcEntity(6, NpcRole.GANGSTER, 1840f, 2420f, -0.5f, 90f, 90f, Color(0xFFA855F7)),
        NpcEntity(7, NpcRole.BEAT_COP, 1990f, 1640f, 1.57f, 110f, 110f, Color(0xFF1D4ED8)),
        NpcEntity(8, NpcRole.CIVILIAN, 720f, 490f, 0.8f, 60f, 60f, Color(0xFFCBD5E1)),
        NpcEntity(9, NpcRole.CIVILIAN, 2500f, 1120f, 3.0f, 60f, 60f, Color(0xFFFDBA74)),
        NpcEntity(10, NpcRole.CIVILIAN, 1210f, 2890f, -1.5f, 60f, 60f, Color(0xFF86EFAC))
    )
}
