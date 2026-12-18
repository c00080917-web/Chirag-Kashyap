package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.data.HeistLog
import com.example.game.CloudUiState
import com.example.game.GameOutcome
import com.example.game.MissionCatalog
import com.example.game.MissionDefinition
import com.example.game.ProtagonistId
import com.example.game.ShopType
import com.example.game.VehicleColorOption
import com.example.game.WeaponType
import com.example.game.WorldData
import com.example.game.WorldRenderSnapshot
import com.example.ui.theme.ArmorBlue
import com.example.ui.theme.CashGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SantosBorder
import com.example.ui.theme.SantosHudPanel
import com.example.ui.theme.SantosSurface
import com.example.ui.theme.SantosSurfaceElevated
import com.example.ui.theme.SantosVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WantedBlue
import com.example.ui.theme.WantedRed

@Composable
fun CharacterSwitchOverlay(
    current: ProtagonistId,
    onSelect: (ProtagonistId) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070A0F))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SantosSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(2.dp, SantosBorder, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PROTAGONIST WHEEL", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_overlay), tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                ProtagonistId.entries.forEach { hero ->
                    val isSelected = hero == current
                    Surface(
                        color = if (isSelected) hero.accentColor.copy(alpha = 0.16f) else SantosSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .border(2.dp, if (isSelected) hero.accentColor else SantosBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                onSelect(hero)
                                onDismiss()
                            }
                            .testTag("select_hero_${hero.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(hero.displayName.uppercase(), style = MaterialTheme.typography.titleLarge, color = hero.accentColor)
                                    Text(hero.roleTitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Text(
                                    text = if (isSelected) "ACTIVE" else "SWITCH",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) CashGreen else TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Special: ${hero.abilityName} — ${hero.abilityDesc}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MiniStat("DRIVE", hero.drivingStat, hero.accentColor, Modifier.weight(1f))
                                MiniStat("SHOOT", hero.shootingStat, hero.accentColor, Modifier.weight(1f))
                                MiniStat("STAMINA", hero.staminaStat, hero.accentColor, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        LinearProgressIndicator(
            progress = { value },
            color = color,
            trackColor = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun WeaponWheelOverlay(
    snapshot: WorldRenderSnapshot,
    onSelectWeapon: (WeaponType) -> Unit,
    onBuyOrRefill: (WeaponType) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070A0F))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SantosSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(2.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("WEAPON WHEEL", style = MaterialTheme.typography.headlineMedium, color = GoldAccent)
                        Text("Cash: $${snapshot.cash}", style = MaterialTheme.typography.labelLarge, color = CashGreen)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_overlay), tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                WeaponType.entries.forEach { weapon ->
                    val unlocked = snapshot.unlockedWeapons.contains(weapon)
                    val equipped = snapshot.equippedWeapon == weapon
                    val ammo = snapshot.ammoByWeapon[weapon] ?: 0
                    Surface(
                        color = if (equipped) GoldAccent.copy(alpha = 0.16f) else SantosSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.5.dp, if (equipped) GoldAccent else SantosBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = unlocked) {
                                onSelectWeapon(weapon)
                                onDismiss()
                            }
                            .testTag("weapon_slot_${weapon.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(weapon.displayName, style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
                                Text(
                                    text = if (weapon == WeaponType.FISTS) "Melee • Unlimited" else "DMG ${weapon.damage} • Ammo: $ammo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (unlocked) {
                                if (weapon != WeaponType.FISTS) {
                                    OutlinedButton(onClick = { onBuyOrRefill(weapon) }) {
                                        Text("+AMMO $350", style = MaterialTheme.typography.labelSmall, color = CashGreen)
                                    }
                                } else if (equipped) {
                                    Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                                }
                            } else {
                                Button(
                                    onClick = { onBuyOrRefill(weapon) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CashGreen, contentColor = SantosVoid)
                                ) {
                                    Text("BUY $${weapon.price}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PauseMapAndCareerModal(
    snapshot: WorldRenderSnapshot,
    heistLogsState: CloudUiState<List<HeistLog>>,
    settings: GameSettings,
    onSetWaypoint: (Float?, Float?) -> Unit,
    onStartMission: (MissionDefinition) -> Unit,
    onDeleteHeistLog: (String) -> Unit,
    onToggleSound: () -> Unit,
    onToggleAutoAim: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SantosVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SantosSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("LOS SANTOS GPS & CAREER", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Tap map to set GPS waypoint or launch a Story Heist", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_map_button")) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_overlay), tint = TextPrimary)
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SantosSurface,
                contentColor = CashGreen
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("CITY MAP") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("MISSIONS") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("CAREER LOG") })
            }

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, SantosBorder, RoundedCornerShape(16.dp))
                        ) {
                            FullCityMapCanvas(
                                snapshot = snapshot,
                                onTapWorld = { wx, wy -> onSetWaypoint(wx, wy) }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "District: ${snapshot.currentDistrict}",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldAccent
                            )
                            OutlinedButton(onClick = { onSetWaypoint(null, null) }) {
                                Text("Clear GPS", color = TextPrimary)
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(MissionCatalog.all) { mission ->
                            val isCompleted = snapshot.completedMissions.contains(mission.id)
                            Surface(
                                color = SantosSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, mission.blipColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(mission.blipColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(mission.codeLetter, style = MaterialTheme.typography.titleLarge, color = SantosVoid)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(mission.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            if (isCompleted) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = CashGreen, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(mission.briefing, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        Text("Payout: $${mission.payout}", style = MaterialTheme.typography.labelLarge, color = CashGreen)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            onStartMission(mission)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = SantosVoid),
                                        modifier = Modifier.testTag("launch_${mission.id}")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Start Mission", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                color = SantosSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("CAREER STATS & SETTINGS", style = MaterialTheme.typography.titleLarge, color = CashGreen)
                                    Text("Eliminations: ${snapshot.totalEliminations} • Busts: ${snapshot.totalArrests} • Max Stars: ${snapshot.highestWantedLevel}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Synthesized Sound FX", color = TextPrimary)
                                        Switch(checked = settings.soundEnabled, onCheckedChange = { onToggleSound() })
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Combat Auto-Aim", color = TextPrimary)
                                        Switch(checked = settings.autoAimEnabled, onCheckedChange = { onToggleAutoAim() })
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = WantedRed)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.sign_out), color = WantedRed)
                                    }
                                }
                            }
                        }

                        item {
                            Text("CLOUD HEIST HISTORY", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        }

                        when (heistLogsState) {
                            CloudUiState.Loading -> item {
                                CircularProgressIndicator(color = CashGreen, modifier = Modifier.padding(16.dp))
                            }
                            is CloudUiState.Error -> item {
                                Text(heistLogsState.message, color = WantedRed)
                            }
                            is CloudUiState.Success -> {
                                if (heistLogsState.data.isEmpty()) {
                                    item {
                                        Text("Complete any story heist to record it to your cloud career log!", color = TextSecondary)
                                    }
                                } else {
                                    items(heistLogsState.data, key = { it.id }) { log ->
                                        Surface(
                                            color = SantosSurfaceElevated,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(log.missionTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                    Text("${log.characterId} • ${log.rating} • +$${log.payout}", style = MaterialTheme.typography.labelSmall, color = CashGreen)
                                                }
                                                IconButton(onClick = { onDeleteHeistLog(log.id) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Heist Log", tint = TextSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullCityMapCanvas(
    snapshot: WorldRenderSnapshot,
    onTapWorld: (Float, Float) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val wx = (offset.x / size.width) * WorldData.WORLD_SIZE
                    val wy = (offset.y / size.height) * WorldData.WORLD_SIZE
                    onTapWorld(wx, wy)
                }
            }
    ) {
        val sx = size.width / WorldData.WORLD_SIZE
        val sy = size.height / WorldData.WORLD_SIZE

        for (d in WorldData.districts) {
            drawRect(
                color = d.groundColor,
                topLeft = Offset(d.rect.left * sx, d.rect.top * sy),
                size = Size(d.rect.width * sx, d.rect.height * sy)
            )
        }
        drawRect(
            color = Color(0xFF0E4B73),
            topLeft = Offset.Zero,
            size = Size(WorldData.OCEAN_WIDTH * sx, size.height)
        )
        for (ry in WorldData.horizontalRoads) {
            drawLine(Color(0xFF475569), Offset(WorldData.BEACH_END_X * sx, ry * sy), Offset(size.width, ry * sy), strokeWidth = 5f)
        }
        for (rx in WorldData.verticalRoads) {
            drawLine(Color(0xFF475569), Offset(rx * sx, 0f), Offset(rx * sx, size.height), strokeWidth = 5f)
        }
        for (b in WorldData.buildings) {
            drawRect(
                color = b.roofColor,
                topLeft = Offset(b.rect.left * sx, b.rect.top * sy),
                size = Size(b.rect.width * sx, b.rect.height * sy)
            )
        }
        for (m in MissionCatalog.all) {
            drawCircle(m.blipColor, radius = 8.dp.toPx(), center = Offset(m.startX * sx, m.startY * sy))
        }
        if (snapshot.waypointX != null && snapshot.waypointY != null) {
            drawCircle(Color(0xFFA855F7), radius = 10.dp.toPx(), center = Offset(snapshot.waypointX * sx, snapshot.waypointY * sy))
        }
        // Player dot
        drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(snapshot.playerX * sx, snapshot.playerY * sy))
        drawCircle(snapshot.activeCharacter.accentColor, radius = 4.dp.toPx(), center = Offset(snapshot.playerX * sx, snapshot.playerY * sy))
    }
}

@Composable
fun PhoneOverlay(
    snapshot: WorldRenderSnapshot,
    onCallMechanic: () -> Unit,
    onBribeCops: () -> Unit,
    onOpenShop: (ShopType) -> Unit,
    onActivateCheat: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            color = SantosSurface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .width(300.dp)
                .border(3.dp, SantosBorder, RoundedCornerShape(28.dp))
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("iFRUIT • LOS SANTOS", style = MaterialTheme.typography.titleLarge, color = CashGreen)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_overlay), tint = TextSecondary)
                    }
                }

                PhoneActionRow(Icons.Filled.DirectionsCar, "Mechanic: Deliver Banshee ($500)", CashGreen) {
                    onCallMechanic()
                    onDismiss()
                }
                PhoneActionRow(Icons.Filled.LocalPolice, "Lester: Clear Wanted Level ($2,000)", WantedBlue) {
                    onBribeCops()
                    onDismiss()
                }
                PhoneActionRow(Icons.Filled.GpsFixed, "Ammu-Nation Express", WantedRed) {
                    onDismiss()
                    onOpenShop(ShopType.AMMU_NATION)
                }
                PhoneActionRow(Icons.Filled.Build, "LS Customs Mobile Respray", ArmorBlue) {
                    onDismiss()
                    onOpenShop(ShopType.LS_CUSTOMS)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("SANDBOX CHEATS", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onActivateCheat("TANK"); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("TANK", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(onClick = { onActivateCheat("WEAPONS"); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("GUNS", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onActivateCheat("MAX_STATS"); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("MAX HP", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(onClick = { onActivateCheat("SKY_CASH"); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("+$25K", style = MaterialTheme.typography.labelSmall, color = CashGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        color = SantosSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

@Composable
fun ShopOverlay(
    shopType: ShopType,
    snapshot: WorldRenderSnapshot,
    onBuyWeaponOrAmmo: (WeaponType) -> Unit,
    onBuyArmorHealth: () -> Unit,
    onResprayCar: (VehicleColorOption) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070A0F))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SantosSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .border(2.dp, if (shopType == ShopType.AMMU_NATION) WantedRed else ArmorBlue, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(
                            text = if (shopType == ShopType.AMMU_NATION) "AMMU-NATION" else "LS CUSTOMS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (shopType == ShopType.AMMU_NATION) WantedRed else ArmorBlue
                        )
                        Text("Cash: $${snapshot.cash}", style = MaterialTheme.typography.labelLarge, color = CashGreen)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_overlay), tint = TextSecondary)
                    }
                }

                if (shopType == ShopType.AMMU_NATION) {
                    Surface(
                        color = SantosSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onBuyArmorHealth)
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ArmorBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Full Health & Heavy Armor", color = TextPrimary)
                            }
                            Text("$500", style = MaterialTheme.typography.labelLarge, color = CashGreen)
                        }
                    }

                    WeaponType.entries.filter { it != WeaponType.FISTS && it != WeaponType.PISTOL }.forEach { w ->
                        val owned = snapshot.unlockedWeapons.contains(w)
                        Surface(
                            color = SantosSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onBuyWeaponOrAmmo(w) }
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(w.displayName, color = TextPrimary)
                                Text(
                                    text = if (owned) "+Ammo ($350)" else "Unlock ($${w.price})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CashGreen
                                )
                            }
                        }
                    }
                } else {
                    Text("Respray Paint & Clear Wanted Level ($600)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    VehicleColorOption.entries.forEach { opt ->
                        Surface(
                            color = SantosSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onResprayCar(opt)
                                    onDismiss()
                                }
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(22.dp).clip(CircleShape).background(opt.color))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(opt.label, color = TextPrimary)
                                }
                                Text("$600", style = MaterialTheme.typography.labelLarge, color = CashGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OutcomeOverlay(
    outcome: GameOutcome,
    onRespawn: () -> Unit
) {
    val isWasted = outcome == GameOutcome.WASTED
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB05070A)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = if (isWasted) stringResource(R.string.wasted_banner) else stringResource(R.string.busted_banner),
                style = MaterialTheme.typography.displayLarge,
                color = if (isWasted) WantedRed else WantedBlue,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isWasted) "Medical bill: $500 • Weapons & Career Saved" else "Bail fee: $500 • Released at Mission Row PD",
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRespawn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isWasted) WantedRed else WantedBlue,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp).testTag("respawn_button")
            ) {
                Text(
                    text = if (isWasted) stringResource(R.string.respawn_action) else stringResource(R.string.bail_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
