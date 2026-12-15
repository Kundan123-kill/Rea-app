package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
  @PrimaryKey val songId: Long,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "playlist_songs",
  primaryKeys = ["playlistId", "songId"],
  foreignKeys = [
    ForeignKey(
      entity = PlaylistEntity::class,
      parentColumns = ["id"],
      childColumns = ["playlistId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("playlistId"), Index("songId")],
)
data class PlaylistSongCrossRef(
  val playlistId: Long,
  val songId: Long,
  val position: Int,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "song_stats")
data class SongStatsEntity(
  @PrimaryKey val songId: Long,
  val playCount: Int = 0,
  val lastPlayedAt: Long = 0L,
  val totalDurationMs: Long = 0L,
)

@Entity(
  tableName = "listening_history",
  indices = [Index("yearMonth"), Index("playedAt")],
)
data class ListeningHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val songId: Long,
  val songTitle: String,
  val artist: String,
  val album: String,
  val albumId: Long,
  val playedAt: Long,
  val durationListenedMs: Long,
  val isPlayCounted: Boolean,
  val yearMonth: String,
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
  @PrimaryKey val query: String,
  val searchedAt: Long = System.currentTimeMillis(),
)
