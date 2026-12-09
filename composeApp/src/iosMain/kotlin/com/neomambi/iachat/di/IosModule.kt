// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.di

import com.neomambi.iachat.data.download.AnalyticsDownloadEvents
import com.neomambi.iachat.data.download.RoomDownloadedModelStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.neomambi.iachat.analytics.IosAnalyticsService
import com.neomambi.iachat.analytics.IosCrashReporter
import com.neomambi.iachat.analytics.NativeAnalyticsBridge
import com.neomambi.freedom.offlineai.audio.IosAudioCapture
import com.neomambi.iachat.data.db.AppDatabase
import com.neomambi.iachat.data.db.dao.CatalogModelDao
import com.neomambi.iachat.data.db.dao.ConversationDao
import com.neomambi.iachat.data.db.dao.DocumentVectorDao
import com.neomambi.iachat.data.db.dao.MessageDao
import com.neomambi.iachat.data.db.dao.ModelDao
import com.neomambi.iachat.data.db.dao.PromptsDao
import com.neomambi.iachat.data.db.roomDatabaseBuilder
import com.neomambi.iachat.data.repo.CatalogRepositoryImpl
import com.neomambi.iachat.data.repo.ChatRepositoryImpl
import com.neomambi.iachat.data.repo.ModelRepositoryImpl
import com.neomambi.iachat.data.repo.PromptsRepositoryImpl
import com.neomambi.iachat.data.repo.VectorRepositoryImpl
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashReporter
import com.neomambi.freedom.offlineai.audio.AudioCapture
import com.neomambi.freedom.offlineai.download.DownloadOrchestrator
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.freedom.offlineai.rag.TextEmbedder
import com.neomambi.iachat.domain.repo.CatalogRepository
import com.neomambi.iachat.domain.repo.ChatRepository
import com.neomambi.iachat.domain.repo.ModelRepository
import com.neomambi.iachat.domain.repo.PromptsRepository
import com.neomambi.iachat.domain.repo.VectorRepository
import com.neomambi.iachat.domain.share.ChatExporter
import com.neomambi.iachat.domain.share.ChatImportSource
import com.neomambi.iachat.domain.share.ChatImporter
import com.neomambi.iachat.domain.share.ChatShareService
import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.domain.storage.AttachmentSaver
import com.neomambi.freedom.offlineai.storage.ModelImporter
import com.neomambi.iachat.domain.storage.ModelSharer
import com.neomambi.freedom.offlineai.storage.StorageLocator
import com.neomambi.freedom.offlineai.download.IosDownloadOrchestrator
import com.neomambi.freedom.offlineai.download.NativeDownloadBridge
import com.neomambi.freedom.offlineai.inference.IosInferenceEngine
import com.neomambi.freedom.offlineai.inference.NativeLlmBridge
import com.neomambi.freedom.offlineai.platform.IosFiles
import com.neomambi.freedom.offlineai.rag.NaturalLanguageTextEmbedder
import com.neomambi.iachat.share.IosChatImportSource
import com.neomambi.iachat.share.IosChatShareService
import com.neomambi.iachat.share.IosIacnmArchive
import com.neomambi.iachat.storage.IosAttachmentSaver
import com.neomambi.iachat.storage.IosFileSharer
import com.neomambi.freedom.offlineai.storage.IosModelImporter
import com.neomambi.freedom.offlineai.storage.IosStorageLocator
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import okio.Path.Companion.toPath
import com.neomambi.freedom.offlineai.metrics.MemoryMonitor
import com.neomambi.freedom.offlineai.metrics.IosMemoryMonitor
import org.koin.dsl.module

fun iosModule(
    llmBridge: NativeLlmBridge,
    downloadBridge: NativeDownloadBridge,
    analyticsBridge: NativeAnalyticsBridge,
) = module {
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { "${IosFiles.appSupportDir}/settings.preferences_pb".toPath() },
        )
    }

    single<StorageLocator> { IosStorageLocator() }
    single<ModelImporter> { IosModelImporter(get()) }
    single<ModelSharer> { IosFileSharer() }

    single<AppDatabase> { roomDatabaseBuilder().build() }
    single<ModelDao> { get<AppDatabase>().modelDao() }
    single<ConversationDao> { get<AppDatabase>().conversationDao() }
    single<MessageDao> { get<AppDatabase>().messageDao() }
    single<DocumentVectorDao> { get<AppDatabase>().documentVectorDao() }
    single<CatalogModelDao> { get<AppDatabase>().catalogModelDao() }
    single<PromptsDao> { get<AppDatabase>().promptsDao() }

    single<CatalogRepository> { CatalogRepositoryImpl(dao = get(), json = get()) }
    single<PromptsRepository> { PromptsRepositoryImpl(dao = get()) }

    single<TextEmbedder> { NaturalLanguageTextEmbedder() }
    single<VectorRepository> { VectorRepositoryImpl(dao = get(), embedder = get()) }

    single<ModelRepository> {
        ModelRepositoryImpl(
            dao = get(),
            json = get(),
            fileDeleter = { path -> IosFiles.delete(path) },
        )
    }

    single<HttpClient> {
        HttpClient(Darwin) {
            install(ContentNegotiation) {
                json(get())
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 60_000
            }
            install(Logging) {
                level = LogLevel.INFO
            }
        }
    }

    single<DownloadOrchestrator> {
        IosDownloadOrchestrator(
            bridge = downloadBridge,
            storage = get(),
            store = RoomDownloadedModelStore(dao = get(), json = get()),
            events = AnalyticsDownloadEvents(analytics = get()),
        )
    }

    single<InferenceEngine> { IosInferenceEngine(llmBridge) }

    single<ChatRepository> {
        ChatRepositoryImpl(
            conversationDao = get(),
            messageDao = get(),
            json = get(),
        )
    }
    single<AttachmentSaver> { IosAttachmentSaver(get()) }
    single<com.neomambi.iachat.domain.speech.SpeechSynthesizer> { com.neomambi.iachat.speech.IosSpeechSynthesizer() }
    single<com.neomambi.iachat.domain.speech.SpeechRecognizer> { com.neomambi.iachat.speech.IosSpeechRecognizer() }

    single<AnalyticsService> { IosAnalyticsService(analyticsBridge) }
    single<CrashReporter> { IosCrashReporter(analyticsBridge) }

    single<IacnmArchive> { IosIacnmArchive() }
    single<ChatExporter> { ChatExporter(chatRepo = get(), attachmentSaver = get()) }
    single<ChatImporter> {
        ChatImporter(chatRepo = get(), attachmentSaver = get(), json = get(), archive = get())
    }
    single<ChatShareService> { IosChatShareService(json = get(), archive = get()) }
    single<ChatImportSource> { IosChatImportSource() }

    single<AudioCapture> { IosAudioCapture() }
    single<MemoryMonitor> { IosMemoryMonitor() }
}
