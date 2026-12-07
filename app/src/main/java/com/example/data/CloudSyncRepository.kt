package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.model.RovProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val heroName: String = "",
    val role: String = "MARKSMAN",
    val activeProfile: Boolean = false,
    val payloadJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileName: String = "",
    val heroName: String = "",
    val avgFps: Int = 120,
    val peakCpuTempC: Double = 40.0,
    val peakGpuTempC: Double = 38.0,
    val avgPingMs: Int = 18,
    val triggerPressCount: Int = 0,
    val durationSec: Int = 60,
    val readinessScore: Int = 90,
    @ServerTimestamp val createdAt: Timestamp? = null
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before syncing to cloud.")
    }

    fun observeCloudProfiles(uid: String): Flow<List<CloudProfile>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/cloud_profiles"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("cloud_profiles")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncProfileToCloud(profile: RovProfile, payloadJson: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = profile.name.trim().ifBlank { "Custom ROV Setup" }.take(80)
            val cleanHero = profile.heroName.trim().ifBlank { "Custom Hero" }.take(80)
            val cleanJson = payloadJson.take(16000).ifBlank { "{}" }
            val docId = "local_${profile.id.coerceAtLeast(1L)}"
            val docRef = db.collection("users")
                .document(uid)
                .collection("cloud_profiles")
                .document(docId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "heroName" to cleanHero,
                        "role" to profile.role.name,
                        "activeProfile" to profile.isActive,
                        "payloadJson" to cleanJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "heroName" to cleanHero,
                    "role" to profile.role.name,
                    "activeProfile" to profile.isActive,
                    "payloadJson" to cleanJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudProfile(profileId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_profiles/$profileId"
        return try {
            val uid = requireUserId()
            require(profileId.isNotBlank()) { "Cloud profile ID must not be blank" }
            val docRef = db.collection("users")
                .document(uid)
                .collection("cloud_profiles")
                .document(profileId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMatchSessions(uid: String): Flow<List<MatchSession>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/match_sessions"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("match_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordMatchSession(
        profileName: String,
        heroName: String,
        avgFps: Int,
        peakCpuTempC: Double,
        peakGpuTempC: Double,
        avgPingMs: Int,
        triggerPressCount: Int,
        durationSec: Int,
        readinessScore: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/match_sessions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("match_sessions")
                .document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "profileName" to profileName.trim().ifBlank { "ROV Session" }.take(80),
                "heroName" to heroName.trim().ifBlank { "Custom Hero" }.take(80),
                "avgFps" to avgFps.coerceIn(1, 240),
                "peakCpuTempC" to peakCpuTempC.coerceIn(15.0, 95.0),
                "peakGpuTempC" to peakGpuTempC.coerceIn(15.0, 95.0),
                "avgPingMs" to avgPingMs.coerceIn(0, 2000),
                "triggerPressCount" to triggerPressCount.coerceIn(0, 50000),
                "durationSec" to durationSec.coerceIn(1, 14400),
                "readinessScore" to readinessScore.coerceIn(0, 100),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
