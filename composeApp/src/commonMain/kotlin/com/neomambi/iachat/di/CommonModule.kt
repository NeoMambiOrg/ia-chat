// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.di

import com.neomambi.iachat.data.prefs.SettingsRepositoryImpl
import com.neomambi.iachat.data.remote.AssetCatalogProvider
import com.neomambi.iachat.data.remote.BundledPromptsAsset
import com.neomambi.iachat.data.remote.LocalCatalogProvider
import com.neomambi.iachat.data.remote.ManifestApi
import com.neomambi.iachat.data.remote.PromptsProvider
import com.neomambi.iachat.data.remote.RemoteCatalogApi
import com.neomambi.iachat.data.remote.ReportApi
import com.neomambi.iachat.domain.catalog.CatalogBootstrap
import com.neomambi.iachat.domain.repo.SettingsRepository
import com.neomambi.iachat.domain.share.PendingChatImports
import com.neomambi.iachat.ui.catalog.ModelCatalogViewModel
import com.neomambi.iachat.ui.chat.ChatViewModel
import com.neomambi.iachat.ui.models.ModelConfigViewModel
import com.neomambi.iachat.ui.models.ModelsViewModel
import com.neomambi.iachat.ui.settings.SettingsViewModel
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val commonModule = module {
    single<Json> { Json { ignoreUnknownKeys = true; encodeDefaults = true } }

    singleOf(::SettingsRepositoryImpl) bind SettingsRepository::class
    singleOf(::ManifestApi)
    singleOf(::AssetCatalogProvider) bind LocalCatalogProvider::class
    singleOf(::RemoteCatalogApi)
    singleOf(::ReportApi)
    singleOf(::BundledPromptsAsset)
    singleOf(::PromptsProvider)
    singleOf(::CatalogBootstrap)
    single<PendingChatImports> { PendingChatImports() }

    viewModelOf(::SettingsViewModel)
    viewModelOf(::ModelsViewModel)
    viewModelOf(::ChatViewModel)
    viewModelOf(::ModelCatalogViewModel)
    viewModelOf(::ModelConfigViewModel)
}
