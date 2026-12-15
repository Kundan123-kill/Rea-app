package com.example.player

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.KsMusicApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

  private var mediaSession: MediaSession? = null
  private lateinit var player: ExoPlayer
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var pauseOnHeadsetUnplug = true
  private var resumeOnHeadsetConnect = false
  private var pauseOnAudioFocus = true

  private val noisyReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      when (intent?.action) {
        AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
          if (pauseOnHeadsetUnplug && ::player.isInitialized && player.isPlaying) {
            player.pause()
          }
        }
        Intent.ACTION_HEADSET_PLUG -> {
          val state = intent.getIntExtra("state", -1)
          if (state == 1 && resumeOnHeadsetConnect && ::player.isInitialized && !player.isPlaying && player.mediaItemCount > 0) {
            player.play()
          } else if (state == 0 && pauseOnHeadsetUnplug && ::player.isInitialized && player.isPlaying) {
            player.pause()
          }
        }
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    val app = application as KsMusicApplication
    val container = app.container

    val audioAttributes = AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(C.CONTENT_TYPE_MUSIC)
      .build()

    player = ExoPlayer.Builder(this)
      .setAudioAttributes(audioAttributes, true)
      .setHandleAudioBecomingNoisy(false) // handled explicitly so user preference applies
      .setWakeMode(C.WAKE_MODE_LOCAL)
      .build()

    player.addListener(object : Player.Listener {
      override fun onAudioSessionIdChanged(audioSessionId: Int) {
        container.audioEffectsManager.attachToSession(audioSessionId)
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY && player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
          container.audioEffectsManager.attachToSession(player.audioSessionId)
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        container.playerController.notifyPlaybackError(
          "Could not play this audio file (${error.errorCodeName}). Skipping to next."
        )
        if (player.hasNextMediaItem()) {
          player.seekToNextMediaItem()
          player.prepare()
          player.play()
        } else {
          player.stop()
        }
      }
    })

    serviceScope.launch {
      container.settingsRepository.settingsFlow.collect { settings ->
        pauseOnHeadsetUnplug = settings.pauseOnHeadsetUnplug
        resumeOnHeadsetConnect = settings.resumeOnHeadsetConnect
        if (pauseOnAudioFocus != settings.pauseOnAudioFocusLoss) {
          pauseOnAudioFocus = settings.pauseOnAudioFocusLoss
          player.setAudioAttributes(audioAttributes, pauseOnAudioFocus)
        }
      }
    }

    val filter = IntentFilter().apply {
      addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
      addAction(Intent.ACTION_HEADSET_PLUG)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      registerReceiver(noisyReceiver, filter, RECEIVER_NOT_EXPORTED)
    } else {
      @Suppress("UnspecifiedRegisterReceiverFlag")
      registerReceiver(noisyReceiver, filter)
    }

    val openAppIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_now_playing", true)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
      .setNotificationId(1001)
      .setChannelId("ks_music_playback")
      .setChannelName(R.string.app_name)
      .build()
    notificationProvider.setSmallIcon(R.drawable.ic_music_notification)
    setMediaNotificationProvider(notificationProvider)

    mediaSession = MediaSession.Builder(this, player)
      .setSessionActivity(openAppIntent)
      .build()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
    return mediaSession
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val playerRef = mediaSession?.player
    if (playerRef == null || !playerRef.playWhenReady || playerRef.mediaItemCount == 0) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    runCatching { unregisterReceiver(noisyReceiver) }
    val app = application as? KsMusicApplication
    app?.container?.audioEffectsManager?.releaseEffects()
    mediaSession?.run {
      player.release()
      release()
      mediaSession = null
    }
    super.onDestroy()
  }
}
