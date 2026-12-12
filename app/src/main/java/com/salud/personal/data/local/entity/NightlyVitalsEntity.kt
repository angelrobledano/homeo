package com.salud.personal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "nightly_vitals",
    indices = [
        Index(value = ["date"], unique = true)
    ]
)
data class NightlyVitalsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "date")
    val date: LocalDate,

    @ColumnInfo(name = "restingHeartRateBpm")
    val restingHeartRateBpm: Int? = null,

    @ColumnInfo(name = "hrvRmssdMs")
    val hrvRmssdMs: Double? = null,

    @ColumnInfo(name = "spo2AvgPct")
    val spo2AvgPct: Double? = null,

    @ColumnInfo(name = "respiratoryRateRpm")
    val respiratoryRateRpm: Double? = null,

    @ColumnInfo(name = "sourceDevice")
    val sourceDevice: String = "Health Connect"
)
