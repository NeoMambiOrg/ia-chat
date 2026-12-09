// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.repo

import com.neomambi.iachat.data.db.dao.ConversationDao
import com.neomambi.iachat.data.db.dao.MessageDao
import com.neomambi.iachat.data.db.entities.ConversationEntity
import com.neomambi.iachat.data.db.entities.MessageEntity
import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.model.MessageRole
import com.neomambi.iachat.domain.model.MessageStats
import com.neomambi.iachat.domain.repo.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ChatRepositoryImpl(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val json: Json,
) : ChatRepository {

    override fun observeRecentConversations(): Flow<List<Conversation>> =
        conversationDao.observeRecent().map { rows -> rows.map { it.toDomain() } }

    override fun observeConversationList(): Flow<List<Conversation>> =
        conversationDao.observeWithMessages().map { rows -> rows.map { it.toDomain() } }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeByConversation(conversationId).map { rows -> rows.map { it.toDomain(json) } }

    override suspend fun getConversation(id: String): Conversation? =
        conversationDao.getById(id)?.toDomain()

    override suspend fun createConversation(modelId: String?, title: String): Conversation {
        val now = nowMs()
        val convo = Conversation(
            id = "c_${Random.nextLong().toString(16)}",
            title = title.ifBlank { "Nueva conversación" },
            modelId = modelId,
            createdAt = now,
            updatedAt = now,
        )
        conversationDao.upsert(convo.toEntity())
        return convo
    }

    override suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    override suspend fun renameConversation(id: String, title: String) {
        conversationDao.updateTitle(id, title, nowMs())
    }

    override suspend fun setConversationModel(id: String, modelId: String?) {
        val existing = conversationDao.getById(id) ?: return
        conversationDao.upsert(existing.copy(modelId = modelId, updatedAt = nowMs()))
    }

    override suspend fun insertMessage(message: ChatMessage) {
        messageDao.insert(message.toEntity(json))
        conversationDao.touch(message.conversationId, nowMs())
    }

    override suspend fun updateMessage(id: String, content: String, isPartial: Boolean, errorMessage: String?) {
        messageDao.update(id, content, isPartial, errorMessage)
    }

    override suspend fun updateMessageWithStats(
        id: String,
        content: String,
        isPartial: Boolean,
        errorMessage: String?,
        stats: MessageStats?,
    ) {
        messageDao.updateWithStats(
            id = id,
            content = content,
            isPartial = isPartial,
            errorMessage = errorMessage,
            statsJson = stats?.let { json.encodeToString(it) },
        )
    }

    override suspend fun updateMessageVariants(
        id: String,
        content: String,
        variants: List<String>,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
    ) {
        val variantsJson = if (variants.size > 1) json.encodeToString<List<String>>(variants) else null
        messageDao.updateWithVariants(
            id = id,
            content = content,
            variantsJson = variantsJson,
            selectedIndex = if (variants.isEmpty()) 0 else selectedIndex.coerceIn(0, variants.lastIndex),
            isPartial = isPartial,
            errorMessage = errorMessage,
        )
    }

    override suspend fun updateMessageVariantsWithStats(
        id: String,
        content: String,
        variants: List<String>,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
        stats: MessageStats?,
    ) {
        val variantsJson = if (variants.size > 1) json.encodeToString<List<String>>(variants) else null
        messageDao.updateWithVariantsAndStats(
            id = id,
            content = content,
            variantsJson = variantsJson,
            selectedIndex = if (variants.isEmpty()) 0 else selectedIndex.coerceIn(0, variants.lastIndex),
            isPartial = isPartial,
            errorMessage = errorMessage,
            statsJson = stats?.let { json.encodeToString(it) },
        )
    }

    override suspend fun finalizeAbandonedMessages(): Int = messageDao.finalizeAllPartial()

    override suspend fun deleteAfter(conversationId: String, messageId: String) {
        messageDao.deleteAfter(conversationId, messageId)
    }

    override suspend fun deleteMessage(id: String) {
        messageDao.deleteById(id)
    }

    override suspend fun getLastMessages(conversationId: String, limit: Int): List<ChatMessage> =
        messageDao.lastN(conversationId, limit).map { it.toDomain(json) }.reversed()

    override suspend fun touchConversation(id: String) {
        conversationDao.touch(id, nowMs())
    }

    @OptIn(ExperimentalTime::class)
    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}

private fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    title = title,
    modelId = modelId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun Conversation.toEntity(): ConversationEntity = ConversationEntity(
    id = id,
    title = title,
    modelId = modelId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun MessageEntity.toDomain(json: Json): ChatMessage = ChatMessage(
    id = id,
    conversationId = conversationId,
    role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.SYSTEM),
    content = content,
    attachments = attachmentsJson?.let { runCatching { json.decodeFromString<List<MediaAttachment>>(it) }.getOrDefault(emptyList()) }
        ?: emptyList(),
    isPartial = isPartial,
    errorMessage = errorMessage,
    variants = variantsJson?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList()) }
        ?: emptyList(),
    selectedVariantIndex = selectedVariantIndex,
    createdAt = createdAt,
    stats = statsJson?.let { runCatching { json.decodeFromString<MessageStats>(it) }.getOrNull() },
)

private fun ChatMessage.toEntity(json: Json): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    role = role.name,
    content = content,
    isPartial = isPartial,
    errorMessage = errorMessage,
    attachmentsJson = if (attachments.isEmpty()) null else json.encodeToString(attachments),
    variantsJson = if (variants.size > 1) json.encodeToString<List<String>>(variants) else null,
    selectedVariantIndex = selectedVariantIndex,
    createdAt = createdAt,
    statsJson = stats?.let { json.encodeToString(it) },
)
