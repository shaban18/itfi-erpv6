package com.example.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.ItfiLocalDatabase
import com.example.data.local.SyncMetadataEntity
import com.example.data.remote.ItfiFirestoreProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * WorkManager-backed offline-first sync engine.
 * - Uses unique operationId idempotency keys in `/sync_operations/{opId}` to prevent duplicate writes.
 * - Detects server version conflicts before overwriting cloud documents.
 * - Marks locally queued financial operations as PENDING_SYNC until cloud confirmation.
 * - Strictly requires authenticated Firebase user before accessing Cloud Firestore.
 */
class ErpSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return Result.success() // Wait until user authenticates; do not fail loop

        val localDb = ItfiLocalDatabase.getInstance(applicationContext)
        val dao = localDb.enterpriseDao()
        val cloudDb = ItfiFirestoreProvider.getDatabase(applicationContext)

        val pending = dao.getRetryableSyncOperations()
        if (pending.isEmpty()) return Result.success()

        var encounteredTransientFailure = false
        for (op in pending) {
            val now = System.currentTimeMillis()
            dao.updateSyncOpState(op.operationId, "IN_FLIGHT", op.retryCount, null, now)
            val docPath = "${op.targetCollection}/${op.entityId}"
            try {
                // Idempotency check
                val opRef = cloudDb.collection("sync_operations").document(op.operationId)
                val existingOp = opRef.get().await()
                if (existingOp.exists()) {
                    dao.updateSyncOpState(op.operationId, "SYNCED", op.retryCount, null, System.currentTimeMillis())
                    continue
                }

                // Conflict detection against cloud serverVersion
                val docRef = cloudDb.collection(op.targetCollection).document(op.entityId)
                val serverSnap = docRef.get().await()
                val serverVersion = serverSnap.getLong("serverVersion") ?: 0L
                if (serverSnap.exists() && op.baseServerVersion > 0L && serverVersion > op.baseServerVersion) {
                    dao.updateSyncOpState(
                        op.operationId,
                        "CONFLICT",
                        op.retryCount + 1,
                        "Cloud version ($serverVersion) is newer than local base (${op.baseServerVersion}).",
                        System.currentTimeMillis(),
                    )
                    dao.upsertSyncMetadata(
                        SyncMetadataEntity(
                            entityKey = "${op.entityType}:${op.entityId}",
                            entityType = op.entityType,
                            entityId = op.entityId,
                            syncStatus = "CONFLICT",
                            serverVersion = serverVersion,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            pendingOpId = op.operationId,
                            conflictSummary = "Server version $serverVersion differs from local base ${op.baseServerVersion}",
                        ),
                    )
                    continue
                }

                val json = JSONObject(op.payloadJson)
                val payload = mutableMapOf<String, Any>()
                json.keys().forEach { key ->
                    val v = json.get(key)
                    if (v != JSONObject.NULL) payload[key] = v
                }
                payload["serverVersion"] = serverVersion + 1L
                payload["updatedAt"] = FieldValue.serverTimestamp()
                if (!serverSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                }
                if (op.operation == "PAYMENT") {
                    payload["recordedByUid"] = payload["recordedByUid"] ?: currentUser.uid
                    payload["verificationStatus"] = "PENDING_VERIFICATION"
                }

                val batch = cloudDb.batch()
                batch.set(docRef, payload, SetOptions.merge())
                batch.set(
                    opRef,
                    mapOf(
                        "operationId" to op.operationId,
                        "entityType" to op.entityType,
                        "entityId" to op.entityId,
                        "operation" to op.operation,
                        "actorUid" to currentUser.uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()

                val doneMs = System.currentTimeMillis()
                dao.updateSyncOpState(op.operationId, "SYNCED", op.retryCount, null, doneMs)
                dao.upsertSyncMetadata(
                    SyncMetadataEntity(
                        entityKey = "${op.entityType}:${op.entityId}",
                        entityType = op.entityType,
                        entityId = op.entityId,
                        syncStatus = "SYNCED",
                        serverVersion = serverVersion + 1L,
                        lastSyncedAtMs = doneMs,
                        pendingOpId = null,
                        conflictSummary = null,
                    ),
                )
            } catch (e: Exception) {
                Log.w("ErpSyncWorker", "Sync failed for ${op.operationId}: ${e.message}")
                handleFirestoreError(e, OperationType.WRITE, docPath)
                dao.updateSyncOpState(
                    op.operationId,
                    "FAILED",
                    op.retryCount + 1,
                    e.localizedMessage ?: "Sync error",
                    System.currentTimeMillis(),
                )
                encounteredTransientFailure = true
            }
        }
        return if (encounteredTransientFailure && runAttemptCount < 4) Result.retry() else Result.success()
    }
}

object ErpSyncScheduler {
    private const val UNIQUE_ONE_TIME = "itfi_erp_sync_now"
    private const val UNIQUE_PERIODIC = "itfi_erp_sync_periodic"

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enqueueImmediateSync(context: Context) {
        val req = OneTimeWorkRequestBuilder<ErpSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_ONE_TIME, ExistingWorkPolicy.KEEP, req)
    }

    fun schedulePeriodicSync(context: Context) {
        val req = PeriodicWorkRequestBuilder<ErpSyncWorker>(30, TimeUnit.MINUTES)
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
