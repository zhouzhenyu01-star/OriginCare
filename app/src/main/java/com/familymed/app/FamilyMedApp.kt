package com.familymed.app

import android.app.Application
import com.familymed.app.data.AppDatabase
import com.familymed.app.data.FamilyMedRepository

class FamilyMedApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: FamilyMedRepository by lazy { FamilyMedRepository(database) }

    val openCvReady: Boolean = true
}
