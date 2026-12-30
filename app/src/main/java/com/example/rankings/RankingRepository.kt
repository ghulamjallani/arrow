package com.example.rankings

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RankingRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val allValidTiers = RankTier.entries.map { it.name }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google to access rankings.")

    /**
     * Streams live leaderboard rankings from `/rankings/{userId}` aligned 1:1 with firestore.rules.
     * Supports filtering by a specific [RankTier] or observing all tiers.
     */
    fun observeRankings(filterTier: RankTier? = null): Flow<List<RankingEntry>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = if (filterTier != null) {
            db.collection("rankings")
                .whereEqualTo("rankTier", filterTier.name)
                .limit(100)
        } else {
            db.collection("rankings")
                .whereIn("rankTier", allValidTiers)
                .limit(100)
        }

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RankingEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByRank()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "rankings")
                    }
                    throw error
                }
        )
    }

    /**
     * Creates or partially updates the authenticated player's own ranking entry.
     * Preserves immutable createdAt & userId and omits null optional avatarUrl.
     */
    suspend fun syncPlayerScore(
        displayNameOverride: String? = null,
        highestLevel: Int,
        levelsCompleted: Int,
        totalStars: Int,
        bestTimeSeconds: Int,
        totalTimeSeconds: Int
    ): Result<Unit> {
        var docPath = "rankings/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            docPath = "rankings/$uid"
            val docRef = db.collection("rankings").document(uid)

            val safeName = (displayNameOverride?.takeIf { it.isNotBlank() }
                ?: user?.displayName?.takeIf { it.isNotBlank() }
                ?: "Player")
                .trim()
                .take(40)
                .ifEmpty { "Player" }

            val safeAvatar = user?.photoUrl?.toString()?.take(500)
            val clampedHighest = highestLevel.coerceIn(1, 15_000)
            val clampedCompleted = levelsCompleted.coerceIn(0, 15_000)
            val clampedStars = totalStars.coerceIn(0, 45_000)
            val clampedBestTime = bestTimeSeconds.coerceIn(0, 86_400)
            val clampedTotalTime = totalTimeSeconds.coerceIn(0, 100_000_000)
            val tier = RankTier.compute(clampedStars, clampedCompleted).name

            val existingSnap = docRef.get().await()
            if (!existingSnap.exists()) {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarUrl" to safeAvatar,
                    "highestLevel" to clampedHighest,
                    "levelsCompleted" to clampedCompleted,
                    "totalStars" to clampedStars,
                    "bestTimeSeconds" to clampedBestTime,
                    "totalTimeSeconds" to clampedTotalTime,
                    "rankTier" to tier,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "avatarUrl" to safeAvatar,
                    "highestLevel" to clampedHighest,
                    "levelsCompleted" to clampedCompleted,
                    "totalStars" to clampedStars,
                    "bestTimeSeconds" to clampedBestTime,
                    "totalTimeSeconds" to clampedTotalTime,
                    "rankTier" to tier,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
