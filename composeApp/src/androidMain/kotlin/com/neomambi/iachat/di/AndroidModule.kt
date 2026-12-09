// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.neomambi.iachat.data.db.AppDatabase
import com.neomambi.freedom.offlineai.audio.AndroidAudioCapture
import com.neomambi.freedom.offlineai.audio.WavRecorder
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
import com.neomambi.iachat.domain.storage.AttachmentSaver
import com.neomambi.freedom.offlineai.storage.ModelImporter
import com.neomambi.iachat.domain.storage.ModelSharer
import com.neomambi.freedom.offlineai.storage.StorageLocator
import com.neomambi.iachat.analytics.FirebaseAnalyticsService
import com.neomambi.iachat.analytics.FirebaseCrashReporter
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashReporter
import com.neomambi.iachat.domain.analytics.NoOpAnalyticsService
import com.neomambi.iachat.domain.analytics.NoOpCrashReporter
import com.neomambi.iachat.analytics.firebaseConfigured
import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.share.AndroidChatImportSource
import com.neomambi.iachat.share.AndroidChatShareService
import com.neomambi.iachat.share.AndroidIacnmArchive
import com.neomambi.freedom.offlineai.download.AndroidDownloadOrchestrator
import com.neomambi.freedom.offlineai.inference.LiteRtInferenceEngine
import com.neomambi.freedom.offlineai.rag.MediaPipeTextEmbedder
import com.neomambi.iachat.storage.AndroidAttachmentSaver
import com.neomambi.iachat.storage.AndroidFileSharer
import com.neomambi.freedom.offlineai.storage.AndroidStorageLocator
import com.neomambi.freedom.offlineai.storage.SafImporter
import com.neomambi.iachat.data.download.AnalyticsDownloadEvents
import com.neomambi.iachat.data.download.RoomDownloadedModelStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import java.io.File
import org.koin.android.ext.koin.androidContext
import com.neomambi.freedom.offlineai.metrics.MemoryMonitor
import com.neomambi.freedom.offlineai.metrics.AndroidMemoryMonitor
import org.koin.dsl.module

val androidModule = module {
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create(
            produceFile = { androidContext().preferencesDataStoreFile("settings") },
        )
    }

    single<StorageLocator> { AndroidStorageLocator(androidContext()) }
    single<ModelImporter> { SafImporter(androidContext(), get()) }
    single<ModelSharer> { AndroidFileSharer(androidContext()) }

    single<AppDatabase> { roomDatabaseBuilder().build() }
    single<ModelDao> { get<AppDatabase>().modelDao() }
    single<ConversationDao> { get<AppDatabase>().conversationDao() }
    single<MessageDao> { get<AppDatabase>().messageDao() }
    single<DocumentVectorDao> { get<AppDatabase>().documentVectorDao() }
    single<CatalogModelDao> { get<AppDatabase>().catalogModelDao() }
    single<PromptsDao> { get<AppDatabase>().promptsDao() }

    single<CatalogRepository> { CatalogRepositoryImpl(dao = get(), json = get()) }
    single<PromptsRepository> { PromptsRepositoryImpl(dao = get()) }

    single<TextEmbedder> { MediaPipeTextEmbedder(androidContext()) }
    single<VectorRepository> { VectorRepositoryImpl(dao = get(), embedder = get()) }

    single<ModelRepository> {
        ModelRepositoryImpl(
            dao = get(),
            json = get(),
            fileDeleter = { path -> runCatching { File(path).delete() }.getOrDefault(false) },
        )
    }

    single<HttpClient> {
        HttpClient(OkHttp) {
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
        AndroidDownloadOrchestrator(
            context = androidContext(),
            storage = get(),
            store = RoomDownloadedModelStore(dao = get(), json = get()),
            events = AnalyticsDownloadEvents(analytics = get()),
            httpClient = get(),
        )
    }

    single<InferenceEngine> { LiteRtInferenceEngine(androidContext()) }

    single<ChatRepository> {
        ChatRepositoryImpl(
            conversationDao = get(),
            messageDao = get(),
            json = get(),
        )
    }
    single<AttachmentSaver> { AndroidAttachmentSaver(get()) }
    single<com.neomambi.iachat.domain.speech.SpeechSynthesizer> {
        com.neomambi.iachat.speech.AndroidSpeechSynthesizer(androidContext())
    }
    single<com.neomambi.iachat.domain.speech.SpeechRecognizer> {
        com.neomambi.iachat.speech.AndroidSpeechRecognizer(androidContext())
    }

    // Firebase only runs in store builds, where google-services.json was
    // present at build time; builds from the public sources collect nothing.
    single<AnalyticsService> {
        if (firebaseConfigured(androidContext())) FirebaseAnalyticsService(androidContext()) else NoOpAnalyticsService
    }
    single<CrashReporter> {
        if (firebaseConfigured(androidContext())) FirebaseCrashReporter() else NoOpCrashReporter
    }

    single<IacnmArchive> { AndroidIacnmArchive() }
    single<ChatExporter> { ChatExporter(chatRepo = get(), attachmentSaver = get()) }
    single<ChatImporter> {
        ChatImporter(chatRepo = get(), attachmentSaver = get(), json = get(), archive = get())
    }
    single<ChatShareService> {
        AndroidChatShareService(context = androidContext(), json = get(), archive = get())
    }
    single<ChatImportSource> { AndroidChatImportSource(androidContext()) }

    single { WavRecorder(androidContext()) }
    single<AudioCapture> { AndroidAudioCapture(get()) }
    single<MemoryMonitor> { AndroidMemoryMonitor(androidContext()) }
}
