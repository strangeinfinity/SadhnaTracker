package com.sadhna.tracker

import android.app.Application
import com.sadhna.tracker.data.local.SadhnaDatabase
import com.sadhna.tracker.data.local.ThemePreferences
import com.sadhna.tracker.data.repository.SadhnaRepository

class SadhnaApplication : Application() {
    val database: SadhnaDatabase by lazy { SadhnaDatabase.getInstance(this) }
    val repository: SadhnaRepository by lazy { SadhnaRepository(database.sadhnaDao()) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
