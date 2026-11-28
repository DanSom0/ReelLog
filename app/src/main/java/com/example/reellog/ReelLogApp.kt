// ReelLogApp.kt
// The Application class: Android creates it once, before any Activity, when the app process starts.
// It owns the AppContainer, so the database and repository are shared by every screen and
// survive rotation (unlike an Activity, the Application is not recreated).
// Registered in AndroidManifest.xml with android:name=".ReelLogApp".
// Reference: GenAI see prompt (P2) in report
package com.example.reellog

import android.app.Application

class ReelLogApp : Application() {

    /** ViewModel factories read this to get the repository (from P4). */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
