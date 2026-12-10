package com.eyadmkv.nagham.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "position"])
data class PlaylistTrackEntity(
    val playlistId: Long,
    val position: Int,
    val trackId: Long,
)

@Entity(tableName = "play_events")
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val playedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "positions")
data class PositionEntity(
    @PrimaryKey val key: String,
    val trackId: Long,
    val positionMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface NaghamDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun playlists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY position ASC")
    fun playlistTracks(id: Long): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTrack(row: PlaylistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(rows: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylistTracks(id: Long)

    @Insert
    suspend fun logPlay(event: PlayEventEntity)

    @Query("SELECT trackId, COUNT(*) AS plays FROM play_events GROUP BY trackId ORDER BY plays DESC LIMIT :limit")
    suspend fun mostPlayed(limit: Int = 20): List<PlayCount>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePosition(position: PositionEntity)

    @Query("SELECT * FROM lyrics_cache WHERE key = :key")
    suspend fun lyrics(key: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(row: LyricsCacheEntity)

    @Query("DELETE FROM lyrics_cache WHERE fetchedAt < :before")
    suspend fun pruneLyrics(before: Long)

    /** Every row with its size, oldest first: what the cap needs to know which row to drop next. */
    @Query("SELECT `key`, LENGTH(payload) AS bytes FROM lyrics_cache ORDER BY fetchedAt ASC")
    suspend fun lyricsByAge(): List<LyricsSize>

    @Query("DELETE FROM lyrics_cache WHERE `key` = :key")
    suspend fun deleteLyrics(key: String)

    @Query("SELECT COALESCE(SUM(LENGTH(payload)), 0) FROM lyrics_cache")
    suspend fun lyricsBytes(): Long

    @Query("SELECT * FROM positions WHERE key = :key")
    suspend fun position(key: String = "last"): PositionEntity?

    @Query("SELECT * FROM play_events ORDER BY playedAt DESC LIMIT :limit")
    suspend fun recentPlays(limit: Int = 50): List<PlayEventEntity>

    @Query("SELECT playlistId, COUNT(*) AS count FROM playlist_tracks GROUP BY playlistId")
    fun playlistCounts(): Flow<List<PlaylistCount>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :id")
    suspend fun lastPosition(id: Long): Int

    @Query("SELECT COUNT(*) FROM playlists WHERE id = :id")
    suspend fun playlistExists(id: Long): Int

    @Query("SELECT playlistId FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun playlistsHolding(trackId: Long): List<Long>

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id AND trackId = :trackId")
    suspend fun removeTrack(id: Long, trackId: Long)
}

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val key: String,
    val source: String,
    val payload: String,
    val fetchedAt: Long,
    val hit: Boolean,
)

data class PlayCount(val trackId: Long, val plays: Int)
data class PlaylistCount(val playlistId: Long, val count: Int)

data class LyricsSize(val key: String, val bytes: Long)

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlayEventEntity::class,
        PositionEntity::class,
        LyricsCacheEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class NaghamDatabase : RoomDatabase() {
    abstract fun dao(): NaghamDao

    companion object {
        /** Adds the lyrics cache. Nothing else in the schema changed at version 2. */
        private val addLyricsCache = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS lyrics_cache (" +
                        "key TEXT NOT NULL PRIMARY KEY, " +
                        "source TEXT NOT NULL, " +
                        "payload TEXT NOT NULL, " +
                        "fetchedAt INTEGER NOT NULL, " +
                        "hit INTEGER NOT NULL)",
                )
            }
        }

        fun build(context: Context): NaghamDatabase =
            Room.databaseBuilder(context, NaghamDatabase::class.java, "nagham.db")
                .addMigrations(addLyricsCache)
                .build()
    }
}
