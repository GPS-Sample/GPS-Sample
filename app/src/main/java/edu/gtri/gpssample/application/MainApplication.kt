/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.application

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.StrictMode
import androidx.appcompat.app.AppCompatDelegate
import edu.gtri.gpssample.database.models.Field
import edu.gtri.gpssample.database.models.Study
import edu.gtri.gpssample.database.models.User

class MainApplication : Application()
{
    val defaultSubAddress = "9999"
    val defaultSampleIndex = 9999
    val defaultEnumerationAreaName = "9999"
    val defaultEnumerationItemUUID = "999999999999999999999999999999999999"

    var user: User? = null
    var currentFragment = ""
    var currentSubAddress = defaultSubAddress
    var currentSampleIndex = defaultSampleIndex
    var currentEnumerationAreaName = defaultEnumerationAreaName
    var currentEnumerationItemUUID = defaultEnumerationItemUUID

    override fun onCreate()
    {
        super.onCreate()

        instance = this

        if (false)
        {
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectLeakedSqlLiteObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )

            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .penaltyLog()
                    .build()
            )
        }
    }

    companion object
    {
        lateinit var instance: MainApplication

        fun getContext(): Context
        {
            return instance!!.applicationContext
        }
    }
}
