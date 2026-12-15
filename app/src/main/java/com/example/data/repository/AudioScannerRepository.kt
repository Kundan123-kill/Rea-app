package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ScanResult(
  val allSongs: List<Song>,
  val allDiscoveredFolders: List<Pair<String, String>>,
)

class AudioScannerRepository(private val context: Context) {

  private val supportedExtensions = setOf(
    "mp3", "mid", "midi", "wav", "flac", "aac", "ape", "ogg", "m4a", "opus", "wma", "amr", "3gp",
  )

  suspend fun scanDeviceAudio(
    minDurationSec: Int,
    hiddenFolders: Set<String>,
  ): ScanResult = withContext(Dispatchers.IO) {
    val songs = mutableListOf<Song>()
    val discoveredFolders = linkedMapOf<String, String>()
    val minDurationMs = minDurationSec * 1000L

    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
      MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
      MediaStore.Audio.Media._ID,
      MediaStore.Audio.Media.TITLE,
      MediaStore.Audio.Media.ARTIST,
      MediaStore.Audio.Media.ARTIST_ID,
      MediaStore.Audio.Media.ALBUM,
      MediaStore.Audio.Media.ALBUM_ID,
      MediaStore.Audio.Media.DURATION,
      MediaStore.Audio.Media.DATE_ADDED,
      MediaStore.Audio.Media.SIZE,
      MediaStore.Audio.Media.MIME_TYPE,
      MediaStore.Audio.Media.DATA,
    )

    val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

    runCatching {
      context.contentResolver.query(
        collection,
        projection,
        null,
        null,
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

        while (cursor.moveToNext()) {
          val id = cursor.getLong(idCol)
          val dataPath = cursor.getString(dataCol) ?: ""
          val mimeType = cursor.getString(mimeCol) ?: "audio/*"
          val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
          val ext = dataPath.substringAfterLast('.', "").lowercase()

          val isSupportedAudio = mimeType.startsWith("audio/") ||
            ext in supportedExtensions ||
            mimeType == "application/ogg"
          if (!isSupportedAudio) continue

          val file = if (dataPath.isNotBlank()) File(dataPath) else null
          val folderPath = file?.parent ?: "/Unknown"
          val folderName = file?.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Root"

          if (duration >= minDurationMs) {
            discoveredFolders[folderPath] = folderName
          }

          if (duration < minDurationMs) continue
          if (folderPath in hiddenFolders) continue

          val rawTitle = cursor.getString(titleCol)
          val title = rawTitle?.takeIf { it.isNotBlank() }
            ?: file?.nameWithoutExtension
            ?: "Unknown Track"
          val rawArtist = cursor.getString(artistCol)
          val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
            "Unknown Artist"
          } else {
            rawArtist
          }
          val rawAlbum = cursor.getString(albumCol)
          val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
            "Unknown Album"
          } else {
            rawAlbum
          }
          val artistId = cursor.getLong(artistIdCol)
          val albumId = cursor.getLong(albumIdCol)
          val dateAddedSec = cursor.getLong(dateAddedCol)
          val sizeBytes = cursor.getLong(sizeCol)

          val contentUri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            id,
          )
          val artUri = if (albumId > 0L) {
            ContentUris.withAppendedId(albumArtBaseUri, albumId)
          } else {
            null
          }

          songs.add(
            Song(
              id = id,
              title = title,
              artist = artist,
              artistId = artistId,
              album = album,
              albumId = albumId,
              durationMs = duration,
              dateAddedSec = dateAddedSec,
              sizeBytes = sizeBytes,
              mimeType = mimeType,
              dataPath = dataPath,
              folderName = folderName,
              folderPath = folderPath,
              contentUri = contentUri,
              albumArtUri = artUri,
            )
          )
        }
      }
    }

    ScanResult(
      allSongs = songs,
      allDiscoveredFolders = discoveredFolders.entries
        .map { it.key to it.value }
        .sortedBy { it.second.lowercase() },
    )
  }
}
