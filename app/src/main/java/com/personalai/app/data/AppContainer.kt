package com.personalai.app.data

import android.content.Context
import com.personalai.app.engine.EngineRouter

/**
 * Hand-rolled dependency container (no Hilt in v0.1 — fewer moving parts,
 * faster cold builds; revisit if the object graph grows). Built once in the
 * Application and shared by every ViewModel.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.build(appContext)
    val repository: Repository = Repository(database)
    val settingsStore: SettingsStore = SettingsStore(appContext)
    val engineRouter: EngineRouter = EngineRouter(appContext)
    val attachments: AttachmentStore = AttachmentStore(appContext)

    init {
        repository.attachmentsRoot = attachments.root
    }
}
