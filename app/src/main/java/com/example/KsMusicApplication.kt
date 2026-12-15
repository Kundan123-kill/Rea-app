package com.example

import android.app.Application
import com.example.data.local.KsDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.AudioScannerRepository
import com.example.data.repository.LibraryDataRepository
import com.example.player.AudioEffectsManager
import com.example.player.MusicPlayerController

class AppContainer(application: Application) {
  val database: KsDatabase = KsDatabase.getInstance(application)
  val settingsRepository: SettingsRepository = SettingsRepository(application)
  val scannerRepository: AudioScannerRepository = AudioScannerRepository(application)
  val libraryRepository: LibraryDataRepository = LibraryDataRepository(database.ksDao())
  val audioEffectsManager: AudioEffectsManager = AudioEffectsManager(settingsRepository)
  val playerController: MusicPlayerController = MusicPlayerController(
    context = application,
    settingsRepository = settingsRepository,
    libraryRepository = libraryRepository,
  )
}

class KsMusicApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
