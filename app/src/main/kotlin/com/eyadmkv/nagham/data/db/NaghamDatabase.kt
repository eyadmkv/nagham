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

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylistTracks(id: Long)

    @Insert
    suspend fun logPlay(event: PlayEventEntity)

    @Query("SELECT trackId, COUNT(*) AS plays FROM play_events GROUP BY trackId ORDER BY plays DESC LIMIT :limit")
    suspend fun mostPlayed(limit: Int = 20): List<PlayCount>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePosition(position: PositionEntity)

    @Query("SELECT * FROM positions WHERE key = :key")
    suspend fun position(key: String = "last"): PositionEntity?

    @Query("SELECT * FROM play_events ORDER BY playedAt DESC LIMIT :limit")
    suspend fun recentPlays(limit: Int = 50): List<PlayEventEntity>
}

data class PlayCount(val trackId: Long, val plays: Int)

@Database(
    entities = [PlaylistEntity::class, PlaylistTrackEntity::class, PlayEventEntity::class, PositionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NaghamDatabase : RoomDatabase() {
    abstract fun dao(): NaghamDao

    companion object {
        fun build(context: Context): NaghamDatabase =
            Room.databaseBuilder(context, NaghamDatabase::class.java, "nagham.db").build()
    }
}
