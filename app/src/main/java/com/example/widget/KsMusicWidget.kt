package com.example.widget

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.KsMusicApplication
import com.example.MainActivity
import com.example.R
import com.example.player.PlaybackService
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object WidgetStateKeys {
  val TITLE = stringPreferencesKey("widget_title")
  val ARTIST = stringPreferencesKey("widget_artist")
  val ART_URI = stringPreferencesKey("widget_art_uri")
  val IS_PLAYING = booleanPreferencesKey("widget_is_playing")
}

object KsMusicWidgetUpdater {
  suspend fun updateWidget(
    context: Context,
    title: String,
    artist: String,
    albumArtUri: String,
    isPlaying: Boolean,
  ) {
    runCatching {
      val manager = GlanceAppWidgetManager(context)
      val glanceIds = manager.getGlanceIds(KsMusicWidget::class.java)
      glanceIds.forEach { glanceId ->
        updateAppWidgetState(context, glanceId) { prefs ->
          prefs[WidgetStateKeys.TITLE] = title
          prefs[WidgetStateKeys.ARTIST] = artist
          prefs[WidgetStateKeys.ART_URI] = albumArtUri
          prefs[WidgetStateKeys.IS_PLAYING] = isPlaying
        }
      }
      KsMusicWidget().updateAll(context)
    }
  }
}

class KsMusicWidget : GlanceAppWidget() {

  companion object {
    private val SMALL_SIZE = DpSize(120.dp, 48.dp)
    private val MEDIUM_SIZE = DpSize(240.dp, 88.dp)
  }

  override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL_SIZE, MEDIUM_SIZE))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    // Read latest state cleanly and decode a small RGB_565 bitmap before provideContent
    val prefs = currentStateOrFallback(context, id)
    val artUriStr = prefs?.get(WidgetStateKeys.ART_URI).orEmpty()
    val decodedArt = decodeSmallWidgetArt(context, artUriStr)

    provideContent {
      val state = currentState<Preferences>()
      val title = state[WidgetStateKeys.TITLE]?.takeIf { it.isNotBlank() } ?: "KS Music"
      val artist = state[WidgetStateKeys.ARTIST]?.takeIf { it.isNotBlank() } ?: "Offline Music Player"
      val isPlaying = state[WidgetStateKeys.IS_PLAYING] ?: false
      val size = LocalSize.current
      val isMedium = size.width >= 210.dp

      GlanceTheme {
        WidgetBody(
          title = title,
          artist = artist,
          isPlaying = isPlaying,
          artBitmap = decodedArt,
          isMedium = isMedium,
        )
      }
    }
  }

  private suspend fun currentStateOrFallback(context: Context, id: GlanceId): Preferences? {
    return runCatching {
      androidx.glance.appwidget.state.getAppWidgetState(
        context,
        androidx.glance.state.PreferencesGlanceStateDefinition,
        id,
      )
    }.getOrNull()
  }

  private fun decodeSmallWidgetArt(context: Context, artUriStr: String): Bitmap? {
    if (artUriStr.isNotBlank()) {
      runCatching {
        val uri = Uri.parse(artUriStr)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          return context.contentResolver.loadThumbnail(uri, Size(128, 128), null)
        } else {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply {
              inPreferredConfig = Bitmap.Config.RGB_565
              inSampleSize = 4
            }
            return BitmapFactory.decodeStream(stream, null, opts)
          }
        }
      }
    }
    return runCatching {
      val opts = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.RGB_565
        inSampleSize = 4
      }
      BitmapFactory.decodeResource(context.resources, R.drawable.img_default_album_art, opts)
    }.getOrNull()
  }

  @Composable
  private fun WidgetBody(
    title: String,
    artist: String,
    isPlaying: Boolean,
    artBitmap: Bitmap?,
    isMedium: Boolean,
  ) {
    val bgColor = Color(0xFF15181F)
    val surfaceColor = Color(0xFF222733)
    val accentColor = Color(0xFFFF5A36)
    val textPrimary = Color(0xFFF3F4F6)
    val textSecondary = Color(0xFFA2A8B4)

    Row(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(20.dp)
        .background(bgColor)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .clickable(actionStartActivity<MainActivity>()),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (artBitmap != null) {
        Image(
          provider = ImageProvider(artBitmap),
          contentDescription = "$title artwork",
          modifier = GlanceModifier
            .size(if (isMedium) 54.dp else 40.dp)
            .cornerRadius(12.dp),
        )
      } else {
        Image(
          provider = ImageProvider(R.drawable.img_default_album_art),
          contentDescription = "KS Music artwork",
          modifier = GlanceModifier
            .size(if (isMedium) 54.dp else 40.dp)
            .cornerRadius(12.dp),
        )
      }

      Spacer(modifier = GlanceModifier.width(10.dp))

      Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
          text = title,
          maxLines = 1,
          style = TextStyle(
            color = ColorProvider(textPrimary),
            fontSize = if (isMedium) 14.sp else 13.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        if (isMedium) {
          Text(
            text = artist,
            maxLines = 1,
            style = TextStyle(
              color = ColorProvider(textSecondary),
              fontSize = 12.sp,
            ),
          )
        }
      }

      Spacer(modifier = GlanceModifier.width(8.dp))

      if (isMedium) {
        Box(
          modifier = GlanceModifier
            .size(36.dp)
            .cornerRadius(18.dp)
            .background(surfaceColor)
            .clickable(actionRunCallback<PrevTrackWidgetAction>()),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_prev),
            contentDescription = "Previous",
            modifier = GlanceModifier.size(18.dp),
          )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
      }

      Box(
        modifier = GlanceModifier
          .size(40.dp)
          .cornerRadius(20.dp)
          .background(accentColor)
          .clickable(actionRunCallback<TogglePlayPauseWidgetAction>()),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          provider = ImageProvider(
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
          ),
          contentDescription = if (isPlaying) "Pause" else "Play",
          modifier = GlanceModifier.size(20.dp),
        )
      }

      Spacer(modifier = GlanceModifier.width(6.dp))

      Box(
        modifier = GlanceModifier
          .size(36.dp)
          .cornerRadius(18.dp)
          .background(surfaceColor)
          .clickable(actionRunCallback<NextTrackWidgetAction>()),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_next),
          contentDescription = "Next",
          modifier = GlanceModifier.size(18.dp),
        )
      }
    }
  }
}

class KsMusicWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = KsMusicWidget()
}

private suspend fun runWithMediaController(
  context: Context,
  block: (MediaController) -> Unit,
) {
  val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
  val future = MediaController.Builder(context, token).buildAsync()
  val controller = suspendCancellableCoroutine<MediaController?> { cont ->
    future.addListener(
      {
        val result = runCatching { future.get() }.getOrNull()
        cont.resume(result)
      },
      ContextCompat.getMainExecutor(context),
    )
  }
  controller?.let { ctrl ->
    try {
      block(ctrl)
    } finally {
      MediaController.releaseFuture(future)
    }
  }
}

class TogglePlayPauseWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val app = context.applicationContext as? KsMusicApplication
    val playerController = app?.container?.playerController
    if (playerController != null && playerController.uiState.value.queue.isNotEmpty()) {
      playerController.togglePlayPause()
      return
    }
    runWithMediaController(context) { ctrl ->
      if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }
  }
}

class NextTrackWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val app = context.applicationContext as? KsMusicApplication
    val playerController = app?.container?.playerController
    if (playerController != null && playerController.uiState.value.queue.isNotEmpty()) {
      playerController.skipNext()
      return
    }
    runWithMediaController(context) { ctrl ->
      if (ctrl.hasNextMediaItem()) ctrl.seekToNextMediaItem()
    }
  }
}

class PrevTrackWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val app = context.applicationContext as? KsMusicApplication
    val playerController = app?.container?.playerController
    if (playerController != null && playerController.uiState.value.queue.isNotEmpty()) {
      playerController.skipPrevious()
      return
    }
    runWithMediaController(context) { ctrl ->
      if (ctrl.hasPreviousMediaItem()) ctrl.seekToPreviousMediaItem() else ctrl.seekTo(0L)
    }
  }
}
