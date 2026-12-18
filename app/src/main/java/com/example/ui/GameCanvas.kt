package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.game.ActiveMissionStage
import com.example.game.CityBuilding
import com.example.game.GameOutcome
import com.example.game.NpcEntity
import com.example.game.NpcRole
import com.example.game.PickupKind
import com.example.game.ShopType
import com.example.game.VehicleEntity
import com.example.game.VehicleType
import com.example.game.WorldData
import com.example.game.WorldRenderSnapshot
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameWorldCanvas(
    snapshot: WorldRenderSnapshot,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            textSize = 24f
        }
    }
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            textSize = 28f
        }
    }
    val vinewoodPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            textSize = 42f
            letterSpacing = 0.2f
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val camX = snapshot.playerX
        val camY = snapshot.playerY
        val zoom = if (snapshot.drivingVehicleId != null) 0.90f else 1.08f
        val halfW = size.width / 2f
        val halfH = size.height / 2f

        // Background base
        drawRect(Color(0xFF1A2029))

        translate(left = halfW - camX * zoom, top = halfH - camY * zoom) {
            // World scaling via manual coordinate transform in helper or DrawScope scale
        }

        // Apply world-to-screen transform cleanly
        val viewLeft = camX - halfW / zoom - 250f
        val viewRight = camX + halfW / zoom + 250f
        val viewTop = camY - halfH / zoom - 250f
        val viewBottom = camY + halfH / zoom + 250f

        drawContext.canvas.save()
        drawContext.canvas.translate(halfW, halfH)
        drawContext.canvas.scale(zoom, zoom)
        drawContext.canvas.translate(-camX, -camY)

        // 1. Districts Ground
        for (d in WorldData.districts) {
            if (d.rect.right < viewLeft || d.rect.left > viewRight || d.rect.bottom < viewTop || d.rect.top > viewBottom) continue
            drawRect(
                color = d.groundColor,
                topLeft = Offset(d.rect.left, d.rect.top),
                size = Size(d.rect.width, d.rect.height)
            )
        }

        // 2. Pacific Ocean & Waves (West Coast)
        if (viewLeft < WorldData.OCEAN_WIDTH + 40f) {
            drawRect(
                color = Color(0xFF0E4B73),
                topLeft = Offset(0f, 0f),
                size = Size(WorldData.OCEAN_WIDTH, WorldData.WORLD_SIZE)
            )
            val waveShift = sin(snapshot.worldTimeSec * 2.1f) * 8f
            drawRect(
                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                topLeft = Offset(WorldData.OCEAN_WIDTH - 18f + waveShift, 0f),
                size = Size(18f, WorldData.WORLD_SIZE)
            )
        }

        // 3. Roads & Sidewalks
        drawRoadsAndRunway(viewLeft, viewRight, viewTop, viewBottom)

        // Vinewood Sign in Hills
        if (viewTop < 320f && viewRight > 1200f && viewLeft < 2000f) {
            drawContext.canvas.nativeCanvas.drawText("VINEWOOD", 1600f, 110f, vinewoodPaint)
        }

        // 4. Stunt Ramps
        for (ramp in WorldData.stuntRamps) {
            if (ramp.rect.right < viewLeft || ramp.rect.left > viewRight || ramp.rect.bottom < viewTop || ramp.rect.top > viewBottom) continue
            drawRect(
                color = Color(0xFFEA580C),
                topLeft = Offset(ramp.rect.left, ramp.rect.top),
                size = Size(ramp.rect.width, ramp.rect.height)
            )
            drawRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(ramp.rect.left + 6f, ramp.rect.top + 6f),
                size = Size(ramp.rect.width - 12f, ramp.rect.height - 12f),
                style = Stroke(width = 4f)
            )
        }

        // 5. Tire Skid Marks
        for (skid in snapshot.skidMarks) {
            drawLine(
                color = Color(0xFF0F172A).copy(alpha = skid.alpha),
                start = Offset(skid.x1, skid.y1),
                end = Offset(skid.x2, skid.y2),
                strokeWidth = 6f
            )
        }

        // 6. Shops & Mission Beacons on ground
        for (shop in WorldData.shops) {
            val col = if (shop.type == ShopType.AMMU_NATION) Color(0xFFEF4444) else Color(0xFF38BDF8)
            val pulse = 26f + sin(snapshot.worldTimeSec * 4f) * 4f
            drawCircle(col.copy(alpha = 0.25f), radius = pulse, center = Offset(shop.x, shop.y))
            drawCircle(col, radius = pulse, center = Offset(shop.x, shop.y), style = Stroke(width = 3f))
            labelPaint.color = col.toArgb()
            labelPaint.textSize = 16f
            drawContext.canvas.nativeCanvas.drawText(
                if (shop.type == ShopType.AMMU_NATION) "AMMU-NATION" else "LS CUSTOMS",
                shop.x,
                shop.y - 32f,
                labelPaint
            )
        }

        val activeM = snapshot.activeMission
        if (activeM.stage != ActiveMissionStage.NONE && activeM.mission != null) {
            val pulse = 38f + sin(snapshot.worldTimeSec * 5f) * 7f
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = 0.26f),
                radius = pulse,
                center = Offset(activeM.targetX, activeM.targetY)
            )
            drawCircle(
                color = Color(0xFFFACC15),
                radius = pulse,
                center = Offset(activeM.targetX, activeM.targetY),
                style = Stroke(width = 4f)
            )
        }

        // 7. Pickups
        for (p in snapshot.pickups) {
            if (p.respawnTimer > 0f) continue
            if (p.x < viewLeft || p.x > viewRight || p.y < viewTop || p.y > viewBottom) continue
            val col = when (p.kind) {
                PickupKind.HEALTH -> Color(0xFF22C55E)
                PickupKind.ARMOR -> Color(0xFF38BDF8)
                PickupKind.CASH -> Color(0xFF4ADE80)
                PickupKind.AMMO -> Color(0xFFFACC15)
            }
            val bob = sin(snapshot.worldTimeSec * 4f + p.id) * 3f
            drawCircle(col.copy(alpha = 0.3f), radius = 18f, center = Offset(p.x, p.y + bob))
            drawCircle(col, radius = 10f, center = Offset(p.x, p.y + bob))
        }

        // 8. Vehicles
        for (v in snapshot.vehicles) {
            if (v.x < viewLeft || v.x > viewRight || v.y < viewTop || v.y > viewBottom) continue
            drawVehicle(v, snapshot.worldTimeSec)
        }

        // 9. NPCs
        for (npc in snapshot.npcs) {
            if (npc.x < viewLeft || npc.x > viewRight || npc.y < viewTop || npc.y > viewBottom) continue
            drawCharacter(
                x = npc.x,
                y = npc.y,
                angleRad = npc.angleRad,
                shirtColor = npc.color,
                walkPhase = npc.walkPhase,
                isArmed = npc.role != NpcRole.CIVILIAN,
                isCop = npc.role == NpcRole.BEAT_COP || npc.role == NpcRole.SWAT_AGENT || npc.role == NpcRole.ARMY_SOLDIER,
                isTarget = npc.isMissionTarget
            )
        }

        // 10. Player (when on foot)
        if (snapshot.drivingVehicleId == null) {
            if (snapshot.specialActive) {
                drawCircle(
                    color = snapshot.activeCharacter.accentColor.copy(alpha = 0.32f),
                    radius = 28f,
                    center = Offset(snapshot.playerX, snapshot.playerY)
                )
            }
            drawCharacter(
                x = snapshot.playerX,
                y = snapshot.playerY,
                angleRad = snapshot.playerAngle,
                shirtColor = snapshot.activeCharacter.shirtColor,
                walkPhase = snapshot.playerWalkPhase,
                isArmed = snapshot.equippedWeapon != com.example.game.WeaponType.FISTS,
                isCop = false,
                isTarget = false,
                accentRing = snapshot.activeCharacter.accentColor
            )
        }

        // 11. Projectiles & Tracers
        for (proj in snapshot.projectiles) {
            val col = if (proj.isExplosive) Color(0xFFF97316) else if (proj.fromPlayer) Color(0xFFFDE047) else Color(0xFFEF4444)
            drawLine(
                color = col,
                start = Offset(proj.prevX, proj.prevY),
                end = Offset(proj.x, proj.y),
                strokeWidth = if (proj.isExplosive) 7f else 3.5f
            )
        }

        // 12. 2.5D Perspective Extruded Buildings (drawn AFTER ground/actors for real 3D height feel!)
        for (b in WorldData.buildings) {
            if (b.rect.right < viewLeft || b.rect.left > viewRight || b.rect.bottom < viewTop || b.rect.top > viewBottom) continue
            draw25DBuilding(b, camX, camY, labelPaint)
        }

        // 13. Particles & Explosions
        for (pt in snapshot.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = pt.color.copy(alpha = alpha),
                radius = pt.radius * (1.2f - alpha * 0.4f),
                center = Offset(pt.x, pt.y)
            )
        }

        // 14. Police Chopper Spotlight (3+ stars)
        if (snapshot.chopperActive) {
            drawCircle(
                color = Color(0xFFFEF08A).copy(alpha = 0.16f),
                radius = 125f,
                center = Offset(snapshot.playerX + sin(snapshot.worldTimeSec * 2.4f) * 35f, snapshot.playerY + cos(snapshot.worldTimeSec * 2.4f) * 35f)
            )
            // Helicopter rotor silhouette
            rotate(degrees = snapshot.worldTimeSec * 520f, pivot = Offset(snapshot.chopperX, snapshot.chopperY)) {
                drawLine(Color(0xFF0F172A), Offset(snapshot.chopperX - 42f, snapshot.chopperY), Offset(snapshot.chopperX + 42f, snapshot.chopperY), strokeWidth = 5f)
                drawLine(Color(0xFF0F172A), Offset(snapshot.chopperX, snapshot.chopperY - 42f), Offset(snapshot.chopperX, snapshot.chopperY + 42f), strokeWidth = 5f)
            }
            drawCircle(Color(0xFF1E293B), radius = 14f, center = Offset(snapshot.chopperX, snapshot.chopperY))
        }

        // 15. Floating Popups
        for (pop in snapshot.popups) {
            popupPaint.color = pop.color.copy(alpha = (pop.life / 1.5f).coerceIn(0f, 1f)).toArgb()
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x, pop.y, popupPaint)
        }

        drawContext.canvas.restore()

        // Screen-space vignette for Wasted / Busted or Special Ability
        if (snapshot.specialActive) {
            drawRect(
                color = snapshot.activeCharacter.accentColor.copy(alpha = 0.12f),
                size = size
            )
        }
        if (snapshot.outcome == GameOutcome.WASTED) {
            drawRect(Color(0xAA3B0707), size = size)
        } else if (snapshot.outcome == GameOutcome.BUSTED) {
            drawRect(Color(0xAA0A1B3D), size = size)
        }
    }
}

