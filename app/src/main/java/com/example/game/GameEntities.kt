package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FranklinGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MichaelBlue
import com.example.ui.theme.TrevorOrange
import com.example.ui.theme.WantedRed

enum class ProtagonistId(
    val displayName: String,
    val roleTitle: String,
    val abilityName: String,
    val abilityDesc: String,
    val accentColor: Color,
    val shirtColor: Color,
    val defaultSpawnX: Float,
    val defaultSpawnY: Float,
    val drivingStat: Float,
    val shootingStat: Float,
    val staminaStat: Float
) {
    MARCUS(
        displayName = "Marcus",
        roleTitle = "Ex-Heist Mastermind",
        abilityName = "Bullet Time",
        abilityDesc = "Slows time for surgical firearm accuracy",
        accentColor = MichaelBlue,
        shirtColor = Color(0xFF1E3A5F),
        defaultSpawnX = 1140f,
        defaultSpawnY = 540f,
        drivingStat = 0.78f,
        shootingStat = 0.96f,
        staminaStat = 0.72f
    ),
    DARIUS(
        displayName = "Darius",
        roleTitle = "Street Driver & Repo",
        abilityName = "Nitro Focus",
        abilityDesc = "Boosts top speed, drift grip & slow-mo steering",
        accentColor = FranklinGreen,
        shirtColor = Color(0xFF15803D),
        defaultSpawnX = 1280f,
        defaultSpawnY = 2340f,
        drivingStat = 0.98f,
        shootingStat = 0.76f,
        staminaStat = 0.88f
    ),
    CRAZ(
        displayName = "Craz",
        roleTitle = "Sandy Outlaw",
        abilityName = "Rampage Fury",
        abilityDesc = "2.5x damage & 75% incoming damage resistance",
        accentColor = TrevorOrange,
        shirtColor = Color(0xFF9A3412),
        defaultSpawnX = 2560f,
        defaultSpawnY = 1700f,
        drivingStat = 0.82f,
        shootingStat = 0.88f,
        staminaStat = 0.95f
    );

    companion object {
        fun safeFromString(raw: String): ProtagonistId =
            entries.firstOrNull { it.name == raw } ?: DARIUS
    }
}

enum class WeaponType(
    val displayName: String,
    val damage: Int,
    val fireCooldownMs: Long,
    val range: Float,
    val bulletSpeed: Float,
    val pellets: Int,
    val spreadRad: Float,
    val price: Long,
    val clipAmmo: Int,
    val isExplosive: Boolean = false
) {
    FISTS("Knuckles", 24, 340L, 54f, 0f, 0, 0f, 0L, 999),
    PISTOL("9mm Pistol", 34, 290L, 480f, 1100f, 1, 0.04f, 0L, 48),
    SMG("Micro SMG", 20, 95L, 430f, 1150f, 1, 0.14f, 1800L, 120),
    SHOTGUN("Pump Shotgun", 22, 650L, 330f, 980f, 5, 0.28f, 3200L, 24),
    ASSAULT_RIFLE("Carbine Rifle", 30, 115L, 580f, 1320f, 1, 0.07f, 6500L, 150),
    RPG("RPG Launcher", 180, 1150L, 680f, 760f, 1, 0.02f, 14000L, 8, isExplosive = true)
}

enum class VehicleColorOption(val label: String, val color: Color) {
    SUNSET_RED("Sunset Red", Color(0xFFDC2626)),
    MIDNIGHT_BLUE("Midnight Blue", Color(0xFF1D4ED8)),
    LIME_ACID("Acid Lime", Color(0xFF65A30D)),
    MATTE_BLACK("Stealth Black", Color(0xFF1E293B)),
    GOLD_CHROME("Gold Chrome", Color(0xFFEAB308)),
    HOT_PINK("Vice Neon", Color(0xFFDB2777));

    companion object {
        fun safeFromString(raw: String): VehicleColorOption =
            entries.firstOrNull { it.name == raw } ?: SUNSET_RED
    }
}

