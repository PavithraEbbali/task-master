package com.runanywhere.startup_hackathon20

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE dueDate = :isoDate ORDER BY createdAt DESC")
    suspend fun getTasksByDueDate(isoDate: String): List<TaskEntity>

    @Query("SELECT DISTINCT dueDate FROM tasks WHERE dueDate IS NOT NULL")
    suspend fun getAllDueDates(): List<String>

    // new non-suspend for Worker
    @Query("SELECT DISTINCT dueDate FROM tasks WHERE dueDate IS NOT NULL")
    fun getAllDueDatesSync(): List<String>

    @Query("SELECT * FROM tasks")
    fun getAllTasksSync(): List<TaskEntity>

}


