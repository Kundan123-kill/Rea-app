package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.MonthlyRecapSummary
import com.example.model.Song
import com.example.ui.theme.KsAccentTheme
import java.io.File
import java.io.FileOutputStream

object MediaActionsHelper {

  fun shareSong(context: Context, song: Song) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = song.mimeType.ifBlank { "audio/*" }
      putExtra(Intent.EXTRA_STREAM, song.contentUri)
      putExtra(Intent.EXTRA_SUBJECT, "${song.title} — ${song.artist}")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share ${song.title}"))
  }

  /**
   * Returns true if ringtone was set, false if WRITE_SETTINGS permission screen was opened.
   */
  fun setAsRingtone(context: Context, song: Song): Boolean {
    if (!Settings.System.canWrite(context)) {
      val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      return false
    }
    RingtoneManager.setActualDefaultRingtoneUri(
      context,
      RingtoneManager.TYPE_RINGTONE,
      song.contentUri,
    )
    return true
  }

  fun shareMonthlyRecapCard(
    context: Context,
    recap: MonthlyRecapSummary,
    accentTheme: KsAccentTheme,
  ) {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val poppinsTypeface = ResourcesCompat.getFont(context, R.font.poppins) ?: Typeface.DEFAULT_BOLD
    val interTypeface = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.DEFAULT

    // Solid deep charcoal background (no gradients, matching design system)
    canvas.drawColor(android.graphics.Color.parseColor("#111318"))

    val accentInt = accentTheme.accent.toArgb()
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#1B1F27")
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentInt
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      typeface = Typeface.create(poppinsTypeface, Typeface.BOLD)
      textSize = 62f
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#A2A8B4")
      typeface = interTypeface
      textSize = 34f
    }
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentInt
      typeface = Typeface.create(poppinsTypeface, Typeface.BOLD)
      textSize = 34f
    }
    val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      typeface = Typeface.create(interTypeface, Typeface.BOLD)
      textSize = 36f
    }
    val statNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      typeface = Typeface.create(poppinsTypeface, Typeface.BOLD)
      textSize = 54f
    }

    // Header badge
    canvas.drawRoundRect(RectF(72f, 72f, 360f, 134f), 28f, 28f, accentPaint)
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentTheme.onAccent.toArgb()
      typeface = Typeface.create(poppinsTypeface, Typeface.BOLD)
      textSize = 28f
    }
    canvas.drawText("KS MUSIC RECAP", 98f, 113f, badgePaint)

    canvas.drawText(recap.monthDisplayLabel, 72f, 224f, titlePaint)
    canvas.drawText("Offline Listening Summary", 72f, 274f, subPaint)

    // Summary stats card
    canvas.drawRoundRect(RectF(72f, 320f, 1008f, 500f), 32f, 32f, cardPaint)
    val totalMin = recap.totalListeningMs / 60000L
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    val timeText = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

    canvas.drawText(timeText, 116f, 405f, statNumPaint)
    canvas.drawText("LISTENING TIME", 116f, 452f, subPaint)

    canvas.drawText("${recap.totalPlays}", 520f, 405f, statNumPaint)
    canvas.drawText("PLAYS", 520f, 452f, subPaint)

    canvas.drawText("${recap.uniqueSongsCount}", 780f, 405f, statNumPaint)
    canvas.drawText("TRACKS", 780f, 452f, subPaint)

    // Top Songs card
    canvas.drawRoundRect(RectF(72f, 540f, 1008f, 940f), 32f, 32f, cardPaint)
    canvas.drawText("TOP TRACKS", 116f, 608f, sectionPaint)
    recap.topSongs.take(4).forEachIndexed { idx, item ->
      val y = 682f + idx * 66f
      val truncated = if (item.title.length > 28) item.title.take(27) + "…" else item.title
      canvas.drawText("${idx + 1}. $truncated", 116f, y, itemPaint)
      val countStr = "${item.playCount} plays"
      val w = subPaint.measureText(countStr)
      canvas.drawText(countStr, 964f - w, y, subPaint)
    }
    if (recap.topSongs.isEmpty()) {
      canvas.drawText("No tracks played yet", 116f, 700f, subPaint)
    }

    // Top Artists card
    canvas.drawRoundRect(RectF(72f, 980f, 1008f, 1220f), 32f, 32f, cardPaint)
    canvas.drawText("TOP ARTISTS", 116f, 1046f, sectionPaint)
    recap.topArtists.take(2).forEachIndexed { idx, item ->
      val y = 1114f + idx * 64f
      val truncated = if (item.title.length > 26) item.title.take(25) + "…" else item.title
      canvas.drawText("${idx + 1}. $truncated", 116f, y, itemPaint)
      val minStr = "${item.totalMinutes}m"
      val w = subPaint.measureText(minStr)
      canvas.drawText(minStr, 964f - w, y, subPaint)
    }
    if (recap.topArtists.isEmpty()) {
      canvas.drawText("Listen offline to unlock artist highlights", 116f, 1120f, subPaint)
    }

    canvas.drawText("KS Music • 100% Offline • By Kundan Sharma", 72f, 1296f, subPaint)

    val dir = File(context.cacheDir, "recap_cards").apply { mkdirs() }
    val outFile = File(dir, "ks_music_recap_${recap.yearMonth}.png")
    FileOutputStream(outFile).use { fos ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      outFile,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, "My ${recap.monthDisplayLabel} KS Music Recap")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Monthly Recap"))
  }

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) "%.2f MB".format(mb) else "%.0f KB".format(kb)
  }
}
