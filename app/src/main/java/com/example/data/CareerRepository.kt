package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CareerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<CareerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CareerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeHeistLogs(userId: String): Flow<List<HeistLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val colRef = db.collection("users").document(uid).collection("heistLogs")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HeistLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, rawDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = rawDisplayName.trim().ifBlank { "Los Santos Player" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "activeCharacter" to "DARIUS",
                    "cash" to 5000L,
                    "completedMissions" to emptyList<String>(),
                    "unlockedWeapons" to listOf("FISTS", "PISTOL"),
                    "ownedVehicleColor" to "SUNSET_RED",
                    "totalArrests" to 0L,
                    "totalEliminations" to 0L,
                    "highestWantedLevel" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProgress(
        userId: String,
        activeCharacter: String,
        cash: Long,
        completedMissions: List<String>,
        unlockedWeapons: List<String>,
        ownedVehicleColor: String,
        totalArrests: Long,
        totalEliminations: Long,
        highestWantedLevel: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val validChar = if (activeCharacter in listOf("MARCUS", "DARIUS", "CRAZ")) activeCharacter else "DARIUS"
            val boundedCash = cash.coerceIn(0L, 999_999_999L)
            val boundedMissions = completedMissions.distinct().take(20)
            val boundedWeapons = unlockedWeapons.distinct().take(10)
            val safeColor = ownedVehicleColor.trim().ifBlank { "SUNSET_RED" }.take(20)
            val boundedWanted = highestWantedLevel.coerceIn(0, 5).toLong()

            db.collection("users").document(uid).update(
                mapOf(
                    "activeCharacter" to validChar,
                    "cash" to boundedCash,
                    "completedMissions" to boundedMissions,
                    "unlockedWeapons" to boundedWeapons,
                    "ownedVehicleColor" to safeColor,
                    "totalArrests" to totalArrests.coerceAtLeast(0L),
                    "totalEliminations" to totalEliminations.coerceAtLeast(0L),
                    "highestWantedLevel" to boundedWanted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordHeistCompletion(
        userId: String,
        missionId: String,
        missionTitle: String,
        characterId: String,
        payout: Long,
        rating: String
    ): Result<Unit> {
        val logId = "heist_${System.currentTimeMillis()}"
        val path = "users/$userId/heistLogs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val validChar = if (characterId in listOf("MARCUS", "DARIUS", "CRAZ")) characterId else "DARIUS"
            val validRating = if (rating in listOf("GOLD", "SILVER", "BRONZE")) rating else "GOLD"
            val payload = mapOf(
                "userId" to uid,
                "missionId" to missionId.take(40).ifBlank { "mission" },
                "missionTitle" to missionTitle.take(80).ifBlank { "Heist" },
                "characterId" to validChar,
                "payout" to payout.coerceIn(0L, 50_000_000L),
                "rating" to validRating,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("heistLogs").document(logId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHeistLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/heistLogs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(logId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid log ID" }
            db.collection("users").document(uid)
                .collection("heistLogs").document(logId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
