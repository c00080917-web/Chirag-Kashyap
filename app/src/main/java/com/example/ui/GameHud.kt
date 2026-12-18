package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ActiveMissionStage
import com.example.game.MissionCatalog
import com.example.game.ShopType
import com.example.game.WorldData
import com.example.game.WorldRenderSnapshot
import com.example.ui.theme.ArmorBlue
import com.example.ui.theme.CashGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.SantosBorder
import com.example.ui.theme.SantosHudPanel
import com.example.ui.theme.SantosVoid
import com.example.ui.theme.SpecialYellow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WantedBlue
import com.example.ui.theme.WantedRed
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameHud(
    snapshot: WorldRenderSnapshot,
    soundEnabled: Boolean,
    onMoveVector: (Float, Float) -> Unit,
    onSprintChanged: (Boolean) -> Unit,
    onFireChanged: (Boolean) -> Unit,
    onGasChanged: (Boolean) -> Unit,
    onBrakeChanged: (Boolean) -> Unit,
    onHandbrakeChanged: (Boolean) -> Unit,
    onEnterExitVehicle: () -> Unit,
    onSpecialAbility: () -> Unit,
    onHornSiren: () -> Unit,
    onCycleRadio: () -> Unit,
    onOpenWeaponWheel: () -> Unit,
    onOpenCharacterWheel: () -> Unit,
    onOpenMapModal: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenShop: (ShopType) -> Unit,
    onToggleSound: () -> Unit
) {
    val isDriving = snapshot.drivingVehicleId != null
    val cashText = remember(snapshot.cash) {
        "$" + NumberFormat.getNumberInstance(Locale.US).format(snapshot.cash)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        // TOP LEFT: Quick Action Bar (Map, Phone, Radio, Sound) + District Tag
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SantosHudPanel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, SantosBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenMapModal,
                            modifier = Modifier.testTag("open_map_button")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = stringResource(R.string.open_map), tint = TextPrimary)
                        }
                        IconButton(
                            onClick = onOpenPhone,
                            modifier = Modifier.testTag("open_phone_button")
                        ) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = stringResource(R.string.open_phone), tint = CashGreen)
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Toggle Game Sound",
                                tint = if (soundEnabled) TextPrimary else TextSecondary
                            )
                        }
                    }
                }

                if (isDriving) {
                    Surface(
                        color = SantosHudPanel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.dp, SantosBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onCycleRadio)
                            .testTag("radio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Radio, contentDescription = stringResource(R.string.radio_toggle), tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = snapshot.radioStation.stationName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Surface(
                color = SantosHudPanel,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(1.dp, SantosBorder, RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "${snapshot.activeCharacter.displayName.uppercase()} • ${snapshot.currentDistrict.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = snapshot.activeCharacter.accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // TOP RIGHT: GTA V Wanted Stars + Cash + Equipped Weapon
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 5 Wanted Stars
            if (snapshot.wantedLevel > 0) {
                val blink = !snapshot.wantedEvading || ((snapshot.worldTimeSec * 4f).toInt() % 2 == 0)
                val sirenTint = if ((snapshot.worldTimeSec * 6f).toInt() % 2 == 0) WantedRed else WantedBlue
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .background(SantosHudPanel, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    repeat(5) { idx ->
                        val active = idx < snapshot.wantedLevel
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = when {
                                active && blink -> Color.White
                                active -> sirenTint.copy(alpha = 0.45f)
                                else -> Color(0xFF334155)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Cash Readout
            Surface(
                color = SantosHudPanel,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, CashGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = cashText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CashGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }

            // Weapon & Ammo Pill (Tap opens Weapon Wheel)
            Surface(
                color = SantosHudPanel,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, SantosBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenWeaponWheel)
                    .testTag("weapon_pill_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.GpsFixed, contentDescription = stringResource(R.string.weapon_wheel), tint = GoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val ammo = snapshot.ammoByWeapon[snapshot.equippedWeapon] ?: 0
                    val ammoStr = if (snapshot.equippedWeapon == com.example.game.WeaponType.FISTS) "MELEE" else "$ammo"
                    Text(
                        text = "${snapshot.equippedWeapon.displayName} • $ammoStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        // TOP CENTER: Mission Objective / Status Banner / Evade or Bust Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (snapshot.activeMission.stage != ActiveMissionStage.NONE && snapshot.activeMission.mission != null) {
                Surface(
                    color = SantosHudPanel,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = snapshot.activeMission.stageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            if (snapshot.statusBanner != null) {
                Surface(
                    color = Color(0xE60F172A),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, CashGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = snapshot.statusBanner,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (snapshot.bustProgress > 0.05f) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .background(SantosHudPanel, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("GETTING BUSTED!", style = MaterialTheme.typography.labelSmall, color = WantedRed)
                    LinearProgressIndicator(
                        progress = { snapshot.bustProgress.coerceIn(0f, 1f) },
                        color = WantedRed,
                        trackColor = Color(0xFF1E293B),
                        modifier = Modifier.width(140.dp).height(6.dp)
                    )
                }
            } else if (snapshot.wantedEvading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .background(SantosHudPanel, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("EVADING LSPD", style = MaterialTheme.typography.labelSmall, color = WantedBlue)
                    LinearProgressIndicator(
                        progress = { snapshot.evadeProgress.coerceIn(0f, 1f) },
                        color = WantedBlue,
                        trackColor = Color(0xFF1E293B),
                        modifier = Modifier.width(140.dp).height(6.dp)
                    )
                }
            }

            // Nearby Shop Trigger Button
            val shop = snapshot.nearbyShopType
            if (shop != null) {
                Surface(
                    color = if (shop == ShopType.AMMU_NATION) WantedRed else ArmorBlue,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onOpenShop(shop) }
                        .testTag("enter_shop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Store, contentDescription = null, tint = SantosVoid, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (shop == ShopType.AMMU_NATION) "OPEN AMMU-NATION" else "OPEN LS CUSTOMS",
                            style = MaterialTheme.typography.labelLarge,
                            color = SantosVoid
                        )
                    }
                }
            }
        }

        // BOTTOM LEFT: Analog Joystick + GTA V GPS Minimap + Health/Armor/Special Bars
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VirtualJoystick(
                accentColor = snapshot.activeCharacter.accentColor,
                onMoveVector = onMoveVector,
                modifier = Modifier.testTag("movement_joystick")
            )

            // Rectangular GTA V Minimap + Vital Bars
            Column(
                modifier = Modifier
                    .width(156.dp)
                    .background(SantosHudPanel, RoundedCornerShape(10.dp))
                    .border(2.dp, SantosBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenMapModal)
                    .padding(4.dp)
                    .testTag("minimap_widget")
            ) {
                MiniMapCanvas(
                    snapshot = snapshot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    VitalBar(
                        fraction = snapshot.health / snapshot.maxHealth,
                        color = HealthGreen,
                        modifier = Modifier.weight(1f)
                    )
                    VitalBar(
                        fraction = snapshot.armor / snapshot.maxArmor,
                        color = ArmorBlue,
                        modifier = Modifier.weight(0.7f)
                    )
                    VitalBar(
                        fraction = snapshot.specialEnergy / 100f,
                        color = SpecialYellow,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        // BOTTOM RIGHT: Combat / Vehicle Controls + Character Switch Wheel Button
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Special Ability Button
                HoldOrTapActionButton(
                    icon = Icons.Filled.FlashOn,
                    label = "SPEC",
                    tint = if (snapshot.specialActive) SpecialYellow else TextPrimary,
                    bgColor = if (snapshot.specialActive) Color(0xFF422006) else SantosHudPanel,
                    borderColor = if (snapshot.specialEnergy >= 25f) SpecialYellow else SantosBorder,
                    sizeDp = 50,
                    onClick = onSpecialAbility,
                    testTag = "special_ability_button"
                )

                // Character Switch Wheel Button
                HoldOrTapActionButton(
                    icon = Icons.Filled.People,
                    label = snapshot.activeCharacter.displayName.take(3).uppercase(),
                    tint = snapshot.activeCharacter.accentColor,
                    bgColor = SantosHudPanel,
                    borderColor = snapshot.activeCharacter.accentColor,
                    sizeDp = 50,
                    onClick = onOpenCharacterWheel,
                    testTag = "character_switch_button"
                )

                // Enter / Exit Vehicle Button
                val canEnter = isDriving || snapshot.nearestEnterableVehicleId != null
                HoldOrTapActionButton(
                    icon = Icons.Filled.DirectionsCar,
                    label = if (isDriving) "EXIT" else "CAR",
                    tint = if (canEnter) CashGreen else TextSecondary,
                    bgColor = SantosHudPanel,
                    borderColor = if (canEnter) CashGreen else SantosBorder,
                    sizeDp = 54,
                    onClick = onEnterExitVehicle,
                    testTag = "enter_exit_car_button"
                )
            }

            if (isDriving) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    HoldOrTapActionButton(
                        icon = Icons.Filled.NotificationsActive,
                        label = "HORN",
                        tint = GoldAccent,
                        bgColor = SantosHudPanel,
                        borderColor = SantosBorder,
                        sizeDp = 50,
                        onClick = onHornSiren,
                        testTag = "horn_siren_button"
                    )
                    HoldActionPad(
                        label = "DRIFT",
                        bgColor = Color(0xFF1E293B),
                        borderColor = GoldAccent,
                        widthDp = 58,
                        heightDp = 56,
                        onHoldChanged = onHandbrakeChanged,
                        testTag = "handbrake_button"
                    )
                    HoldActionPad(
                        label = "BRAKE",
                        bgColor = Color(0xFF3F1D1D),
                        borderColor = WantedRed,
                        widthDp = 62,
                        heightDp = 64,
                        onHoldChanged = onBrakeChanged,
                        testTag = "brake_button"
                    )
                    HoldActionPad(
                        label = "GAS",
                        bgColor = Color(0xFF143522),
                        borderColor = CashGreen,
                        widthDp = 68,
                        heightDp = 76,
                        onHoldChanged = onGasChanged,
                        testTag = "gas_button"
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    HoldActionPad(
                        label = "SPRINT",
                        bgColor = SantosHudPanel,
                        borderColor = ArmorBlue,
                        widthDp = 62,
                        heightDp = 58,
                        icon = Icons.Filled.DirectionsRun,
                        onHoldChanged = onSprintChanged,
                        testTag = "sprint_button"
                    )
                    HoldActionPad(
                        label = if (snapshot.equippedWeapon == com.example.game.WeaponType.FISTS) "PUNCH" else "FIRE",
                        bgColor = Color(0xFF3B1219),
                        borderColor = WantedRed,
                        widthDp = 76,
                        heightDp = 76,
                        icon = Icons.Filled.Bolt,
                        onHoldChanged = onFireChanged,
                        testTag = "fire_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun VitalBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF1E293B))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .background(color)
        )
    }
}

@Composable
private fun MiniMapCanvas(snapshot: WorldRenderSnapshot, modifier: Modifier = Modifier) {
    val blipPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            textSize = 18f
        }
    }

    Canvas(modifier = modifier) {
        drawRect(Color(0xFF141A23))
        val mapSpan = 1600f
        val scaleX = size.width / mapSpan
        val scaleY = size.height / mapSpan

        fun toMini(wx: Float, wy: Float): Offset {
            return Offset(
                size.width / 2f + (wx - snapshot.playerX) * scaleX,
                size.height / 2f + (wy - snapshot.playerY) * scaleY
            )
        }

        // Ocean strip on minimap
        val oceanRight = toMini(WorldData.OCEAN_WIDTH, 0f).x
        if (oceanRight > 0f) {
            drawRect(Color(0xFF0E4B73), topLeft = Offset.Zero, size = Size(oceanRight.coerceAtMost(size.width), size.height))
        }

        // Roads on minimap
        for (ry in WorldData.horizontalRoads) {
            val sy = toMini(0f, ry).y
            if (sy in -10f..(size.height + 10f)) {
                drawLine(Color(0xFF475569), Offset(0f, sy), Offset(size.width, sy), strokeWidth = 5f)
            }
        }
        for (rx in WorldData.verticalRoads) {
            val sx = toMini(rx, 0f).x
            if (sx in -10f..(size.width + 10f)) {
                drawLine(Color(0xFF475569), Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 5f)
            }
        }

        // GPS Route Line to active target or waypoint
        val targetPt = when {
            snapshot.activeMission.stage != ActiveMissionStage.NONE -> Offset(snapshot.activeMission.targetX, snapshot.activeMission.targetY)
            snapshot.waypointX != null && snapshot.waypointY != null -> Offset(snapshot.waypointX, snapshot.waypointY)
            else -> null
        }
        if (targetPt != null) {
            val dest = toMini(targetPt.x, targetPt.y)
            drawLine(Color(0xFFA855F7), Offset(size.width / 2f, size.height / 2f), dest, strokeWidth = 3f)
            drawCircle(
                Color(0xFFFACC15),
                radius = 5f,
                center = Offset(dest.x.coerceIn(6f, size.width - 6f), dest.y.coerceIn(6f, size.height - 6f))
            )
        }

        // Mission letter blips
        for (m in MissionCatalog.all) {
            val p = toMini(m.startX, m.startY)
            val cx = p.x.coerceIn(10f, size.width - 10f)
            val cy = p.y.coerceIn(10f, size.height - 10f)
            drawCircle(Color.Black, radius = 8f, center = Offset(cx, cy))
            blipPaint.color = m.blipColor.toArgb()
            drawContext.canvas.nativeCanvas.drawText(m.codeLetter, cx, cy + 6f, blipPaint)
        }

        // Police Blips
        val copCol = if ((snapshot.worldTimeSec * 6f).toInt() % 2 == 0) WantedRed else WantedBlue
        for (v in snapshot.vehicles) {
            if (v.isEmergency && v.isOccupiedByTraffic && !v.isWrecked) {
                val p = toMini(v.x, v.y)
                if (p.x in 0f..size.width && p.y in 0f..size.height) {
                    drawCircle(copCol, radius = 4f, center = p)
                }
            }
        }

        // Player directional chevron at center
        val deg = Math.toDegrees(snapshot.playerAngle.toDouble()).toFloat() + 90f
        rotate(degrees = deg, pivot = Offset(size.width / 2f, size.height / 2f)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val arrow = Path().apply {
                moveTo(cx, cy - 8f)
                lineTo(cx + 6f, cy + 6f)
                lineTo(cx, cy + 3f)
                lineTo(cx - 6f, cy + 6f)
                close()
            }
            drawPath(arrow, Color.White)
        }
    }
}

@Composable
private fun VirtualJoystick(
    accentColor: Color,
    onMoveVector: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 86f

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(Color(0x660D1117))
            .border(2.dp, accentColor.copy(alpha = 0.45f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun updateFromPos(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
                        } else delta
                        knobOffset = clamped
                        onMoveVector(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    }
                    updateFromPos(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) break
                        updateFromPos(change.position)
                        change.consume()
                    }
                    knobOffset = Offset.Zero
                    onMoveVector(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.85f))
                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
    }
}

@Composable
private fun HoldOrTapActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    sizeDp: Int,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = bgColor,
        shape = CircleShape,
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(48).dp)
            .border(1.5.dp, borderColor, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}

@Composable
private fun HoldActionPad(
    label: String,
    bgColor: Color,
    borderColor: Color,
    widthDp: Int,
    heightDp: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onHoldChanged: (Boolean) -> Unit,
    testTag: String
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(width = widthDp.coerceAtLeast(48).dp, height = heightDp.coerceAtLeast(48).dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) borderColor.copy(alpha = 0.35f) else bgColor)
            .border(2.dp, borderColor, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    pressed = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChanged(false)
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(22.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}