enum class VehicleType(
    val displayName: String,
    val width: Float,
    val height: Float,
    val maxSpeed: Float,
    val accel: Float,
    val turnRate: Float,
    val maxHealth: Float,
    val isEmergency: Boolean = false,
    val isArmored: Boolean = false
) {
    SEDAN("Tailgater Sedan", 36f, 66f, 430f, 340f, 2.8f, 140f),
    MUSCLE("Dominator GT", 38f, 70f, 520f, 420f, 2.6f, 170f),
    SUPERCAR("Banshee 900R", 38f, 72f, 670f, 540f, 3.1f, 150f),
    SPORTS_BIKE("Bati 801 Bike", 20f, 46f, 640f, 560f, 3.8f, 95f),
    POLICE_CRUISER("LSPD Cruiser", 38f, 70f, 550f, 440f, 3.0f, 180f, isEmergency = true),
    SWAT_TRUCK("NOOSE Enforcer", 46f, 84f, 450f, 320f, 2.1f, 340f, isEmergency = true, isArmored = true),
    AMBULANCE("Pillbox EMS", 44f, 80f, 430f, 310f, 2.2f, 220f, isEmergency = true),
    MILITARY_TANK("Rhino Tank", 56f, 90f, 330f, 240f, 1.7f, 900f, isEmergency = true, isArmored = true)
}

enum class NpcRole {
    CIVILIAN,
    GANGSTER,
    BEAT_COP,
    SWAT_AGENT,
    ARMY_SOLDIER,
    SECURITY_GUARD
}

data class VehicleEntity(
    val id: Int,
    val type: VehicleType,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val speed: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val color: Color,
    val health: Float = type.maxHealth,
    val isPlayerOwned: Boolean = false,
    val isOccupiedByTraffic: Boolean = false,
    val isSirenActive: Boolean = false,
    val targetAngle: Float = angleRad,
    val airborneTimer: Float = 0f,
    val isMissionTarget: Boolean = false,
    val isWrecked: Boolean = false
) {
    val isEmergency: Boolean get() = type.isEmergency
}

data class NpcEntity(
    val id: Int,
    val role: NpcRole,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val health: Float,
    val maxHealth: Float,
    val color: Color,
    val walkPhase: Float = 0f,
    val shootCooldownMs: Long = 0L,
    val panicTimer: Float = 0f,
    val isMissionTarget: Boolean = false
)

data class ProjectileEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val prevX: Float,
    val prevY: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val fromPlayer: Boolean,
    val lifeSec: Float,
    val isExplosive: Boolean = false
)

data class ParticleEntity(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class SkidMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val alpha: Float
)

data class FloatingPopup(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val life: Float
)

enum class PickupKind { HEALTH, ARMOR, CASH, AMMO }

data class WorldPickup(
    val id: Int,
    val kind: PickupKind,
    val x: Float,
    val y: Float,
    val amount: Int,
    val respawnTimer: Float = 0f
)

enum class RadioStation(val stationName: String, val genre: String) {
    RADIO_LOS_SANTOS("RADIO LOS SANTOS", "West Coast Hip-Hop"),
    WEST_COAST_CLASSICS("WEST COAST CLASSICS", "Golden Era Funk"),
    NON_STOP_POP("NON-STOP-POP FM", "Synth & Street Pop"),
    LOS_SANTOS_ROCK("LOS SANTOS ROCK", "Classic Highway Rock"),
    RADIO_OFF("RADIO OFF", "Engine & Street Audio")
}

data class MissionDefinition(
    val id: String,
    val codeLetter: String,
    val title: String,
    val characterFocus: ProtagonistId,
    val briefing: String,
    val payout: Long,
    val startX: Float,
    val startY: Float,
    val objectiveX: Float,
    val objectiveY: Float,
    val dropoffX: Float,
    val dropoffY: Float,
    val blipColor: Color
)

