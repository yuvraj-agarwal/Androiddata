package com.consentfirst.analytics

import android.app.Application
import com.consentfirst.analytics.consent.ConsentManager
import com.consentfirst.analytics.data.AppDatabase

/**
 * Application-scoped singletons. Kept deliberately tiny — no background work,
 * no services, no network client is created here.
 */
class ConsentFirstApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val consentManager: ConsentManager by lazy { ConsentManager(this) }
}
