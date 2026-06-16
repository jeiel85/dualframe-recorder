package com.dualframe.recorder.domain

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "recording_sessions")
data class RecordingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long,
    val originalPath: String,
    val landscapePath: String?,
    val portraitPath: String?,
    val resolution: String, // e.g., "1080p", "720p"
    val fps: Int, // e.g., 30, 60
    val isExported: Boolean = false
) : Serializable

