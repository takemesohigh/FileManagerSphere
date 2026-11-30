/*
 * Copyright (c)  2023  Juan Nascimento
 * Part of FileManagerSphere - SphereApplication.kt
 * SPDX-License-Identifier: GPL-3.0-or-later
 * More details at: https://www.gnu.org/licenses/
 */

package com.etb.filemanager.data

import android.app.Application
import com.etb.filemanager.data.trash.TrashManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class SphereApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TrashManager.init(this)
        CoroutineScope(Dispatchers.IO).launch { TrashManager.purgeExpired() }
    }
}