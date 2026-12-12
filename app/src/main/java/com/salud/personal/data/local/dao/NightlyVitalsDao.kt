package com.salud.personal.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.salud.personal.data.local.entity.NightlyVitalsEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface NightlyVitalsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(vitals: NightlyVitalsEntity): Long

    @Query("SELECT * FROM nightly_vitals WHERE date = :date")
    fun observeForDate(date: LocalDate): Flow<NightlyVitalsEntity?>

    @Query("SELECT * FROM nightly_vitals WHERE date = :date")
    suspend fun getForDate(date: LocalDate): NightlyVitalsEntity?

    @Query("SELECT * FROM nightly_vitals ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<NightlyVitalsEntity>>

    @Query("SELECT * FROM nightly_vitals ORDER BY date DESC")
    fun getAll(): Flow<List<NightlyVitalsEntity>>

    @Query("SELECT * FROM nightly_vitals ORDER BY date DESC")
    suspend fun getAllList(): List<NightlyVitalsEntity>

    @Query("DELETE FROM nightly_vitals")
    suspend fun deleteAll(): Int
}
