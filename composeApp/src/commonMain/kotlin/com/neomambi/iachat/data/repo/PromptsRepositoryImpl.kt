// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.repo

import com.neomambi.iachat.data.db.dao.PromptsDao
import com.neomambi.iachat.data.db.entities.PromptsEntity
import com.neomambi.iachat.domain.repo.ActivePrompts
import com.neomambi.iachat.domain.repo.PromptsRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class PromptsRepositoryImpl(
    private val dao: PromptsDao,
) : PromptsRepository {

    override suspend fun get(): ActivePrompts {
        val row = dao.get()
        return ActivePrompts(
            system = row?.systemPrompt.orEmpty(),
            repeat = row?.repeatPrompt.orEmpty(),
        )
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun replace(system: String, repeat: String) {
        dao.upsert(
            PromptsEntity(
                systemPrompt = system,
                repeatPrompt = repeat,
                updatedAt = Clock.System.now().toEpochMilliseconds(),
            )
        )
    }
}
