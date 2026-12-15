package com.example.model

import android.net.Uri

data class Song(
  val id: Long,
  val title: String,
  val artist: String,
  val artistId: Long,
  val album: String,
  val albumId: Long,
  val durationMs: Long,
  val dateAddedSec: Long,
  val sizeBytes: Long,
  val mimeType: String,
  val dataPath: String,
  val folderName: String,
  val folderPath: String,
  val contentUri: Uri,
  val albumArtUri: Uri?,
)

data class ArtistSummary(
  val artistId: Long,
  val name: String,
  val songCount: Int,
  val albumCount: Int,
  val albumArtUri: Uri?,
)

data class AlbumSummary(
  val albumId: Long,
  val name: String,
  val artist: String,
  val songCount: Int,
  val albumArtUri: Uri?,
)

data class FolderSummary(
  val folderPath: String,
  val folderName: String,
  val songCount: Int,
  val totalDurationMs: Long,
)

enum class PlayMode(val label: String) {
  SEQUENTIAL("Sequential"),
  SHUFFLE("Shuffle"),
  LOOP_ONE("Repeat One"),
  LOOP_ALL("Repeat All");

  fun next(): PlayMode = when (this) {
    SEQUENTIAL -> SHUFFLE
    SHUFFLE -> LOOP_ONE
    LOOP_ONE -> LOOP_ALL
    LOOP_ALL -> SEQUENTIAL
  }
}

enum class SortOrder(val label: String) {
  TITLE_ASC("Title (A–Z)"),
  TITLE_DESC("Title (Z–A)"),
  ARTIST_ASC("Artist (A–Z)"),
  ALBUM_ASC("Album (A–Z)"),
  DATE_ADDED_DESC("Recently Added"),
  DURATION_DESC("Longest First"),
}

data class PlaylistUi(
  val id: Long,
  val name: String,
  val isBuiltInFavorites: Boolean,
  val songCount: Int,
  val previewArtUri: Uri?,
)

data class RecapRankItem(
  val id: Long,
  val title: String,
  val subtitle: String,
  val playCount: Int,
  val totalMinutes: Long,
  val albumArtUri: Uri?,
)

data class MilestoneBadge(
  val id: String,
  val title: String,
  val description: String,
  val unlocked: Boolean,
  val progressText: String,
)

data class MonthlyRecapSummary(
  val yearMonth: String,
  val monthDisplayLabel: String,
  val totalListeningMs: Long,
  val totalPlays: Int,
  val uniqueSongsCount: Int,
  val topSongs: List<RecapRankItem>,
  val topArtists: List<RecapRankItem>,
  val topAlbums: List<RecapRankItem>,
  val badges: List<MilestoneBadge>,
)
