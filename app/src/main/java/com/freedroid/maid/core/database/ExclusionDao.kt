package com.freedroid.maid.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExclusionDao {
    @Query("SELECT * FROM exclusions ORDER BY createdAt DESC")
    fun getAllExclusions(): Flow<List<ExclusionEntity>>

    @Query("SELECT * FROM exclusions")
    suspend fun getExclusionsList(): List<ExclusionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExclusion(exclusion: ExclusionEntity): Long

    @Delete
    suspend fun deleteExclusion(exclusion: ExclusionEntity)

    @Query("DELETE FROM exclusions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
