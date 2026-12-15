package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    FavoriteSongEntity::class,
    PlaylistEntity::class,
    PlaylistSongCrossRef::class,
    SongStatsEntity::class,
    ListeningHistoryEntity::class,
    RecentSearchEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class KsDatabase : RoomDatabase() {
  abstract fun ksDao(): KsDao

  companion object {
    @Volatile private var instance: KsDatabase? = null

    fun getInstance(context: Context): KsDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          KsDatabase::class.java,
          "ks_music_local.db",
        ).build().also { instance = it }
      }
    }
  }
}
