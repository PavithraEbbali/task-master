package com.runanywhere.startup_hackathon20

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val dbId: Long = 0,
    val id: String,
    val description: String?,
    val priority: String?,
    val category: String?,
    val dueDate: String?,      // ISO date
    val status: String?,
    val dependenciesJson: String?,  // store list as JSON string
    val createdAt: Long        // System.currentTimeMillis()
)
