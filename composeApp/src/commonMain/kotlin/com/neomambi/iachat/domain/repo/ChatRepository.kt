// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.iachat.domain.model.MessageStats
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeRecentConversations(): Flow<List<Conversation>>

    /** Para la lista de conversaciones: sólo las que tienen mensajes. */
    fun observeConversationList(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>

    suspend fun getConversation(id: String): Conversation?
    suspend fun createConversation(modelId: String?, title: String): Conversation
    suspend fun deleteConversation(id: String)
    suspend fun renameConversation(id: String, title: String)
    suspend fun setConversationModel(id: String, modelId: String?)

    suspend fun insertMessage(message: ChatMessage)
    suspend fun updateMessage(id: String, content: String, isPartial: Boolean, errorMessage: String?)
    suspend fun updateMessageWithStats(
        id: String,
        content: String,
        isPartial: Boolean,
        errorMessage: String?,
        stats: MessageStats?,
    )
    suspend fun updateMessageVariants(
        id: String,
        content: String,
        variants: List<String>,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
    )
    suspend fun updateMessageVariantsWithStats(
        id: String,
        content: String,
        variants: List<String>,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
        stats: MessageStats?,
    )
    suspend fun deleteAfter(conversationId: String, messageId: String)
    suspend fun deleteMessage(id: String)
    suspend fun getLastMessages(conversationId: String, limit: Int): List<ChatMessage>
    suspend fun touchConversation(id: String)
    /** One-shot at app start: any message left as `isPartial=true` becomes finalized. */
    suspend fun finalizeAbandonedMessages(): Int
}