private fun DrawScope.drawRoadsAndRunway(viewLeft: Float, viewRight: Float, viewTop: Float, viewBottom: Float) {
    val roadColor = Color(0xFF333B48)
    val sidewalkColor = Color(0xFF525B6B)
    val halfRoad = WorldData.ROAD_WIDTH / 2f

    // Horizontal Streets
    for (ry in WorldData.horizontalRoads) {
        if (ry + halfRoad < viewTop || ry - halfRoad > viewBottom) continue
        drawRect(
            color = sidewalkColor,
            topLeft = Offset(WorldData.BEACH_END_X - 20f, ry - halfRoad - 14f),
            size = Size(WorldData.WORLD_SIZE - WorldData.BEACH_END_X, WorldData.ROAD_WIDTH + 28f)
        )
        drawRect(
            color = roadColor,
            topLeft = Offset(WorldData.BEACH_END_X - 20f, ry - halfRoad),
            size = Size(WorldData.WORLD_SIZE - WorldData.BEACH_END_X, WorldData.ROAD_WIDTH)
        )
        var x = WorldData.BEACH_END_X
        while (x < WorldData.WORLD_SIZE - 40f) {
            if (x + 40f > viewLeft && x < viewRight) {
                drawLine(Color(0xFFFACC15), Offset(x, ry), Offset(x + 36f, ry), strokeWidth = 3f)
            }
            x += 74f
        }
    }

    // Vertical Avenues
    for (rx in WorldData.verticalRoads) {
        if (rx + halfRoad < viewLeft || rx - halfRoad > viewRight) continue
        drawRect(
            color = sidewalkColor,
            topLeft = Offset(rx - halfRoad - 14f, 0f),
            size = Size(WorldData.ROAD_WIDTH + 28f, WorldData.WORLD_SIZE)
        )
        drawRect(
            color = roadColor,
            topLeft = Offset(rx - halfRoad, 0f),
            size = Size(WorldData.ROAD_WIDTH, WorldData.WORLD_SIZE)
        )
        var y = 40f
        while (y < WorldData.WORLD_SIZE - 40f) {
            if (y + 40f > viewTop && y < viewBottom) {
                drawLine(Color(0xFFFACC15), Offset(rx, y), Offset(rx, y + 36f), strokeWidth = 3f)
            }
            y += 74f
        }
    }

    // LSIA Airport Runway Strip (South-West)
    if (viewBottom > 3100f && viewLeft < 1900f) {
        drawRect(Color(0xFF1F242D), topLeft = Offset(480f, 3160f), size = Size(1380f, 160f))
        var rx = 520f
        while (rx < 1820f) {
            drawLine(Color.White, Offset(rx, 3240f), Offset(rx + 48f, 3240f), strokeWidth = 5f)
            rx += 92f
        }
    }
}

