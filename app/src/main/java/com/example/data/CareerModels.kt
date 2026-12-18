package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CareerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val activeCharacter: String = "DARIUS",
    val cash: Long = 5000L,
    val completedMissions: List<String> = emptyList(),
    val unlockedWeapons: List<String> = listOf("FISTS", "PISTOL"),
    val ownedVehicleColor: String = "SUNSET_RED",
    val totalArrests: Long = 0L,
    val totalEliminations: Long = 0L,
    val highestWantedLevel: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HeistLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missionId: String = "",
    val missionTitle: String = "",
    val characterId: String = "DARIUS",
    val payout: Long = 0L,
    val rating: String = "GOLD",
    @ServerTimestamp val createdAt: Timestamp? = null
)
