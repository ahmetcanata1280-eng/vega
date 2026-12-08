package com.aca.vega

import android.app.Application
import com.aca.vega.data.ai.ByokAiClient
import com.aca.vega.data.local.VegaDatabase
import com.aca.vega.data.preferences.SettingsStore
import com.aca.vega.data.repository.VegaRepository
import com.aca.vega.data.storage.AttachmentAndBackupManager
import com.aca.vega.domain.space3d.SpaceLayoutEngine

class VegaApplication : Application() {

    lateinit var database: VegaDatabase
        private set

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var attachmentAndBackupManager: AttachmentAndBackupManager
        private set

    lateinit var spaceLayoutEngine: SpaceLayoutEngine
        private set

    lateinit var byokAiClient: ByokAiClient
        private set

    lateinit var repository: VegaRepository
        private set

    override fun onCreate() {
        super.onCreate()

        database = VegaDatabase.getInstance(applicationContext)
        settingsStore = SettingsStore(applicationContext)
        attachmentAndBackupManager = AttachmentAndBackupManager(applicationContext)
        spaceLayoutEngine = SpaceLayoutEngine()
        byokAiClient = ByokAiClient()
        repository = VegaRepository(
            database = database,
            dao = database.vegaDao(),
            spaceLayoutEngine = spaceLayoutEngine,
            attachmentAndBackupManager = attachmentAndBackupManager,
            aiClient = byokAiClient,
            settingsStore = settingsStore
        )
    }
}