private fun DrawScope.draw25DBuilding(
    b: CityBuilding,
    camX: Float,
    camY: Float,
    labelPaint: Paint
) {
    val cx = (b.rect.left + b.rect.right) / 2f
    val cy = (b.rect.top + b.rect.bottom) / 2f
    val shiftX = ((cx - camX) * b.heightFactor * 0.22f).coerceIn(-110f, 110f)
    val shiftY = ((cy - camY) * b.heightFactor * 0.22f).coerceIn(-110f, 110f)

    val tl = Offset(b.rect.left, b.rect.top)
    val tr = Offset(b.rect.right, b.rect.top)
    val br = Offset(b.rect.right, b.rect.bottom)
    val bl = Offset(b.rect.left, b.rect.bottom)

    val rtl = Offset(tl.x + shiftX, tl.y + shiftY)
    val rtr = Offset(tr.x + shiftX, tr.y + shiftY)
    val rbr = Offset(br.x + shiftX, br.y + shiftY)
    val rbl = Offset(bl.x + shiftX, bl.y + shiftY)

    // Draw visible side walls
    val sideDark = b.wallColor.copy(alpha = 0.95f)
    val sideMid = Color(
        red = (b.wallColor.red * 1.15f).coerceAtMost(1f),
        green = (b.wallColor.green * 1.15f).coerceAtMost(1f),
        blue = (b.wallColor.blue * 1.15f).coerceAtMost(1f)
    )

    if (shiftY > 0f) {
        drawQuad(tl, tr, rtr, rtl, sideMid)
    } else {
        drawQuad(bl, br, rbr, rbl, sideDark)
    }
    if (shiftX > 0f) {
        drawQuad(tl, bl, rbl, rtl, sideMid)
    } else {
        drawQuad(tr, br, rbr, rtr, sideDark)
    }

    // Roof Face
    drawRect(
        color = b.roofColor,
        topLeft = rtl,
        size = Size(b.rect.width, b.rect.height)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = rtl,
        size = Size(b.rect.width, b.rect.height),
        style = Stroke(width = 3f)
    )

    if (b.hasHelipad) {
        val hCenter = Offset(rtl.x + b.rect.width / 2f, rtl.y + b.rect.height / 2f)
        drawCircle(Color(0xFFFACC15).copy(alpha = 0.7f), radius = 36f, center = hCenter, style = Stroke(width = 4f))
        labelPaint.color = Color(0xFFFACC15).toArgb()
        labelPaint.textSize = 30f
        drawContext.canvas.nativeCanvas.drawText("H", hCenter.x, hCenter.y + 10f, labelPaint)
    }

    if (b.label != null) {
        labelPaint.color = Color.White.copy(alpha = 0.72f).toArgb()
        labelPaint.textSize = 18f
        drawContext.canvas.nativeCanvas.drawText(
            b.label,
            rtl.x + b.rect.width / 2f,
            rtl.y + 28f,
            labelPaint
        )
    }
}

