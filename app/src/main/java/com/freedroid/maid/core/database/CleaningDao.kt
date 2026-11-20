package com.freedroid.maid.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CleaningDao {
    @Query("SELECT * FROM cleaning_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<CleaningRecordEntity>>

    @Query("SELECT * FROM cleaning_records ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentRecords(limit: Int): Flow<List<CleaningRecordEntity>>

    @Query("SELECT SUM(bytesFreed) FROM cleaning_records WHERE isSuccess = 1")
    fun getTotalBytesFreed(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: CleaningRecordEntity): Long

    @Query("DELETE FROM cleaning_records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("DELETE FROM cleaning_records")
    suspend fun clearAll()
}
