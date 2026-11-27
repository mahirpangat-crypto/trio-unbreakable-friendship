package com.example.data

import android.content.Context
import com.example.R
import com.example.model.MemberInbox
import com.example.model.RecipientOption
import com.example.model.ReportReason
import com.example.model.SecretMessage
import com.example.model.TrioMember
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class TrioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeMyClaimedInboxes(userId: String): Flow<List<MemberInbox>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = COLLECTION_MEMBER_INBOXES
        emitAll(
            db.collection(COLLECTION_MEMBER_INBOXES)
                .whereEqualTo("ownerUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemberInbox::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    fun observeIncomingMessages(userId: String): Flow<List<SecretMessage>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = COLLECTION_SECRET_MESSAGES
        emitAll(
            db.collection(COLLECTION_SECRET_MESSAGES)
                .whereArrayContains("recipientOwnerUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SecretMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filterNot { it.isDeletedBy(userId) || it.isReportedBy(userId) }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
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

    suspend fun fetchAllMemberInboxSlots(): Result<Map<String, MemberInbox?>> {
        return try {
            requireUserId()
            val resultMap = mutableMapOf<String, MemberInbox?>()
            for (member in TrioMember.entries) {
                val docRef = db.collection(COLLECTION_MEMBER_INBOXES).document(member.id)
                val snap = docRef.get().await()
                resultMap[member.id] = if (snap.exists()) {
                    snap.toObject(
                        MemberInbox::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            Result.success(resultMap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, COLLECTION_MEMBER_INBOXES)
            Result.failure(e)
        }
    }

    suspend fun claimMemberInbox(
        member: TrioMember,
        ownerDisplayName: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_MEMBER_INBOXES/${member.id}"
        return try {
            val uid = requireUserId()
            val cleanName = ownerDisplayName.trim().ifEmpty { member.displayName }.take(60)
            val docRef = db.collection(COLLECTION_MEMBER_INBOXES).document(member.id)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val currentOwner = existingSnap.getString("ownerUid")
                if (currentOwner == uid) {
                    docRef.update(
                        mapOf(
                            "ownerDisplayName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    throw IllegalStateException("${member.displayName}'s inbox is already protected by its owner.")
                }
            } else {
                val payload = mapOf(
                    "memberId" to member.id,
                    "displayName" to member.displayName,
                    "ownerUid" to uid,
                    "ownerDisplayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            // Also resolve any pending messages sent by this user to this member
            syncPendingSentMessages(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun releaseMemberInbox(member: TrioMember): Result<Unit> {
        val docPath = "$COLLECTION_MEMBER_INBOXES/${member.id}"
        return try {
            requireUserId()
            db.collection(COLLECTION_MEMBER_INBOXES).document(member.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendSecretMessage(
        recipient: RecipientOption,
        body: String,
        anonymous: Boolean,
        senderName: String,
        moodTag: String?,
    ): Result<Unit> {
        var docPath = COLLECTION_SECRET_MESSAGES
        return try {
            val uid = requireUserId()
            val trimmedBody = body.trim()
            require(trimmedBody.isNotEmpty() && trimmedBody.length <= MAX_BODY_LENGTH) {
                "Message must be between 1 and $MAX_BODY_LENGTH characters."
            }
            val displaySender = if (anonymous) {
                "Anonymous"
            } else {
                senderName.trim().ifEmpty { "A TRIO Friend" }.take(60)
            }
            val cleanMoodTag = moodTag?.trim()?.take(16)?.takeIf { it.isNotEmpty() }

            val targetMembers = when (recipient) {
                RecipientOption.MAHIR -> listOf(TrioMember.MAHIR)
                RecipientOption.SHISNA -> listOf(TrioMember.SHISNA)
                RecipientOption.FIDHA -> listOf(TrioMember.FIDHA)
                RecipientOption.EVERYONE -> TrioMember.entries
            }

            val ownerUids = linkedSetOf<String>()
            val pendingTargets = mutableListOf<String>()
            for (member in targetMembers) {
                val snap = db.collection(COLLECTION_MEMBER_INBOXES).document(member.id).get().await()
                val ownerUid = snap.getString("ownerUid")?.takeIf { it.isNotBlank() }
                if (ownerUid != null) {
                    ownerUids.add(ownerUid)
                } else {
                    pendingTargets.add(member.id)
                }
            }

            val docRef = db.collection(COLLECTION_SECRET_MESSAGES).document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "senderUid" to uid,
                "senderDisplayName" to displaySender,
                "anonymous" to anonymous,
                "recipientId" to recipient.id,
                "body" to trimmedBody,
                "moodTag" to cleanMoodTag,
                "recipientOwnerUids" to ownerUids.toList(),
                "pendingTargetIds" to pendingTargets.toList(),
                "readByUids" to emptyList<String>(),
                "deletedByUids" to emptyList<String>(),
                "reportedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPendingSentMessages(userId: String): Result<Int> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val sentDocs = db.collection(COLLECTION_SECRET_MESSAGES)
                .whereEqualTo("senderUid", uid)
                .get()
                .await()
                .toObjects(
                    SecretMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                .filter { it.pendingTargetIds.isNotEmpty() }

            if (sentDocs.isEmpty()) return Result.success(0)

            val slots = fetchAllMemberInboxSlots().getOrElse { emptyMap() }
            var updatedCount = 0
            for (msg in sentDocs) {
                val nextOwners = msg.recipientOwnerUids.toMutableSet()
                val remainingPending = mutableListOf<String>()
                var changed = false
                for (targetId in msg.pendingTargetIds) {
                    val ownerUid = slots[targetId]?.ownerUid?.takeIf { it.isNotBlank() }
                    if (ownerUid != null) {
                        nextOwners.add(ownerUid)
                        changed = true
                    } else {
                        remainingPending.add(targetId)
                    }
                }
                if (changed) {
                    db.collection(COLLECTION_SECRET_MESSAGES).document(msg.id)
                        .update(
                            mapOf(
                                "recipientOwnerUids" to nextOwners.toList(),
                                "pendingTargetIds" to remainingPending.toList(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        .await()
                    updatedCount++
                }
            }
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, COLLECTION_SECRET_MESSAGES)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(message: SecretMessage, markAsRead: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_SECRET_MESSAGES/${message.id}"
        return try {
            val uid = requireUserId()
            require(message.id.isNotBlank()) { "Message ID cannot be blank" }
            val nextReadBy = if (markAsRead) {
                (message.readByUids + uid).distinct()
            } else {
                message.readByUids.filterNot { it == uid }
            }
            db.collection(COLLECTION_SECRET_MESSAGES).document(message.id)
                .update(
                    mapOf(
                        "readByUids" to nextReadBy,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageFromInbox(message: SecretMessage): Result<Unit> {
        val docPath = "$COLLECTION_SECRET_MESSAGES/${message.id}"
        return try {
            val uid = requireUserId()
            require(message.id.isNotBlank()) { "Message ID cannot be blank" }
            val docRef = db.collection(COLLECTION_SECRET_MESSAGES).document(message.id)
            if (message.recipientId != RecipientOption.EVERYONE.id) {
                docRef.delete().await()
            } else {
                val nextDeletedBy = (message.deletedByUids + uid).distinct()
                docRef.update(
                    mapOf(
                        "deletedByUids" to nextDeletedBy,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportMessage(
        message: SecretMessage,
        reason: ReportReason,
        details: String?,
    ): Result<Unit> {
        var reportPath = COLLECTION_MESSAGE_REPORTS
        return try {
            val uid = requireUserId()
            require(message.id.isNotBlank()) { "Message ID cannot be blank" }
            val cleanDetails = details?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val reportRef = db.collection(COLLECTION_MESSAGE_REPORTS).document()
            reportPath = reportRef.path
            val reportPayload = mutableMapOf<String, Any?>(
                "messageId" to message.id,
                "reporterUid" to uid,
                "recipientId" to message.recipientId,
                "reason" to reason.id,
                "details" to cleanDetails,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            reportRef.set(reportPayload).await()

            val nextReportedBy = (message.reportedByUids + uid).distinct()
            db.collection(COLLECTION_SECRET_MESSAGES).document(message.id)
                .update(
                    mapOf(
                        "reportedByUids" to nextReportedBy,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reportPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_MEMBER_INBOXES = "member_inboxes"
        const val COLLECTION_SECRET_MESSAGES = "secret_messages"
        const val COLLECTION_MESSAGE_REPORTS = "message_reports"
        const val MAX_BODY_LENGTH = 500
    }
}