private fun DrawScope.drawQuad(p1: Offset, p2: Offset, p3: Offset, p4: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawVehicle(v: VehicleEntity, worldTimeSec: Float) {
    val scale = 1f + (v.airborneTimer * 0.25f)
    val len = v.type.height * scale
    val wid = v.type.width * scale
    val deg = Math.toDegrees(v.angleRad.toDouble()).toFloat()

    rotate(degrees = deg, pivot = Offset(v.x, v.y)) {
        // Drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f + v.airborneTimer * 0.1f),
            topLeft = Offset(v.x - len / 2f + 4f, v.y - wid / 2f + 6f),
            size = Size(len, wid),
            cornerRadius = CornerRadius(10f, 10f)
        )

        val bodyColor = if (v.isWrecked) Color(0xFF1F2937) else v.color
        // Main chassis (oriented along +X)
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(v.x - len / 2f, v.y - wid / 2f),
            size = Size(len, wid),
            cornerRadius = CornerRadius(9f, 9f)
        )

        // Windshield & Cabin
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(v.x - len * 0.20f, v.y - wid * 0.36f),
            size = Size(len * 0.44f, wid * 0.72f),
            cornerRadius = CornerRadius(5f, 5f)
        )

        // Headlight beams
        if (!v.isWrecked) {
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.85f), radius = 3.5f, center = Offset(v.x + len / 2f - 2f, v.y - wid * 0.3f))
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.85f), radius = 3.5f, center = Offset(v.x + len / 2f - 2f, v.y + wid * 0.3f))
        }

        // Police Lightbar Flashing Red/Blue
        if (v.type == VehicleType.POLICE_CRUISER || v.type == VehicleType.SWAT_TRUCK) {
            val flashLeft = ((worldTimeSec * 8f).toInt() % 2 == 0)
            val leftCol = if (v.isSirenActive && flashLeft) Color(0xFFEF4444) else Color(0xFF1D4ED8)
            val rightCol = if (v.isSirenActive && !flashLeft) Color(0xFF3B82F6) else Color(0xFF991B1B)
            drawRect(leftCol, topLeft = Offset(v.x - 4f, v.y - wid * 0.32f), size = Size(8f, wid * 0.32f))
            drawRect(rightCol, topLeft = Offset(v.x - 4f, v.y), size = Size(8f, wid * 0.32f))
        }

        // Tank cannon barrel
        if (v.type == VehicleType.MILITARY_TANK) {
            drawRect(Color(0xFF365314), topLeft = Offset(v.x, v.y - 4f), size = Size(len * 0.62f, 8f))
        }

        if (v.isMissionTarget) {
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(v.x - len / 2f - 4f, v.y - wid / 2f - 4f),
                size = Size(len + 8f, wid + 8f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3f)
            )
        }
    }
}

