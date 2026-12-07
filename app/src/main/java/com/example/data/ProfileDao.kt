package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM rov_profiles ORDER BY isActive DESC, updatedAt DESC")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM rov_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<ProfileEntity?>

    @Query("SELECT COUNT(*) FROM rov_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Query("UPDATE rov_profiles SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE rov_profiles SET isActive = 1, updatedAt = :timestamp WHERE id = :id")
    suspend fun markActive(id: Long, timestamp: Long = System.currentTimeMillis())

    @Transaction
    suspend fun switchActiveProfile(id: Long) {
        clearAllActive()
        markActive(id)
    }

    @Query("DELETE FROM rov_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}
