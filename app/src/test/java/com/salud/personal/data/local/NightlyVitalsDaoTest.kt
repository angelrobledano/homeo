package com.salud.personal.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.salud.personal.data.local.dao.NightlyVitalsDao
import com.salud.personal.data.local.entity.NightlyVitalsEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class NightlyVitalsDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: NightlyVitalsDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.nightlyVitalsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetForDate_persistsNightlyVitals() = runBlocking {
        val date = LocalDate.of(2026, 12, 11)
        val entity = NightlyVitalsEntity(
            date = date,
            restingHeartRateBpm = 53,
            hrvRmssdMs = 48.2,
            spo2AvgPct = 97.6,
            respiratoryRateRpm = 14.8,
            sourceDevice = "Health Connect"
        )

        dao.insertOrUpdate(entity)
        val loaded = dao.getForDate(date)

        assertNotNull(loaded)
        assertEquals(53, loaded?.restingHeartRateBpm)
        assertEquals(48.2, loaded?.hrvRmssdMs ?: 0.0, 0.01)
        assertEquals(97.6, loaded?.spo2AvgPct ?: 0.0, 0.01)
        assertEquals(14.8, loaded?.respiratoryRateRpm ?: 0.0, 0.01)
    }
}
