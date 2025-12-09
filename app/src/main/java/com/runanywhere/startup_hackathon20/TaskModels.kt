package com.runanywhere.startup_hackathon20

data class TaskList(
    val tasks: List<Task>
)

data class Task(
    val id: String,
    // Use description as the main title if model does not send "title"
    val description: String?,
    val priority: String?,
    val category: String?,
    val dueDate: String?,
    val status: String?,
    val dependencies: List<String>?
)
