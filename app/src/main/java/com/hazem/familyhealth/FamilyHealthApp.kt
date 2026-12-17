package com.hazem.familyhealth

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.room.InvalidationTracker
import com.hazem.familyhealth.data.backup.BackupManager
import com.hazem.familyhealth.data.backup.BackupSettings
import com.hazem.familyhealth.data.db.AppDatabase
import com.hazem.familyhealth.data.directory.DirectoryRepository
import com.hazem.familyhealth.data.family.FamilyRepository
import com.hazem.familyhealth.data.files.AttachmentStorage
import com.hazem.familyhealth.data.files.PhotoStorage
import com.hazem.familyhealth.data.records.RecordsRepository
import com.hazem.familyhealth.data.security.AppLock
import com.hazem.familyhealth.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class FamilyHealthApp : Application() {

    /** App-wide scope for work that must outlive a screen. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Simple manual dependency container; grows as later phases add Drive, etc. */
    lateinit var settings: SettingsRepository
        private set

    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val photoStorage: PhotoStorage by lazy { PhotoStorage(this) }
    val attachmentStorage: AttachmentStorage by lazy { AttachmentStorage(this) }
    val recordsRepository: RecordsRepository by lazy { RecordsRepository(database, attachmentStorage) }
    val appLock: AppLock by lazy { AppLock(this) }
    val backupSettings: BackupSettings by lazy { BackupSettings(this) }
    val backupManager: BackupManager by lazy { BackupManager(this, backupSettings) }
    val directoryRepository: DirectoryRepository by lazy { DirectoryRepository(database.directoryDao(), recordsRepository) }
    val familyRepository: FamilyRepository by lazy {
        FamilyRepository(database.familyMemberDao(), database.profileFieldDao(), photoStorage, recordsRepository, attachmentStorage)
    }

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        // Apply the saved theme before the first Activity is created to avoid a flash.
        val mode = runBlocking { settings.currentThemeMode() }
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
        // Make sure the five built-in categories exist
        appScope.launch {
            recordsRepository.ensureDefaults()
            recordsRepository.ensureBuiltInFields()
            // Any change to the data schedules an automatic backup (if Drive is connected)
            database.invalidationTracker.addObserver(
                object : InvalidationTracker.Observer(
                    arrayOf("family_members", "records", "attachments", "categories", "category_fields", "directory_contacts", "profile_fields"),
                ) {
                    override fun onInvalidated(tables: Set<String>) = backupManager.onDataChanged()
                },
            )
        }
        // Weekly automatic backup to the user's chosen folder; a backup cut off by the app being killed isn't "running"
        if (backupSettings.state == com.hazem.familyhealth.data.backup.BackupState.RUNNING) backupSettings.state = null
        // Scheduling must never take the app down at startup; the weekly job is re-armed next launch.
        runCatching { backupManager.applySchedule() }
        // Debug builds only: a fictional family for filming the app (no-op in release)
        DemoSeed.seedIfEmpty(this)
    }
}
