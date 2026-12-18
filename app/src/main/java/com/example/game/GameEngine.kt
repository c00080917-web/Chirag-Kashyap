package com.example.game

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.example.audio.SantosSoundEngine
import com.example.data.CareerProfile
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class InputControls(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val sprinting: Boolean = false,
    val firing: Boolean = false,
    val gas: Boolean = false,
    val brake: Boolean = false,
    val steer: Float = 0f,
    val handbrake: Boolean = false,
    val autoAimEnabled: Boolean = true
)

class GameEngine(
    private val soundEngine: SantosSoundEngine,
    private val onCareerDirty: (WorldRenderSnapshot) -> Unit,
    private val onMissionCompleted: (MissionDefinition, ProtagonistId, Long) -> Unit
) {
    private var nextEntityId = 100
    private var worldTimeSec = 0f
    private var frameTick = 0L

    private var activeCharacter = ProtagonistId.DARIUS
    private var playerX = activeCharacter.defaultSpawnX
    private var playerY = activeCharacter.defaultSpawnY
    private var playerAngle = -1.57f
    private var playerWalkPhase = 0f

    private var health = 100f
    private var maxHealth = 100f
    private var armor = 50f
    private var maxArmor = 100f
    private var specialEnergy = 100f
    private var specialActive = false

    private var cash = 5000L
    private var wantedLevel = 0
    private var wantedHeat = 0f
    private var evadeTimer = 0f
    private var bustTimer = 0f
    private var lastFireMs = 0L
    private var sirenSoundTimer = 0f
    private var bannerTimer = 0f
    private var statusBanner: String? = null

    private var equippedWeapon = WeaponType.PISTOL
    private val ammoByWeapon = mutableMapOf(
        WeaponType.FISTS to 999,
        WeaponType.PISTOL to 48
    )
    private val unlockedWeapons = mutableSetOf(WeaponType.FISTS, WeaponType.PISTOL)
    private val completedMissions = mutableSetOf<String>()
    private var ownedVehicleColor = VehicleColorOption.SUNSET_RED

    private var drivingVehicleId: Int? = null
    private var radioStation = RadioStation.RADIO_LOS_SANTOS
    private var waypointX: Float? = null
    private var waypointY: Float? = null
    private var activeMission = ActiveMissionState()
    private var outcome = GameOutcome.NONE

    private var totalEliminations = 0L
    private var totalArrests = 0L
    private var highestWantedLevel = 0

    private val vehicles = WorldData.initialVehicles(ownedVehicleColor.color).toMutableList()
    private val npcs = WorldData.initialNpcs().toMutableList()
    private val projectiles = mutableListOf<ProjectileEntity>()
    private val particles = mutableListOf<ParticleEntity>()
    private val skidMarks = mutableListOf<SkidMark>()
    private val popups = mutableListOf<FloatingPopup>()
    private val pickups = WorldData.initialPickups().toMutableList()

    private var chopperX = -500f
    private var chopperY = -500f
    private var chopperAngle = 0f
    private var policeSpawnCooldown = 0f
    private var missionSpawnedVehicleId: Int? = null

    fun applyCloudProfile(profile: CareerProfile) {
        activeCharacter = ProtagonistId.safeFromString(profile.activeCharacter)
        cash = profile.cash
        completedMissions.clear()
        completedMissions.addAll(profile.completedMissions)
        unlockedWeapons.clear()
        unlockedWeapons.add(WeaponType.FISTS)
        unlockedWeapons.add(WeaponType.PISTOL)
        profile.unlockedWeapons.forEach { raw ->
            WeaponType.entries.firstOrNull { it.name == raw }?.let { w ->
                unlockedWeapons.add(w)
                ammoByWeapon.putIfAbsent(w, w.clipAmmo)
            }
        }
        ownedVehicleColor = VehicleColorOption.safeFromString(profile.ownedVehicleColor)
        totalArrests = profile.totalArrests
        totalEliminations = profile.totalEliminations
        highestWantedLevel = profile.highestWantedLevel.toInt().coerceIn(0, 5)
    }

    fun step(dtRaw: Float, input: InputControls): WorldRenderSnapshot {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        frameTick++
        worldTimeSec += dt

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) statusBanner = null
        }

        if (outcome != GameOutcome.NONE) {
            updateParticlesAndPopups(dt)
            return buildSnapshot()
        }

        // Special Ability time scale
        val timeScale = if (specialActive) {
            specialEnergy -= dt * 16f
            if (specialEnergy <= 0f) {
                specialEnergy = 0f
                specialActive = false
            }
            if (activeCharacter == ProtagonistId.MARCUS || activeCharacter == ProtagonistId.DARIUS) 0.5f else 1f
        } else {
            specialEnergy = (specialEnergy + dt * 4.5f).coerceAtMost(100f)
            1f
        }

        val worldDt = dt * timeScale

        updatePlayer(dt, worldDt, input)
        updateVehicles(worldDt)
        updateNpcs(worldDt)
        updateProjectiles(worldDt)
        updatePoliceDispatch(worldDt)
        updatePickups(dt)
        updateActiveMission()
        updateParticlesAndPopups(dt)

        return buildSnapshot()
    }

    private fun updatePlayer(playerDt: Float, worldDt: Float, input: InputControls) {
        val vId = drivingVehicleId
        if (vId != null) {
            val idx = vehicles.indexOfFirst { it.id == vId }
            if (idx >= 0) {
                val car = vehicles[idx]
                if (car.isWrecked) {
                    drivingVehicleId = null
                    applyPlayerDamage(45f)
                } else {
                    val nitroMult = if (specialActive && activeCharacter == ProtagonistId.DARIUS) 1.38f else 1f
                    val gripMult = if (specialActive && activeCharacter == ProtagonistId.DARIUS) 1.45f else 1f

                    // Steering from either steering buttons or analog joystick X
                    val effectiveSteer = if (kotlin.math.abs(input.steer) > 0.05f) input.steer else input.moveX
                    val effectiveGas = input.gas || input.moveY < -0.25f
                    val effectiveBrake = input.brake || input.moveY > 0.25f

                    var speed = car.speed
                    val maxSpd = car.type.maxSpeed * nitroMult
                    if (effectiveGas) {
                        speed += car.type.accel * nitroMult * playerDt
                    } else if (effectiveBrake) {
                        speed -= car.type.accel * 1.15f * playerDt
                    } else {
                        speed *= (1f - 1.8f * playerDt).coerceAtLeast(0f)
                    }
                    speed = speed.coerceIn(-maxSpd * 0.38f, maxSpd)

                    val speedRatio = (kotlin.math.abs(speed) / maxSpd).coerceIn(0.15f, 1f)
                    val driftFactor = if (input.handbrake) 1.45f else 1f
                    val dirSign = if (speed >= -5f) 1f else -1f
                    val newAngle = car.angleRad + effectiveSteer * car.type.turnRate * gripMult * driftFactor * speedRatio * dirSign * playerDt

                    if (input.handbrake && kotlin.math.abs(speed) > 120f) {
                        speed *= (1f - 1.2f * playerDt).coerceAtLeast(0f)
                        val rearX = car.x - cos(newAngle) * (car.type.height * 0.42f)
                        val rearY = car.y - sin(newAngle) * (car.type.height * 0.42f)
                        skidMarks.add(SkidMark(car.x, car.y, rearX, rearY, 0.55f))
                        if (skidMarks.size > 160) skidMarks.removeAt(0)
                    }

                    val vx = cos(newAngle) * speed
                    val vy = sin(newAngle) * speed
                    var nx = (car.x + vx * playerDt).coerceIn(WorldData.OCEAN_WIDTH + 20f, WorldData.WORLD_SIZE - 40f)
                    var ny = (car.y + vy * playerDt).coerceIn(40f, WorldData.WORLD_SIZE - 40f)

                    // Check stunt ramps
                    var airborne = (car.airborneTimer - playerDt).coerceAtLeast(0f)
                    if (airborne <= 0f && speed > 280f) {
                        WorldData.stuntRamps.forEach { ramp ->
                            if (nx >= ramp.rect.left && nx <= ramp.rect.right && ny >= ramp.rect.top && ny <= ramp.rect.bottom) {
                                airborne = 1.1f
                                cash += 2500L
                                soundEngine.playCashPickup()
                                showBanner("${ramp.label}! +$2,500")
                                popups.add(FloatingPopup("STUNT JUMP +$2,500", nx, ny - 30f, Color(0xFFFACC15), 1.6f))
                                onCareerDirty(buildSnapshot())
                            }
                        }
                    }

                    // Building collision
                    val collided = resolveBuildingCollision(nx, ny, car.type.width * 0.52f)
                    var finalSpeed = speed
                    var carHealth = car.health
                    if (collided.first != nx || collided.second != ny) {
                        if (kotlin.math.abs(speed) > 220f) {
                            carHealth -= kotlin.math.abs(speed) * 0.04f
                            spawnImpactSparks(nx, ny)
                        }
                        nx = collided.first
                        ny = collided.second
                        finalSpeed *= 0.45f
                    }

                    vehicles[idx] = car.copy(
                        x = nx,
                        y = ny,
                        angleRad = newAngle,
                        speed = finalSpeed,
                        vx = vx,
                        vy = vy,
                        health = carHealth,
                        airborneTimer = airborne,
                        isWrecked = carHealth <= 0f
                    )
                    playerX = nx
                    playerY = ny
                    playerAngle = newAngle

                    if (car.isSirenActive) {
                        sirenSoundTimer -= playerDt
                        if (sirenSoundTimer <= 0f) {
                            sirenSoundTimer = 0.75f
                            soundEngine.playSirenChirp()
                        }
                    }

                    if (input.firing) {
                        handlePlayerAttack()
                    }
                    return
                }
            } else {
                drivingVehicleId = null
            }
        }

        // On-Foot Movement
        val mag = hypot(input.moveX, input.moveY)
        if (mag > 0.08f) {
            val normX = input.moveX / mag
            val normY = input.moveY / mag
            val sprintSpeed = if (input.sprinting) 295f else 195f
            val beachSlow = if (playerX < WorldData.BEACH_END_X) 0.8f else 1f
            val moveAmt = sprintSpeed * beachSlow * playerDt * mag.coerceAtMost(1f)
            var nx = (playerX + normX * moveAmt).coerceIn(WorldData.OCEAN_WIDTH - 15f, WorldData.WORLD_SIZE - 25f)
            var ny = (playerY + normY * moveAmt).coerceIn(25f, WorldData.WORLD_SIZE - 25f)
            val resolved = resolveBuildingCollision(nx, ny, 16f)
            nx = resolved.first
            ny = resolved.second
            playerX = nx
            playerY = ny
            playerAngle = atan2(normY, normX)
            playerWalkPhase += playerDt * (if (input.sprinting) 14f else 9f)
        }

        if (input.firing) {
            handlePlayerAttack(input.autoAimEnabled)
        }
    }

    private fun handlePlayerAttack(autoAim: Boolean = true) {
        val now = System.currentTimeMillis()
        val fireRateFactor = if (specialActive && activeCharacter == ProtagonistId.MARCUS) 0.65f else 1f
        val cooldown = (equippedWeapon.fireCooldownMs * fireRateFactor).toLong()
        if (now - lastFireMs < cooldown) return

        val currentAmmo = ammoByWeapon[equippedWeapon] ?: 0
        if (equippedWeapon != WeaponType.FISTS && currentAmmo <= 0) {
            equippedWeapon = WeaponType.FISTS
            showBanner("Out of ammo! Switched to Knuckles")
            return
        }

        lastFireMs = now

        // Auto-aim to nearest NPC within weapon range
        var aimAngle = playerAngle
        if (autoAim) {
            val target = npcs
                .filter { hypot(it.x - playerX, it.y - playerY) <= equippedWeapon.range.coerceAtLeast(180f) }
                .minByOrNull {
                    val priorityBias = if (it.role != NpcRole.CIVILIAN) 0f else 180f
                    hypot(it.x - playerX, it.y - playerY) + priorityBias
                }
            if (target != null) {
                aimAngle = atan2(target.y - playerY, target.x - playerX)
                playerAngle = aimAngle
            }
        }

        val dmgMultiplier = if (specialActive && activeCharacter == ProtagonistId.CRAZ) 2.5f else 1f

        if (equippedWeapon == WeaponType.FISTS) {
            soundEngine.playGunshot(isHeavy = false)
            var hitAny = false
            val iterator = npcs.listIterator()
            while (iterator.hasNext()) {
                val npc = iterator.next()
                val dist = hypot(npc.x - playerX, npc.y - playerY)
                if (dist <= equippedWeapon.range) {
                    hitAny = true
                    val newHp = npc.health - (equippedWeapon.damage * dmgMultiplier)
                    if (newHp <= 0f) {
                        onNpcKilled(npc)
                        iterator.remove()
                    } else {
                        iterator.set(npc.copy(health = newHp, panicTimer = 6f))
                    }
                    spawnBloodOrHitParticles(npc.x, npc.y, Color(0xFFEF4444))
                }
            }
            if (hitAny) addCrimeHeat(14f)
            return
        }

        ammoByWeapon[equippedWeapon] = (currentAmmo - 1).coerceAtLeast(0)
        soundEngine.playGunshot(
            isHeavy = equippedWeapon == WeaponType.ASSAULT_RIFLE || equippedWeapon == WeaponType.RPG,
            isShotgun = equippedWeapon == WeaponType.SHOTGUN
        )

        repeat(equippedWeapon.pellets) {
            val spread = (Random.nextFloat() - 0.5f) * equippedWeapon.spreadRad
            val angle = aimAngle + spread
            val muzzleX = playerX + cos(angle) * 20f
            val muzzleY = playerY + sin(angle) * 20f
            projectiles.add(
                ProjectileEntity(
                    id = nextEntityId++,
                    x = muzzleX,
                    y = muzzleY,
                    prevX = muzzleX,
                    prevY = muzzleY,
                    vx = cos(angle) * equippedWeapon.bulletSpeed,
                    vy = sin(angle) * equippedWeapon.bulletSpeed,
                    damage = (equippedWeapon.damage * dmgMultiplier).toInt(),
                    fromPlayer = true,
                    lifeSec = equippedWeapon.range / equippedWeapon.bulletSpeed,
                    isExplosive = equippedWeapon.isExplosive
                )
            )
        }

        // Muzzle flash
        particles.add(
            ParticleEntity(
                x = playerX + cos(aimAngle) * 22f,
                y = playerY + sin(aimAngle) * 22f,
                vx = 0f,
                vy = 0f,
                radius = 9f,
                color = Color(0xFFFDE047),
                life = 0.08f,
                maxLife = 0.08f
            )
        )
        addCrimeHeat(if (equippedWeapon.isExplosive) 35f else 8f)
    }

    private fun updateVehicles(dt: Float) {
        val iterator = vehicles.listIterator()
        while (iterator.hasNext()) {
            val v = iterator.next()
            if (v.id == drivingVehicleId) continue

            if (v.isWrecked) {
                if (Random.nextFloat() < 0.15f) {
                    particles.add(
                        ParticleEntity(
                            v.x + (Random.nextFloat() - 0.5f) * 20f,
                            v.y + (Random.nextFloat() - 0.5f) * 20f,
                            0f, -35f, 10f, Color(0xFF475569), 0.7f, 0.7f
                        )
                    )
                }
                continue
            }

            if (v.isEmergency && v.isOccupiedByTraffic) {
                // Police / SWAT / Tank AI chasing player!
                val dx = playerX - v.x
                val dy = playerY - v.y
                val dist = hypot(dx, dy)
                val targetAng = atan2(dy, dx)
                val diff = normalizeAngle(targetAng - v.angleRad)
                val newAng = v.angleRad + diff.coerceIn(-v.type.turnRate * dt, v.type.turnRate * dt)
                val desiredSpeed = if (dist > 140f) v.type.maxSpeed * 0.72f else 90f
                val nx = (v.x + cos(newAng) * desiredSpeed * dt).coerceIn(WorldData.OCEAN_WIDTH + 30f, WorldData.WORLD_SIZE - 40f)
                val ny = (v.y + sin(newAng) * desiredSpeed * dt).coerceIn(40f, WorldData.WORLD_SIZE - 40f)
                val resolved = resolveBuildingCollision(nx, ny, v.type.width * 0.5f)
                iterator.set(v.copy(x = resolved.first, y = resolved.second, angleRad = newAng, speed = desiredSpeed))

                // Police vehicle hits player on foot
                if (drivingVehicleId == null && dist < 42f && desiredSpeed > 110f) {
                    applyPlayerDamage(14f)
                }
                continue
            }

            if (v.isOccupiedByTraffic) {
                val spd = if (v.speed <= 10f) 150f else v.speed
                var nx = v.x + cos(v.angleRad) * spd * dt
                var ny = v.y + sin(v.angleRad) * spd * dt
                var newAngle = v.angleRad

                // Turn at map boundaries or building obstacles
                val resolved = resolveBuildingCollision(nx, ny, v.type.width * 0.52f)
                if (nx < 580f || nx > WorldData.WORLD_SIZE - 100f || ny < 120f || ny > WorldData.WORLD_SIZE - 100f ||
                    resolved.first != nx || resolved.second != ny
                ) {
                    newAngle += (PI / 2.0).toFloat()
                    nx = v.x
                    ny = v.y
                }
                iterator.set(v.copy(x = nx, y = ny, angleRad = newAngle, speed = spd))
            } else if (kotlin.math.abs(v.speed) > 5f) {
                // Coasting empty vehicle
                val decayed = v.speed * (1f - 2.5f * dt).coerceAtLeast(0f)
                val nx = v.x + cos(v.angleRad) * decayed * dt
                val ny = v.y + sin(v.angleRad) * decayed * dt
                val resolved = resolveBuildingCollision(nx, ny, v.type.width * 0.5f)
                iterator.set(v.copy(x = resolved.first, y = resolved.second, speed = decayed))
            }
        }

        // Player car ramming NPCs!
        val pCar = drivingVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
        if (pCar != null && kotlin.math.abs(pCar.speed) > 110f && pCar.airborneTimer <= 0.1f) {
            val npcIter = npcs.listIterator()
            while (npcIter.hasNext()) {
                val npc = npcIter.next()
                if (hypot(npc.x - pCar.x, npc.y - pCar.y) < (pCar.type.width * 0.65f + 14f)) {
                    onNpcKilled(npc)
                    npcIter.remove()
                    spawnBloodOrHitParticles(npc.x, npc.y, Color(0xFFEF4444))
                    addCrimeHeat(if (npc.role == NpcRole.BEAT_COP || npc.role == NpcRole.SWAT_AGENT) 35f else 18f)
                }
            }
        }
    }

    private fun updateNpcs(dt: Float) {
        val iterator = npcs.listIterator()
        while (iterator.hasNext()) {
            val npc = iterator.next()
            val dx = playerX - npc.x
            val dy = playerY - npc.y
            val dist = hypot(dx, dy)

            val isPolice = npc.role == NpcRole.BEAT_COP || npc.role == NpcRole.SWAT_AGENT || npc.role == NpcRole.ARMY_SOLDIER
            val isHostile = (isPolice && wantedLevel > 0) || npc.role == NpcRole.GANGSTER && (npc.panicTimer > 0f || npc.isMissionTarget) || npc.role == NpcRole.SECURITY_GUARD

            if (isHostile && dist < 560f) {
                val targetAngle = atan2(dy, dx)
                val speed = if (dist > 190f) 115f else 0f
                var nx = npc.x + cos(targetAngle) * speed * dt
                var ny = npc.y + sin(targetAngle) * speed * dt
                val resolved = resolveBuildingCollision(nx, ny, 14f)
                nx = resolved.first
                ny = resolved.second

                var cd = npc.shootCooldownMs - (dt * 1000f).toLong()
                if (cd <= 0L && dist < 440f) {
                    cd = when (npc.role) {
                        NpcRole.SWAT_AGENT, NpcRole.ARMY_SOLDIER -> 520L
                        NpcRole.BEAT_COP -> 850L
                        else -> 980L
                    }
                    val spread = (Random.nextFloat() - 0.5f) * 0.18f
                    val ang = targetAngle + spread
                    projectiles.add(
                        ProjectileEntity(
                            id = nextEntityId++,
                            x = nx + cos(ang) * 16f,
                            y = ny + sin(ang) * 16f,
                            prevX = nx,
                            prevY = ny,
                            vx = cos(ang) * 780f,
                            vy = sin(ang) * 780f,
                            damage = if (npc.role == NpcRole.ARMY_SOLDIER) 16 else 9,
                            fromPlayer = false,
                            lifeSec = 0.7f
                        )
                    )
                }

                iterator.set(
                    npc.copy(
                        x = nx,
                        y = ny,
                        angleRad = targetAngle,
                        walkPhase = npc.walkPhase + (if (speed > 0f) dt * 8f else 0f),
                        shootCooldownMs = cd
                    )
                )
            } else {
                // Civilian wander or flee
                val fleeing = npc.panicTimer > 0f && dist < 500f
                val ang = if (fleeing) atan2(-dy, -dx) else npc.angleRad + (if (Random.nextFloat() < 0.02f) (Random.nextFloat() - 0.5f) * 1.6f else 0f)
                val speed = if (fleeing) 160f else 48f
                var nx = (npc.x + cos(ang) * speed * dt).coerceIn(WorldData.OCEAN_WIDTH + 20f, WorldData.WORLD_SIZE - 40f)
                var ny = (npc.y + sin(ang) * speed * dt).coerceIn(40f, WorldData.WORLD_SIZE - 40f)
                val resolved = resolveBuildingCollision(nx, ny, 14f)
                nx = resolved.first
                ny = resolved.second
                iterator.set(
                    npc.copy(
                        x = nx,
                        y = ny,
                        angleRad = ang,
                        walkPhase = npc.walkPhase + dt * (if (fleeing) 10f else 4f),
                        panicTimer = (npc.panicTimer - dt).coerceAtLeast(0f)
                    )
                )
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.listIterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val nx = p.x + p.vx * dt
            val ny = p.y + p.vy * dt
            val remLife = p.lifeSec - dt

            if (remLife <= 0f || hitsAnyBuilding(nx, ny)) {
                if (p.isExplosive) {
                    triggerExplosion(nx, ny)
                } else {
                    spawnImpactSparks(nx, ny)
                }
                iter.remove()
                continue
            }

            var consumed = false
            if (p.fromPlayer) {
                // Hit NPCs
                val npcIter = npcs.listIterator()
                while (npcIter.hasNext()) {
                    val npc = npcIter.next()
                    if (hypot(npc.x - nx, npc.y - ny) < 18f) {
                        if (p.isExplosive) {
                            triggerExplosion(nx, ny)
                        } else {
                            val hp = npc.health - p.damage
                            spawnBloodOrHitParticles(nx, ny, Color(0xFFEF4444))
                            if (hp <= 0f) {
                                onNpcKilled(npc)
                                npcIter.remove()
                            } else {
                                npcIter.set(npc.copy(health = hp, panicTimer = 8f))
                            }
                        }
                        consumed = true
                        break
                    }
                }
                // Hit Vehicles
                if (!consumed) {
                    val vIter = vehicles.listIterator()
                    while (vIter.hasNext()) {
                        val v = vIter.next()
                        if (v.id == drivingVehicleId) continue
                        if (hypot(v.x - nx, v.y - ny) < v.type.width * 0.65f) {
                            if (p.isExplosive) {
                                triggerExplosion(nx, ny)
                            } else {
                                val newHp = v.health - p.damage
                                spawnImpactSparks(nx, ny)
                                if (newHp <= 0f && !v.isWrecked) {
                                    triggerExplosion(v.x, v.y)
                                    vIter.set(v.copy(health = 0f, isWrecked = true, isOccupiedByTraffic = false, speed = 0f))
                                } else {
                                    vIter.set(v.copy(health = newHp))
                                }
                            }
                            consumed = true
                            break
                        }
                    }
                }
            } else {
                // Enemy projectile hitting player
                val hitRadius = if (drivingVehicleId != null) 28f else 16f
                if (hypot(playerX - nx, playerY - ny) < hitRadius) {
                    applyPlayerDamage(p.damage.toFloat())
                    spawnBloodOrHitParticles(nx, ny, Color(0xFFEF4444))
                    consumed = true
                }
            }

            if (consumed) {
                iter.remove()
            } else {
                iter.set(p.copy(x = nx, y = ny, prevX = p.x, prevY = p.y, lifeSec = remLife))
            }
        }
    }

    private fun triggerExplosion(ex: Float, ey: Float) {
        soundEngine.playExplosion()
        repeat(24) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 70f + Random.nextFloat() * 260f
            particles.add(
                ParticleEntity(
                    x = ex,
                    y = ey,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    radius = 8f + Random.nextFloat() * 16f,
                    color = if (it % 2 == 0) Color(0xFFF97316) else Color(0xFFFACC15),
                    life = 0.55f,
                    maxLife = 0.55f
                )
            )
        }

        // Splash damage to NPCs
        val npcIter = npcs.listIterator()
        while (npcIter.hasNext()) {
            val npc = npcIter.next()
            if (hypot(npc.x - ex, npc.y - ey) < 150f) {
                onNpcKilled(npc)
                npcIter.remove()
            }
        }

        // Splash damage to vehicles
        val vIter = vehicles.listIterator()
        while (vIter.hasNext()) {
            val v = vIter.next()
            if (hypot(v.x - ex, v.y - ey) < 150f && !v.isWrecked) {
                val hp = v.health - 180f
                vIter.set(v.copy(health = hp.coerceAtLeast(0f), isWrecked = hp <= 0f, isOccupiedByTraffic = false, speed = 0f))
            }
        }

        addCrimeHeat(45f)
    }

    private fun updatePoliceDispatch(dt: Float) {
        if (wantedLevel <= 0) {
            chopperActiveState(false)
            evadeTimer = 0f
            bustTimer = 0f
            return
        }

        if (wantedLevel >= 3) {
            chopperAngle += dt * 0.9f
            chopperX = playerX + cos(chopperAngle) * 190f
            chopperY = playerY + sin(chopperAngle) * 190f
        } else {
            chopperX = -500f
            chopperY = -500f
        }

        // Check nearest police proximity
        val nearestCopNpc = npcs.filter {
            it.role == NpcRole.BEAT_COP || it.role == NpcRole.SWAT_AGENT || it.role == NpcRole.ARMY_SOLDIER
        }.minOfOrNull { hypot(it.x - playerX, it.y - playerY) } ?: 9999f

        val nearestCopCar = vehicles.filter {
            it.isEmergency && it.isOccupiedByTraffic && !it.isWrecked
        }.minOfOrNull { hypot(it.x - playerX, it.y - playerY) } ?: 9999f

        val minCopDist = minOf(nearestCopNpc, nearestCopCar)

        // Busted check (only on foot when cop is right next to player)
        if (drivingVehicleId == null && minCopDist < 76f) {
            bustTimer += dt * 0.45f
            if (bustTimer >= 1f) {
                triggerBusted()
                return
            }
        } else {
            bustTimer = (bustTimer - dt * 0.8f).coerceAtLeast(0f)
        }

        // Evading check
        if (minCopDist > 460f) {
            evadeTimer += dt * 0.11f
            if (evadeTimer >= 1f) {
                clearWantedLevel("WANTED LEVEL LOST")
                return
            }
        } else {
            evadeTimer = (evadeTimer - dt * 0.25f).coerceAtLeast(0f)
        }

        // Spawn reinforcement units up to wantedLevel cap
        policeSpawnCooldown -= dt
        if (policeSpawnCooldown <= 0f) {
            policeSpawnCooldown = 3.5f
            val activePoliceCars = vehicles.count { it.isEmergency && it.isOccupiedByTraffic && !it.isWrecked }
            val maxCars = (wantedLevel + 1).coerceAtMost(5)
            if (activePoliceCars < maxCars) {
                val angle = Random.nextFloat() * 6.28f
                val sx = (playerX + cos(angle) * 760f).coerceIn(600f, WorldData.WORLD_SIZE - 120f)
                val sy = (playerY + sin(angle) * 760f).coerceIn(120f, WorldData.WORLD_SIZE - 120f)
                if (!hitsAnyBuilding(sx, sy)) {
                    val unitType = when {
                        wantedLevel >= 5 && activePoliceCars == 0 -> VehicleType.MILITARY_TANK
                        wantedLevel >= 3 -> VehicleType.SWAT_TRUCK
                        else -> VehicleType.POLICE_CRUISER
                    }
                    vehicles.add(
                        VehicleEntity(
                            id = nextEntityId++,
                            type = unitType,
                            x = sx,
                            y = sy,
                            angleRad = atan2(playerY - sy, playerX - sx),
                            color = if (unitType == VehicleType.MILITARY_TANK) Color(0xFF3F6212) else Color(0xFF0F172A),
                            isOccupiedByTraffic = true,
                            isSirenActive = true
                        )
                    )
                }
            }

            val activeCopPeds = npcs.count { it.role == NpcRole.BEAT_COP || it.role == NpcRole.SWAT_AGENT || it.role == NpcRole.ARMY_SOLDIER }
            if (activeCopPeds < wantedLevel * 2) {
                val angle = Random.nextFloat() * 6.28f
                val sx = (playerX + cos(angle) * 480f).coerceIn(580f, WorldData.WORLD_SIZE - 80f)
                val sy = (playerY + sin(angle) * 480f).coerceIn(80f, WorldData.WORLD_SIZE - 80f)
                if (!hitsAnyBuilding(sx, sy)) {
                    val role = when {
                        wantedLevel >= 5 -> NpcRole.ARMY_SOLDIER
                        wantedLevel >= 3 -> NpcRole.SWAT_AGENT
                        else -> NpcRole.BEAT_COP
                    }
                    npcs.add(
                        NpcEntity(
                            id = nextEntityId++,
                            role = role,
                            x = sx,
                            y = sy,
                            angleRad = atan2(playerY - sy, playerX - sx),
                            health = if (role == NpcRole.ARMY_SOLDIER) 160f else 110f,
                            maxHealth = if (role == NpcRole.ARMY_SOLDIER) 160f else 110f,
                            color = when (role) {
                                NpcRole.ARMY_SOLDIER -> Color(0xFF4D7C0F)
                                NpcRole.SWAT_AGENT -> Color(0xFF1E293B)
                                else -> Color(0xFF1D4ED8)
                            }
                        )
                    )
                }
            }
        }
    }

    private fun chopperActiveState(active: Boolean) {
        if (!active) {
            chopperX = -500f
            chopperY = -500f
        }
    }

    private fun updatePickups(dt: Float) {
        val iter = pickups.listIterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (p.respawnTimer > 0f) {
                iter.set(p.copy(respawnTimer = (p.respawnTimer - dt).coerceAtLeast(0f)))
                continue
            }
            if (hypot(playerX - p.x, playerY - p.y) < 38f) {
                when (p.kind) {
                    PickupKind.HEALTH -> {
                        health = (health + p.amount).coerceAtMost(maxHealth)
                        popups.add(FloatingPopup("+${p.amount} HP", p.x, p.y - 18f, Color(0xFF4ADE80), 1.2f))
                    }
                    PickupKind.ARMOR -> {
                        armor = (armor + p.amount).coerceAtMost(maxArmor)
                        popups.add(FloatingPopup("+${p.amount} ARMOR", p.x, p.y - 18f, Color(0xFF38BDF8), 1.2f))
                    }
                    PickupKind.CASH -> {
                        cash += p.amount
                        soundEngine.playCashPickup()
                        popups.add(FloatingPopup("+$${p.amount}", p.x, p.y - 18f, Color(0xFF4ADE80), 1.4f))
                        onCareerDirty(buildSnapshot())
                    }
                    PickupKind.AMMO -> {
                        val targetWep = if (equippedWeapon == WeaponType.FISTS) WeaponType.PISTOL else equippedWeapon
                        ammoByWeapon[targetWep] = (ammoByWeapon[targetWep] ?: 0) + p.amount
                        popups.add(FloatingPopup("+${p.amount} AMMO", p.x, p.y - 18f, Color(0xFFFACC15), 1.2f))
                    }
                }
                iter.set(p.copy(respawnTimer = 25f))
            }
        }
    }

    private fun updateActiveMission() {
        val m = activeMission.mission ?: return
        when (activeMission.stage) {
            ActiveMissionStage.GO_TO_OBJECTIVE -> {
                if (hypot(playerX - m.objectiveX, playerY - m.objectiveY) < 75f) {
                    when (m.id) {
                        "mission_repo" -> {
                            // Spawn red Banshee if missing and instruct player to drive to LS Customs
                            val existingCar = vehicles.firstOrNull { it.isMissionTarget }
                            if (existingCar == null || drivingVehicleId == existingCar.id) {
                                activeMission = activeMission.copy(
                                    stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                                    stageLabel = "Deliver Banshee to LS Customs",
                                    targetX = m.dropoffX,
                                    targetY = m.dropoffY
                                )
                                showBanner("Steal the Banshee & deliver to LS Customs!")
                            }
                        }
                        "mission_vangelico" -> {
                            addCrimeHeat(85f) // 3 stars
                            activeMission = activeMission.copy(
                                stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                                stageLabel = "Grabbed Diamonds! Escape to Safehouse",
                                targetX = m.dropoffX,
                                targetY = m.dropoffY
                            )
                            soundEngine.playCashPickup()
                            showBanner("ALARM TRIGGERED! Lose the cops & reach Safehouse!")
                        }
                        "mission_convoy" -> {
                            val remaining = npcs.count { it.isMissionTarget }
                            if (remaining == 0) {
                                activeMission = activeMission.copy(
                                    stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                                    stageLabel = "Cartel Eliminated! Return to Dropoff",
                                    targetX = m.dropoffX,
                                    targetY = m.dropoffY
                                )
                            } else {
                                activeMission = activeMission.copy(
                                    stage = ActiveMissionStage.ELIMINATE_TARGETS,
                                    stageLabel = "Eliminate Cartel Guards ($remaining left)",
                                    remainingTargets = remaining
                                )
                            }
                        }
                        "mission_pacific" -> {
                            addCrimeHeat(130f) // 4 stars
                            val remaining = npcs.count { it.isMissionTarget }
                            if (remaining > 0) {
                                activeMission = activeMission.copy(
                                    stage = ActiveMissionStage.ELIMINATE_TARGETS,
                                    stageLabel = "Clear Vault Security ($remaining left)",
                                    remainingTargets = remaining
                                )
                            } else {
                                activeMission = activeMission.copy(
                                    stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                                    stageLabel = "Vault Cracked! Escape to LSIA Runway",
                                    targetX = m.dropoffX,
                                    targetY = m.dropoffY
                                )
                            }
                            showBanner("PACIFIC STANDARD BREACHED! Fight your way out!")
                        }
                    }
                }
            }
            ActiveMissionStage.ELIMINATE_TARGETS -> {
                val remaining = npcs.count { it.isMissionTarget }
                if (remaining <= 0) {
                    activeMission = activeMission.copy(
                        stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                        stageLabel = "Area Clear! Escape to Dropoff",
                        targetX = m.dropoffX,
                        targetY = m.dropoffY,
                        remainingTargets = 0
                    )
                    showBanner("Targets Neutralized! Head to the Dropoff!")
                } else {
                    activeMission = activeMission.copy(
                        stageLabel = "Eliminate Hostiles ($remaining left)",
                        remainingTargets = remaining
                    )
                }
            }
            ActiveMissionStage.DELIVER_OR_ESCAPE -> {
                if (hypot(playerX - m.dropoffX, playerY - m.dropoffY) < 85f) {
                    cash += m.payout
                    completedMissions.add(m.id)
                    soundEngine.playMissionComplete()
                    clearWantedLevel(null)
                    showBanner("MISSION PASSED! +$${m.payout}")
                    popups.add(FloatingPopup("+$${m.payout}", playerX, playerY - 30f, Color(0xFFFACC15), 2.2f))
                    activeMission = ActiveMissionState()
                    val snapshot = buildSnapshot()
                    onMissionCompleted(m, activeCharacter, m.payout)
                    onCareerDirty(snapshot)
                }
            }
            ActiveMissionStage.NONE -> Unit
        }
    }

    fun startMission(mission: MissionDefinition) {
        if (outcome != GameOutcome.NONE) return
        // Clean up prior mission entities
        npcs.removeAll { it.isMissionTarget }
        missionSpawnedVehicleId = null

        when (mission.id) {
            "mission_repo" -> {
                val carId = nextEntityId++
                missionSpawnedVehicleId = carId
                vehicles.add(
                    VehicleEntity(
                        id = carId,
                        type = VehicleType.SUPERCAR,
                        x = mission.objectiveX,
                        y = mission.objectiveY,
                        angleRad = 0f,
                        color = Color(0xFFEF4444),
                        isPlayerOwned = true,
                        isMissionTarget = true
                    )
                )
            }
            "mission_convoy" -> {
                repeat(4) { i ->
                    npcs.add(
                        NpcEntity(
                            id = nextEntityId++,
                            role = NpcRole.GANGSTER,
                            x = mission.objectiveX + (i - 1.5f) * 55f,
                            y = mission.objectiveY + (if (i % 2 == 0) -30f else 30f),
                            angleRad = 0f,
                            health = 120f,
                            maxHealth = 120f,
                            color = Color(0xFFA855F7),
                            panicTimer = 999f,
                            isMissionTarget = true
                        )
                    )
                }
            }
            "mission_pacific" -> {
                repeat(5) { i ->
                    npcs.add(
                        NpcEntity(
                            id = nextEntityId++,
                            role = NpcRole.SECURITY_GUARD,
                            x = mission.objectiveX + (i - 2) * 50f,
                            y = mission.objectiveY + 45f,
                            angleRad = -1.57f,
                            health = 135f,
                            maxHealth = 135f,
                            color = Color(0xFF0F172A),
                            panicTimer = 999f,
                            isMissionTarget = true
                        )
                    )
                }
            }
        }

        activeMission = ActiveMissionState(
            mission = mission,
            stage = ActiveMissionStage.GO_TO_OBJECTIVE,
            stageLabel = mission.briefing,
            targetX = mission.objectiveX,
            targetY = mission.objectiveY
        )
        waypointX = mission.objectiveX
        waypointY = mission.objectiveY
        showBanner("MISSION STARTED: ${mission.title}")
    }

    fun toggleEnterExitVehicle() {
        if (outcome != GameOutcome.NONE) return
        val currentCarId = drivingVehicleId
        if (currentCarId != null) {
            val car = vehicles.firstOrNull { it.id == currentCarId }
            if (car != null) {
                // Exit to left door
                val exitAngle = car.angleRad - (PI / 2.0).toFloat()
                val ex = (car.x + cos(exitAngle) * 42f).coerceIn(WorldData.OCEAN_WIDTH + 20f, WorldData.WORLD_SIZE - 30f)
                val ey = (car.y + sin(exitAngle) * 42f).coerceIn(30f, WorldData.WORLD_SIZE - 30f)
                val safe = resolveBuildingCollision(ex, ey, 16f)
                playerX = safe.first
                playerY = safe.second
            }
            drivingVehicleId = null
            return
        }

        val nearest = findNearestEnterableVehicle() ?: return
        val idx = vehicles.indexOfFirst { it.id == nearest.id }
        if (idx >= 0) {
            val v = vehicles[idx]
            if (v.isOccupiedByTraffic) {
                // Hijack! Eject traffic driver
                npcs.add(
                    NpcEntity(
                        id = nextEntityId++,
                        role = if (v.isEmergency) NpcRole.BEAT_COP else NpcRole.CIVILIAN,
                        x = v.x - cos(v.angleRad - 1.57f) * 38f,
                        y = v.y - sin(v.angleRad - 1.57f) * 38f,
                        angleRad = v.angleRad,
                        health = 70f,
                        maxHealth = 70f,
                        color = if (v.isEmergency) Color(0xFF1D4ED8) else Color(0xFFE2E8F0),
                        panicTimer = 8f
                    )
                )
                addCrimeHeat(if (v.isEmergency) 40f else 14f)
            }
            vehicles[idx] = v.copy(isOccupiedByTraffic = false, isPlayerOwned = true)
            drivingVehicleId = v.id
            playerX = v.x
            playerY = v.y
            soundEngine.playHorn()
            if (v.isMissionTarget && activeMission.mission?.id == "mission_repo") {
                activeMission = activeMission.copy(
                    stage = ActiveMissionStage.DELIVER_OR_ESCAPE,
                    stageLabel = "Deliver Banshee to LS Customs",
                    targetX = activeMission.mission!!.dropoffX,
                    targetY = activeMission.mission!!.dropoffY
                )
                showBanner("Got the Banshee! Deliver to LS Customs!")
            }
        }
    }

    fun switchProtagonist(target: ProtagonistId) {
        if (target == activeCharacter || outcome != GameOutcome.NONE) return
        activeCharacter = target
        drivingVehicleId = null
        specialActive = false
        playerX = target.defaultSpawnX
        playerY = target.defaultSpawnY
        clearWantedLevel(null)
        showBanner("SWITCHED TO ${target.displayName.uppercase()}")
        onCareerDirty(buildSnapshot())
    }

    fun selectWeapon(weapon: WeaponType) {
        if (unlockedWeapons.contains(weapon)) {
            equippedWeapon = weapon
        }
    }

    fun buyWeaponOrAmmo(weapon: WeaponType): Boolean {
        if (!unlockedWeapons.contains(weapon)) {
            if (cash < weapon.price) return false
            cash -= weapon.price
            unlockedWeapons.add(weapon)
            ammoByWeapon[weapon] = weapon.clipAmmo * 2
            equippedWeapon = weapon
            soundEngine.playCashPickup()
            onCareerDirty(buildSnapshot())
            return true
        }
        val ammoCost = 350L
        if (weapon != WeaponType.FISTS && cash >= ammoCost) {
            cash -= ammoCost
            ammoByWeapon[weapon] = (ammoByWeapon[weapon] ?: 0) + weapon.clipAmmo
            soundEngine.playCashPickup()
            onCareerDirty(buildSnapshot())
            return true
        }
        return false
    }

    fun buyArmorAndHealth(): Boolean {
        if (cash < 500L) return false
        cash -= 500L
        health = maxHealth
        armor = maxArmor
        soundEngine.playCashPickup()
        onCareerDirty(buildSnapshot())
        return true
    }

    fun resprayAndRepair(colorOption: VehicleColorOption): Boolean {
        val cost = 600L
        if (cash < cost) return false
        cash -= cost
        ownedVehicleColor = colorOption
        drivingVehicleId?.let { id ->
            val idx = vehicles.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val car = vehicles[idx]
                vehicles[idx] = car.copy(
                    color = colorOption.color,
                    health = car.type.maxHealth,
                    isWrecked = false
                )
            }
        }
        clearWantedLevel("RESPRAYED & HEAT CLEARED")
        soundEngine.playCashPickup()
        onCareerDirty(buildSnapshot())
        return true
    }

    fun callMechanicSupercar(): Boolean {
        if (cash < 500L) return false
        cash -= 500L
        val sx = (playerX + 75f).coerceIn(580f, WorldData.WORLD_SIZE - 80f)
        val sy = (playerY + 45f).coerceIn(80f, WorldData.WORLD_SIZE - 80f)
        val safe = resolveBuildingCollision(sx, sy, 30f)
        vehicles.add(
            VehicleEntity(
                id = nextEntityId++,
                type = VehicleType.SUPERCAR,
                x = safe.first,
                y = safe.second,
                angleRad = playerAngle,
                color = ownedVehicleColor.color,
                isPlayerOwned = true
            )
        )
        soundEngine.playHorn()
        showBanner("Mechanic delivered your Banshee 900R!")
        onCareerDirty(buildSnapshot())
        return true
    }

    fun bribeCops(): Boolean {
        if (wantedLevel == 0 || cash < 2000L) return false
        cash -= 2000L
        clearWantedLevel("LESTER CLEARED YOUR WANTED LEVEL")
        soundEngine.playCashPickup()
        onCareerDirty(buildSnapshot())
        return true
    }

    fun activateCheat(code: String) {
        when (code) {
            "TANK" -> {
                val safe = resolveBuildingCollision(playerX + 95f, playerY, 45f)
                vehicles.add(
                    VehicleEntity(
                        id = nextEntityId++,
                        type = VehicleType.MILITARY_TANK,
                        x = safe.first,
                        y = safe.second,
                        angleRad = 0f,
                        color = Color(0xFF4D7C0F),
                        isPlayerOwned = true
                    )
                )
                showBanner("CHEAT: RHINO TANK SPAWNED")
            }
            "WEAPONS" -> {
                WeaponType.entries.forEach {
                    unlockedWeapons.add(it)
                    ammoByWeapon[it] = it.clipAmmo * 3
                }
                equippedWeapon = WeaponType.ASSAULT_RIFLE
                showBanner("CHEAT: ALL WEAPONS UNLOCKED")
                onCareerDirty(buildSnapshot())
            }
            "MAX_STATS" -> {
                health = maxHealth
                armor = maxArmor
                specialEnergy = 100f
                showBanner("CHEAT: MAX HEALTH & ARMOR")
            }
            "SKY_CASH" -> {
                cash += 25_000L
                soundEngine.playCashPickup()
                showBanner("CHEAT: +$25,000 BONUS")
                onCareerDirty(buildSnapshot())
            }
        }
    }

    fun toggleSpecialAbility() {
        if (specialEnergy >= 25f) {
            specialActive = !specialActive
            if (specialActive) {
                showBanner("${activeCharacter.abilityName.uppercase()} ACTIVE")
            }
        }
    }

    fun triggerHornOrSiren() {
        val vId = drivingVehicleId
        if (vId != null) {
            val idx = vehicles.indexOfFirst { it.id == vId }
            if (idx >= 0) {
                val v = vehicles[idx]
                if (v.type.isEmergency) {
                    vehicles[idx] = v.copy(isSirenActive = !v.isSirenActive)
                    soundEngine.playSirenChirp()
                } else {
                    soundEngine.playHorn()
                }
            }
        } else {
            soundEngine.playHorn()
        }
    }

    fun cycleRadio() {
        val list = RadioStation.entries
        radioStation = list[(radioStation.ordinal + 1) % list.size]
        showBanner("${radioStation.stationName} • ${radioStation.genre}")
    }

    fun setWaypoint(wx: Float?, wy: Float?) {
        waypointX = wx
        waypointY = wy
    }

    fun respawnAfterOutcome() {
        val wasArrested = outcome == GameOutcome.BUSTED
        outcome = GameOutcome.NONE
        drivingVehicleId = null
        health = maxHealth
        armor = 25f
        specialEnergy = 100f
        specialActive = false
        clearWantedLevel(null)
        val spawn = if (wasArrested) WorldData.policeSpawn else WorldData.hospitalSpawn
        playerX = spawn.first
        playerY = spawn.second
        cash = (cash - 500L).coerceAtLeast(0L)
        showBanner(if (wasArrested) "Released on $500 Bail" else "Discharged from Pillbox Hill ($500)")
        onCareerDirty(buildSnapshot())
    }

    private fun onNpcKilled(npc: NpcEntity) {
        totalEliminations++
        val dropCash = when (npc.role) {
            NpcRole.GANGSTER, NpcRole.SECURITY_GUARD -> 250L
            NpcRole.SWAT_AGENT, NpcRole.ARMY_SOLDIER -> 400L
            NpcRole.BEAT_COP -> 200L
            NpcRole.CIVILIAN -> 75L
        }
        cash += dropCash
        popups.add(FloatingPopup("+$${dropCash}", npc.x, npc.y - 20f, Color(0xFF4ADE80), 1.3f))
        if (totalEliminations % 3L == 0L) {
            onCareerDirty(buildSnapshot())
        }
    }

    private fun applyPlayerDamage(rawAmount: Float) {
        val resistance = if (specialActive && activeCharacter == ProtagonistId.CRAZ) 0.25f else 1f
        var remaining = rawAmount * resistance
        if (armor > 0f) {
            val absorbed = minOf(armor, remaining)
            armor -= absorbed
            remaining -= absorbed
        }
        health -= remaining
        if (health <= 0f) {
            health = 0f
            outcome = GameOutcome.WASTED
            soundEngine.playWastedStinger()
            onCareerDirty(buildSnapshot())
        }
    }

    private fun triggerBusted() {
        outcome = GameOutcome.BUSTED
        totalArrests++
        soundEngine.playWastedStinger()
        onCareerDirty(buildSnapshot())
    }

    private fun addCrimeHeat(amount: Float) {
        wantedHeat = (wantedHeat + amount).coerceAtMost(220f)
        val newStars = when {
            wantedHeat >= 180f -> 5
            wantedHeat >= 120f -> 4
            wantedHeat >= 75f -> 3
            wantedHeat >= 35f -> 2
            wantedHeat >= 10f -> 1
            else -> 0
        }
        if (newStars > wantedLevel) {
            wantedLevel = newStars
            if (wantedLevel > highestWantedLevel) highestWantedLevel = wantedLevel
            evadeTimer = 0f
            soundEngine.playSirenChirp()
            showBanner("WANTED LEVEL: ${"★".repeat(wantedLevel)}")
            onCareerDirty(buildSnapshot())
        }
    }

    private fun clearWantedLevel(banner: String?) {
        wantedLevel = 0
        wantedHeat = 0f
        evadeTimer = 0f
        bustTimer = 0f
        chopperX = -500f
        chopperY = -500f
        npcs.removeAll { it.role == NpcRole.SWAT_AGENT || it.role == NpcRole.ARMY_SOLDIER }
        vehicles.removeAll { it.isEmergency && it.isOccupiedByTraffic && it.id != drivingVehicleId }
        if (banner != null) showBanner(banner)
    }

    private fun showBanner(text: String) {
        statusBanner = text
        bannerTimer = 3.2f
    }

    private fun updateParticlesAndPopups(dt: Float) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            val rem = pt.life - dt
            if (rem <= 0f) pIter.remove()
            else pIter.set(pt.copy(x = pt.x + pt.vx * dt, y = pt.y + pt.vy * dt, life = rem))
        }
        val popIter = popups.listIterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            val rem = pop.life - dt
            if (rem <= 0f) popIter.remove()
            else popIter.set(pop.copy(y = pop.y - 26f * dt, life = rem))
        }
    }

    private fun spawnImpactSparks(x: Float, y: Float) {
        repeat(5) {
            val ang = Random.nextFloat() * 6.28f
            particles.add(ParticleEntity(x, y, cos(ang) * 90f, sin(ang) * 90f, 4f, Color(0xFFFDE047), 0.25f, 0.25f))
        }
    }

    private fun spawnBloodOrHitParticles(x: Float, y: Float, color: Color) {
        repeat(6) {
            val ang = Random.nextFloat() * 6.28f
            particles.add(ParticleEntity(x, y, cos(ang) * 70f, sin(ang) * 70f, 4.5f, color, 0.35f, 0.35f))
        }
    }

    private fun hitsAnyBuilding(x: Float, y: Float): Boolean {
        return WorldData.buildings.any { b ->
            x >= b.rect.left && x <= b.rect.right && y >= b.rect.top && y <= b.rect.bottom
        }
    }

    private fun resolveBuildingCollision(cx: Float, cy: Float, radius: Float): Pair<Float, Float> {
        var rx = cx
        var ry = cy
        for (b in WorldData.buildings) {
            val rect: Rect = b.rect
            val closestX = rx.coerceIn(rect.left, rect.right)
            val closestY = ry.coerceIn(rect.top, rect.bottom)
            val dx = rx - closestX
            val dy = ry - closestY
            val distSq = dx * dx + dy * dy
            if (distSq < radius * radius) {
                val dist = kotlin.math.sqrt(distSq)
                if (dist > 0.001f) {
                    val push = radius - dist
                    rx += (dx / dist) * push
                    ry += (dy / dist) * push
                } else {
                    ry = rect.top - radius
                }
            }
        }
        return Pair(rx, ry)
    }

    private fun findNearestEnterableVehicle(): VehicleEntity? {
        return vehicles
            .filter { !it.isWrecked && hypot(it.x - playerX, it.y - playerY) < 78f }
            .minByOrNull { hypot(it.x - playerX, it.y - playerY) }
    }

    private fun normalizeAngle(a: Float): Float {
        var angle = a
        while (angle > PI) angle -= (2 * PI).toFloat()
        while (angle < -PI) angle += (2 * PI).toFloat()
        return angle
    }

    fun snapshot(): WorldRenderSnapshot = buildSnapshot()

    private fun buildSnapshot(): WorldRenderSnapshot {
        val nearbyShop = WorldData.shops.firstOrNull {
            hypot(it.x - playerX, it.y - playerY) < 72f
        }?.type

        val nearestVehicleId = if (drivingVehicleId == null) findNearestEnterableVehicle()?.id else null

        return WorldRenderSnapshot(
            frameTick = frameTick,
            worldTimeSec = worldTimeSec,
            activeCharacter = activeCharacter,
            playerX = playerX,
            playerY = playerY,
            playerAngle = playerAngle,
            playerWalkPhase = playerWalkPhase,
            health = health,
            maxHealth = maxHealth,
            armor = armor,
            maxArmor = maxArmor,
            specialEnergy = specialEnergy,
            specialActive = specialActive,
            cash = cash,
            wantedLevel = wantedLevel,
            wantedEvading = wantedLevel > 0 && evadeTimer > 0.05f,
            evadeProgress = evadeTimer,
            bustProgress = bustTimer,
            currentDistrict = WorldData.districtAt(playerX, playerY),
            equippedWeapon = equippedWeapon,
            ammoByWeapon = ammoByWeapon.toMap(),
            unlockedWeapons = unlockedWeapons.toSet(),
            completedMissions = completedMissions.toSet(),
            ownedVehicleColor = ownedVehicleColor,
            drivingVehicleId = drivingVehicleId,
            nearestEnterableVehicleId = nearestVehicleId,
            nearbyShopType = nearbyShop,
            radioStation = radioStation,
            waypointX = waypointX,
            waypointY = waypointY,
            activeMission = activeMission,
            vehicles = vehicles.toList(),
            npcs = npcs.toList(),
            projectiles = projectiles.toList(),
            particles = particles.toList(),
            skidMarks = skidMarks.toList(),
            popups = popups.toList(),
            pickups = pickups.toList(),
            chopperX = chopperX,
            chopperY = chopperY,
            chopperActive = wantedLevel >= 3 && chopperX > 0f,
            outcome = outcome,
            statusBanner = statusBanner,
            totalEliminations = totalEliminations,
            totalArrests = totalArrests,
            highestWantedLevel = highestWantedLevel
        )
    }
}
