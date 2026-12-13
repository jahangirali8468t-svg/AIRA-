package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationMode
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.PreferredLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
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

class AiraFirestoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user changed; refusing cross-user settings read." }
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureDefaultSettings(userId: String): Result<UserSettings> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (existing.exists()) {
        val parsed = existing.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (parsed != null) return Result.success(parsed)
      }
      val payload = mapOf(
        "userId" to uid,
        "assistantName" to "AIRA",
        "preferredLanguage" to PreferredLanguage.AUTO.name,
        "speechRate" to 1.0,
        "themeMode" to ThemeMode.DARK.name,
        "memoryEnabled" to true,
        "saveHistoryEnabled" to true,
        "notificationsEnabled" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(UserSettings(id = uid, userId = uid))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateSettings(
    userId: String,
    assistantName: String? = null,
    preferredLanguage: PreferredLanguage? = null,
    selectedVoiceName: String? = null,
    speechRate: Double? = null,
    themeMode: ThemeMode? = null,
    memoryEnabled: Boolean? = null,
    saveHistoryEnabled: Boolean? = null,
    notificationsEnabled: Boolean? = null,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid)

      val snapshot = docRef.get().await()
      if (!snapshot.exists()) {
        ensureDefaultSettings(uid).getOrThrow()
      }

      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (assistantName != null) {
        val cleanName = assistantName.trim().take(30)
        require(cleanName.isNotEmpty()) { "Assistant name cannot be blank." }
        updates["assistantName"] = cleanName
      }
      if (preferredLanguage != null) updates["preferredLanguage"] = preferredLanguage.name
      if (selectedVoiceName != null) updates["selectedVoiceName"] = selectedVoiceName.take(160)
      if (speechRate != null) updates["speechRate"] = speechRate.coerceIn(0.5, 2.0)
      if (themeMode != null) updates["themeMode"] = themeMode.name
      if (memoryEnabled != null) updates["memoryEnabled"] = memoryEnabled
      if (saveHistoryEnabled != null) updates["saveHistoryEnabled"] = saveHistoryEnabled
      if (notificationsEnabled != null) updates["notificationsEnabled"] = notificationsEnabled

      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val path = "users/$uid/conversations"
    emitAll(
      db.collection("users").document(uid).collection("conversations")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun createConversation(
    userId: String,
    title: String,
    preview: String,
    mode: ConversationMode = ConversationMode.CHAT,
  ): Result<String> {
    var path = "users/$userId/conversations"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid).collection("conversations").document()
      path = docRef.path
      val safeTitle = title.trim().ifEmpty { "New Conversation" }.take(120)
      val safePreview = preview.trim().take(300)
      val payload = mapOf(
        "userId" to uid,
        "title" to safeTitle,
        "lastMessagePreview" to safePreview,
        "mode" to mode.name,
        "messageCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateConversationSummary(
    userId: String,
    conversationId: String,
    lastMessagePreview: String,
    messageCount: Long,
    title: String? = null,
  ): Result<Unit> {
    val path = "users/$userId/conversations/$conversationId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      require(conversationId.isNotBlank())
      val updates = mutableMapOf<String, Any>(
        "lastMessagePreview" to lastMessagePreview.trim().take(300),
        "messageCount" to messageCount.coerceIn(0L, 10000L),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (title != null && title.isNotBlank()) {
        updates["title"] = title.trim().take(120)
      }
      db.collection("users").document(uid).collection("conversations").document(conversationId)
        .update(updates)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun renameConversation(
    userId: String,
    conversationId: String,
    newTitle: String,
  ): Result<Unit> {
    val path = "users/$userId/conversations/$conversationId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val cleanTitle = newTitle.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
      db.collection("users").document(uid).collection("conversations").document(conversationId)
        .update(
          mapOf(
            "title" to cleanTitle,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
    val path = "users/$userId/conversations/$conversationId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
      val messagesSnap = convRef.collection("messages").get().await()
      if (!messagesSnap.isEmpty) {
        messagesSnap.documents.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc -> batch.delete(doc.reference) }
          batch.commit().await()
        }
      }
      convRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun clearAllConversations(userId: String): Result<Unit> {
    val path = "users/$userId/conversations"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val convs = db.collection("users").document(uid).collection("conversations").get().await()
      for (doc in convs.documents) {
        deleteConversation(uid, doc.id).getOrThrow()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    require(conversationId.isNotBlank())
    val path = "users/$uid/conversations/$conversationId/messages"
    emitAll(
      db.collection("users").document(uid)
        .collection("conversations").document(conversationId)
        .collection("messages")
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun addMessage(
    userId: String,
    conversationId: String,
    role: String,
    text: String,
    hasImage: Boolean = false,
    detectedLanguage: String? = null,
    toolTag: String? = null,
  ): Result<String> {
    var path = "users/$userId/conversations/$conversationId/messages"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      require(conversationId.isNotBlank())
      require(role == "user" || role == "model")
      val msgRef = db.collection("users").document(uid)
        .collection("conversations").document(conversationId)
        .collection("messages").document()
      path = msgRef.path

      val rawPayload = mapOf<String, Any?>(
        "userId" to uid,
        "conversationId" to conversationId,
        "role" to role,
        "text" to text.take(30000),
        "hasImage" to hasImage,
        "detectedLanguage" to detectedLanguage?.take(32)?.takeIf { it.isNotBlank() },
        "toolTag" to toolTag?.take(64)?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
      )
      @Suppress("UNCHECKED_CAST")
      val payload = rawPayload.filterValues { it != null } as Map<String, Any>
      msgRef.set(payload).await()
      Result.success(msgRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val path = "users/$uid/memories"
    emitAll(
      db.collection("users").document(uid).collection("memories")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun addApprovedMemory(
    userId: String,
    content: String,
    category: MemoryCategory,
  ): Result<String> {
    var path = "users/$userId/memories"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val cleanContent = content.trim().take(500)
      require(cleanContent.isNotEmpty()) { "Memory content cannot be empty" }
      val docRef = db.collection("users").document(uid).collection("memories").document()
      path = docRef.path
      val payload = mapOf(
        "userId" to uid,
        "content" to cleanContent,
        "category" to category.name,
        "approved" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMemory(
    userId: String,
    memoryId: String,
    content: String,
    category: MemoryCategory,
  ): Result<Unit> {
    val path = "users/$userId/memories/$memoryId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val cleanContent = content.trim().take(500)
      require(cleanContent.isNotEmpty())
      db.collection("users").document(uid).collection("memories").document(memoryId)
        .update(
          mapOf(
            "content" to cleanContent,
            "category" to category.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
    val path = "users/$userId/memories/$memoryId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      db.collection("users").document(uid).collection("memories").document(memoryId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun clearAllMemories(userId: String): Result<Unit> {
    val path = "users/$userId/memories"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val snap = db.collection("users").document(uid).collection("memories").get().await()
      snap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