object MissionCatalog {
    val all: List<MissionDefinition> = listOf(
        MissionDefinition(
            id = "mission_repo",
            codeLetter = "F",
            title = "Simeon's Repo Job",
            characterFocus = ProtagonistId.DARIUS,
            briefing = "Boost the red Banshee 900R from Vinewood Mansion and deliver it to LS Customs.",
            payout = 15_000L,
            startX = 1280f,
            startY = 2340f,
            objectiveX = 960f,
            objectiveY = 420f,
            dropoffX = 1920f,
            dropoffY = 2340f,
            blipColor = FranklinGreen
        ),
        MissionDefinition(
            id = "mission_vangelico",
            codeLetter = "M",
            title = "Vangelico Jewel Heist",
            characterFocus = ProtagonistId.MARCUS,
            briefing = "Hit Vangelico Jewelry Downtown, grab the diamonds, and evade the 3-star LSPD pursuit.",
            payout = 50_000L,
            startX = 1280f,
            startY = 1060f,
            objectiveX = 1590f,
            objectiveY = 1380f,
            dropoffX = 960f,
            dropoffY = 740f,
            blipColor = MichaelBlue
        ),
        MissionDefinition(
            id = "mission_convoy",
            codeLetter = "T",
            title = "Grove Cartel Ambush",
            characterFocus = ProtagonistId.CRAZ,
            briefing = "Take out the rival cartel guards in Grove District and haul their armored cash drop.",
            payout = 75_000L,
            startX = 2560f,
            startY = 1700f,
            objectiveX = 1600f,
            objectiveY = 2640f,
            dropoffX = 2560f,
            dropoffY = 1700f,
            blipColor = TrevorOrange
        ),
        MissionDefinition(
            id = "mission_pacific",
            codeLetter = "$",
            title = "Pacific Standard Finale",
            characterFocus = ProtagonistId.MARCUS,
            briefing = "Breach Maze Bank Vault in Downtown LS, survive SWAT lockdown, and escape to LSIA Runway!",
            payout = 250_000L,
            startX = 1920f,
            startY = 1700f,
            objectiveX = 1600f,
            objectiveY = 1700f,
            dropoffX = 950f,
            dropoffY = 3240f,
            blipColor = GoldAccent
        )
    )
}

enum class ActiveMissionStage {
    NONE,
    GO_TO_OBJECTIVE,
    ELIMINATE_TARGETS,
    DELIVER_OR_ESCAPE
}

data class ActiveMissionState(
    val mission: MissionDefinition? = null,
    val stage: ActiveMissionStage = ActiveMissionStage.NONE,
    val stageLabel: String = "",
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val remainingTargets: Int = 0
)

enum class GameOutcome { NONE, WASTED, BUSTED }

data class WorldRenderSnapshot(
    val frameTick: Long = 0L,
    val worldTimeSec: Float = 0f,
    val activeCharacter: ProtagonistId = ProtagonistId.DARIUS,
    val playerX: Float = 1280f,
    val playerY: Float = 2340f,
    val playerAngle: Float = -1.57f,
    val playerWalkPhase: Float = 0f,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val armor: Float = 50f,
    val maxArmor: Float = 100f,
    val specialEnergy: Float = 100f,
    val specialActive: Boolean = false,
    val cash: Long = 5000L,
    val wantedLevel: Int = 0,
    val wantedEvading: Boolean = false,
    val evadeProgress: Float = 0f,
    val bustProgress: Float = 0f,
    val currentDistrict: String = "Grove District",
    val equippedWeapon: WeaponType = WeaponType.PISTOL,
    val ammoByWeapon: Map<WeaponType, Int> = mapOf(
        WeaponType.FISTS to 999,
        WeaponType.PISTOL to 48
    ),
    val unlockedWeapons: Set<WeaponType> = setOf(WeaponType.FISTS, WeaponType.PISTOL),
    val completedMissions: Set<String> = emptySet(),
    val ownedVehicleColor: VehicleColorOption = VehicleColorOption.SUNSET_RED,
    val drivingVehicleId: Int? = null,
    val nearestEnterableVehicleId: Int? = null,
    val nearbyShopType: ShopType? = null,
    val radioStation: RadioStation = RadioStation.RADIO_LOS_SANTOS,
    val waypointX: Float? = null,
    val waypointY: Float? = null,
    val activeMission: ActiveMissionState = ActiveMissionState(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val npcs: List<NpcEntity> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val particles: List<ParticleEntity> = emptyList(),
    val skidMarks: List<SkidMark> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val pickups: List<WorldPickup> = emptyList(),
    val chopperX: Float = -500f,
    val chopperY: Float = -500f,
    val chopperActive: Boolean = false,
    val outcome: GameOutcome = GameOutcome.NONE,
    val statusBanner: String? = null,
    val totalEliminations: Long = 0L,
    val totalArrests: Long = 0L,
    val highestWantedLevel: Int = 0
)

enum class ShopType { AMMU_NATION, LS_CUSTOMS }
