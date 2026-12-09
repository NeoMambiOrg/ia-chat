// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.neomambi.iachat.data.db.dao.CatalogModelDao
import com.neomambi.iachat.data.db.dao.ConversationDao
import com.neomambi.iachat.data.db.dao.DocumentVectorDao
import com.neomambi.iachat.data.db.dao.MessageDao
import com.neomambi.iachat.data.db.dao.ModelDao
import com.neomambi.iachat.data.db.dao.PromptsDao
import com.neomambi.iachat.data.db.entities.CatalogModelEntity
import com.neomambi.iachat.data.db.entities.ConversationEntity
import com.neomambi.iachat.data.db.entities.DocumentChunkEntity
import com.neomambi.iachat.data.db.entities.DocumentVectorEntity
import com.neomambi.iachat.data.db.entities.MessageEntity
import com.neomambi.iachat.data.db.entities.ModelEntity
import com.neomambi.iachat.data.db.entities.PromptsEntity

@Database(
    entities = [
        ModelEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        DocumentVectorEntity::class,
        DocumentChunkEntity::class,
        CatalogModelEntity::class,
        PromptsEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun modelDao(): ModelDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun documentVectorDao(): DocumentVectorDao
    abstract fun catalogModelDao(): CatalogModelDao
    abstract fun promptsDao(): PromptsDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
