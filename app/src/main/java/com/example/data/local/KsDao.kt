package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KsDao {

  // Favorites
  @Query("SELECT songId FROM favorite_songs ORDER BY addedAt DESC")
  fun observeFavoriteSongIds(): Flow<List<Long>>

  @Query("SELECT EXISTS(SELECT 1 FROM favorite_songs WHERE songId = :songId)")
  suspend fun isFavorite(songId: Long): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFavorite(entity: FavoriteSongEntity)

  @Query("DELETE FROM favorite_songs WHERE songId = :songId")
  suspend fun deleteFavorite(songId: Long)

  // Playlists
  @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
  fun observePlaylists(): Flow<List<PlaylistEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlaylist(playlist: PlaylistEntity): Long

  @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
  suspend fun renamePlaylist(playlistId: Long, newName: String)

  @Query("DELETE FROM playlists WHERE id = :playlistId")
  suspend fun deletePlaylist(playlistId: Long)

  @Query("SELECT * FROM playlist_songs ORDER BY playlistId ASC, position ASC")
  fun observeAllPlaylistSongs(): Flow<List<PlaylistSongCrossRef>>

  @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
  fun observePlaylistSongs(playlistId: Long): Flow<List<PlaylistSongCrossRef>>

  @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
  suspend fun getMaxPosition(playlistId: Long): Int

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef)

  @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
  suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

  @Query("DELETE FROM playlist_songs WHERE songId = :songId")
  suspend fun removeSongFromAllPlaylists(songId: Long)

  @Query("UPDATE playlist_songs SET position = :position WHERE playlistId = :playlistId AND songId = :songId")
  suspend fun updatePlaylistSongPosition(playlistId: Long, songId: Long, position: Int)

  @Transaction
  suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
    orderedSongIds.forEachIndexed { index, songId ->
      updatePlaylistSongPosition(playlistId, songId, index)
    }
  }

  // Song stats (recently played & most played)
  @Query("SELECT * FROM song_stats")
  fun observeAllSongStats(): Flow<List<SongStatsEntity>>

  @Query("SELECT * FROM song_stats WHERE songId = :songId LIMIT 1")
  suspend fun getSongStats(songId: Long): SongStatsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSongStats(stats: SongStatsEntity)

  @Query("DELETE FROM song_stats WHERE songId = :songId")
  suspend fun deleteSongStats(songId: Long)

  // Listening history for Monthly Recap
  @Query("SELECT * FROM listening_history ORDER BY playedAt DESC")
  fun observeAllListeningHistory(): Flow<List<ListeningHistoryEntity>>

  @Query("SELECT DISTINCT yearMonth FROM listening_history ORDER BY yearMonth DESC")
  fun observeAvailableMonths(): Flow<List<String>>

  @Query("SELECT * FROM listening_history WHERE yearMonth = :yearMonth ORDER BY playedAt DESC")
  fun observeHistoryForMonth(yearMonth: String): Flow<List<ListeningHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertListeningHistory(entry: ListeningHistoryEntity)

  // Recent searches
  @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 12")
  fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentSearch(entry: RecentSearchEntity)

  @Query("DELETE FROM recent_searches WHERE query = :query")
  suspend fun deleteRecentSearch(query: String)

  @Query("DELETE FROM recent_searches")
  suspend fun clearRecentSearches()
}
