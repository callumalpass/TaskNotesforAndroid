package com.tasknotes.android

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.tasknotes.android.app.AppContainer

private const val VAULT_PREFS_NAME = "vault_selection"

val Context.vaultPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = VAULT_PREFS_NAME
)

class TaskNotesApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
