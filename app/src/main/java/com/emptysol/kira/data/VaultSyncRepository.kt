package com.emptysol.kira.data

import android.content.Context
import com.emptysol.kira.R
import com.emptysol.kira.core.OperationType
import com.emptysol.kira.core.handleFirestoreError
import com.emptysol.kira.data.local.KiraDatabase
import com.emptysol.kira.data.local.LocalVaultDao
import com.emptysol.kira.data.local.LocalVaultEntity
import com.emptysol.kira.data.remote.VaultRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

enum class VaultKind { NFC, BLE, WIFI, NOTE }

data class VaultItem(
    val clientKey: String,
    val kind: VaultKind,
    val title: String,
    val subtitle: String,
    val identifier: String,
    val details: String,
    val signalDbm: Int? = null,
    val isSynced: Boolean,
    val updatedAtEpochMs: Long
)

class VaultSyncRepository(
    private val db: FirebaseFirestore,
    private val dao: LocalVaultDao
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        dao = KiraDatabase.getInstance(context.applicationContext).vaultDao()
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeLocalItems(userId: String): Flow<List<VaultItem>> =
        dao.observeVisible(userId).map { list ->
            list.map { entity ->
                VaultItem(
                    clientKey = entity.clientKey,
                    kind = enumValues<VaultKind>().firstOrNull { it.name == entity.kind } ?: VaultKind.NOTE,
                    title = entity.title,
                    subtitle = entity.subtitle,
                    identifier = entity.identifier,
                    details = entity.details,
                    signalDbm = entity.signalDbm,
                    isSynced = entity.syncState == SYNCED,
                    updatedAtEpochMs = entity.updatedAtEpochMs
                )
            }
        }

    fun observePendingCount(userId: String): Flow<Int> = dao.observePendingCount(userId)

    /** Observes remote Firestore changes and merges them into Room offline storage. */
    fun observeAndCacheRemote(userId: String): Flow<Unit> = flow {
        val path = "users/$userId/records"
        emitAll(
            db.collection("users").document(userId).collection("records")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        VaultRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    withContext(Dispatchers.IO) {
                        for (doc in docs) {
                            val key = doc.clientKey.ifBlank { doc.id }
                            if (key.isBlank()) continue
                            val existing = dao.getByKey(key)
                            // Never clobber local pending edits/deletes before they push
                            if (existing != null && existing.syncState != SYNCED) continue
                            val updatedMs = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            val createdMs = doc.createdAt?.toDate()?.time ?: updatedMs
                            dao.upsert(
                                LocalVaultEntity(
                                    clientKey = key,
                                    userId = userId,
                                    kind = doc.kind,
                                    title = doc.title,
                                    subtitle = doc.subtitle,
                                    identifier = doc.identifier,
                                    details = doc.details,
                                    signalDbm = doc.signalDbm?.toInt(),
                                    syncState = SYNCED,
                                    createdAtEpochMs = createdMs,
                                    updatedAtEpochMs = updatedMs
                                )
                            )
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /** Saves immediately to Room offline first, then attempts cloud sync when online. */
    suspend fun saveRecord(
        kind: VaultKind,
        title: String,
        subtitle: String,
        identifier: String,
        details: String,
        signalDbm: Int? = null
    ): Result<String> {
        val cleanTitle = title.trim().take(160).ifBlank { "${kind.name} capture" }
        val cleanSubtitle = subtitle.trim().take(240)
        val cleanId = identifier.trim().take(128)
        val cleanDetails = details.trim().take(2000)
        val cleanSignal = signalDbm?.coerceIn(-150, 20)
        val key = "kira_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val now = System.currentTimeMillis()

        return try {
            val uid = requireUserId()
            withContext(Dispatchers.IO) {
                dao.upsert(
                    LocalVaultEntity(
                        clientKey = key,
                        userId = uid,
                        kind = kind.name,
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        identifier = cleanId,
                        details = cleanDetails,
                        signalDbm = cleanSignal,
                        syncState = PENDING_UPLOAD,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                )
            }
            pushPending(uid)
            Result.success(key)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRecord(clientKey: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            withContext(Dispatchers.IO) {
                val local = dao.getByKey(clientKey) ?: return@withContext
                if (local.syncState == PENDING_UPLOAD) {
                    dao.hardDelete(clientKey)
                } else {
                    dao.updateSyncState(clientKey, PENDING_DELETE)
                }
            }
            pushPending(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Pushes all locally queued offline uploads and deletes to Firestore. */
    suspend fun pushPending(userId: String): Result<Int> {
        val pending = withContext(Dispatchers.IO) { dao.getPendingSync(userId) }
        if (pending.isEmpty()) return Result.success(0)

        var syncedCount = 0
        for (item in pending) {
            val docRef = db.collection("users")
                .document(userId)
                .collection("records")
                .document(item.clientKey)
            try {
                if (item.syncState == PENDING_DELETE) {
                    docRef.delete().await()
                    withContext(Dispatchers.IO) { dao.hardDelete(item.clientKey) }
                    syncedCount++
                } else {
                    val payload = buildMap<String, Any?> {
                        put("userId", userId)
                        put("clientKey", item.clientKey)
                        put("kind", item.kind)
                        put("title", item.title.take(160))
                        put("subtitle", item.subtitle.take(240))
                        put("identifier", item.identifier.take(128))
                        put("details", item.details.take(2000))
                        if (item.signalDbm != null) {
                            put("signalDbm", item.signalDbm.coerceIn(-150, 20))
                        }
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }.filterValues { it != null }

                    val snapshot = docRef.get().await()
                    if (snapshot.exists()) {
                        val updateMap = buildMap<String, Any?> {
                            put("kind", item.kind)
                            put("title", item.title.take(160))
                            put("subtitle", item.subtitle.take(240))
                            put("identifier", item.identifier.take(128))
                            put("details", item.details.take(2000))
                            if (item.signalDbm != null) {
                                put("signalDbm", item.signalDbm.coerceIn(-150, 20))
                            }
                            put("updatedAt", FieldValue.serverTimestamp())
                        }.filterValues { it != null }
                        docRef.update(updateMap).await()
                    } else {
                        docRef.set(payload).await()
                    }
                    withContext(Dispatchers.IO) { dao.updateSyncState(item.clientKey, SYNCED) }
                    syncedCount++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(
                    e,
                    if (item.syncState == PENDING_DELETE) OperationType.DELETE else OperationType.WRITE,
                    docRef.path
                )
            }
        }
        return Result.success(syncedCount)
    }

    companion object {
        const val SYNCED = "SYNCED"
        const val PENDING_UPLOAD = "PENDING_UPLOAD"
        const val PENDING_DELETE = "PENDING_DELETE"
    }
}
