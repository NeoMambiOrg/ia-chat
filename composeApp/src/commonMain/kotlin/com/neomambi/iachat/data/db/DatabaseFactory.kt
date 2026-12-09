// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import androidx.room.RoomDatabase

expect fun roomDatabaseBuilder(): RoomDatabase.Builder<AppDatabase>