private fun DrawScope.drawCharacter(
    x: Float,
    y: Float,
    angleRad: Float,
    shirtColor: Color,
    walkPhase: Float,
    isArmed: Boolean,
    isCop: Boolean,
    isTarget: Boolean,
    accentRing: Color? = null
) {
    val deg = Math.toDegrees(angleRad.toDouble()).toFloat()
    if (accentRing != null) {
        drawCircle(accentRing.copy(alpha = 0.5f), radius = 19f, center = Offset(x, y), style = Stroke(width = 2.5f))
    }
    if (isTarget) {
        drawCircle(Color(0xFFEF4444), radius = 21f, center = Offset(x, y), style = Stroke(width = 3f))
    }

    rotate(degrees = deg, pivot = Offset(x, y)) {
        val swing = sin(walkPhase) * 4f
        // Shadow
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = 13f, center = Offset(x + 2f, y + 3f))
        // Shoulders
        drawRoundRect(
            color = shirtColor,
            topLeft = Offset(x - 7f, y - 12f),
            size = Size(14f, 24f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Hands / Gun
        drawCircle(Color(0xFFE5B89B), radius = 4f, center = Offset(x + 6f + swing, y - 10f))
        drawCircle(Color(0xFFE5B89B), radius = 4f, center = Offset(x + 6f - swing, y + 10f))
        if (isArmed) {
            drawRect(Color(0xFF111827), topLeft = Offset(x + 5f, y - 2f), size = Size(14f, 4f))
        }
        // Head
        drawCircle(Color(0xFFD6A381), radius = 7.5f, center = Offset(x, y))
        if (isCop) {
            drawCircle(Color(0xFF1E3A8A), radius = 6.5f, center = Offset(x - 1f, y))
        }
    }
}
