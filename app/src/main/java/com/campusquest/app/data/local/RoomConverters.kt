package com.campusquest.app.data.local

import androidx.room.TypeConverter
import com.campusquest.app.domain.model.TaskStatus

class RoomConverters {
    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(raw: String): TaskStatus = TaskStatus.valueOf(raw)

    @TypeConverter
    fun fromIntSet(indices: Set<Int>): String =
        indices.sorted().joinToString(separator = ",")

    @TypeConverter
    fun toIntSet(raw: String): Set<Int> {
        if (raw.isBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
    }
}
