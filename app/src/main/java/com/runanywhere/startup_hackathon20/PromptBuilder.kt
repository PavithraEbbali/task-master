package com.runanywhere.startup_hackathon20

import java.time.LocalDate

object PromptBuilder {

    const val TASK_EXTRACTION_SCHEMA = """{
  "type": "object",
  "properties": {
    "tasks": {
      "type": "array",
      "items": {
        "type": "object",
        "properties": {
          "id": {"type": "string"},
          "description": {"type": "string"},
          "priority": {"type": "string", "enum": ["high", "medium", "low"]},
          "category": {"type": "string"},
          "dueDate": {"type": "string"},
          "status": {"type": "string", "enum": ["pending", "in_progress", "completed"]},
          "dependencies": {"type": "array", "items": {"type": "string"}}
        },
        "required": ["id", "description", "priority", "category", "status"]
      }
    }
  },
  "required": ["tasks"]
}"""

    fun buildTaskExtractionPrompt(userInput: String): String {
        val today = DateHelper.getTodayIso()
        val tomorrow = DateHelper.getTomorrowIso()
        val nextWeek = DateHelper.getNextWeekIso()
        val nextMonday = DateHelper.getNextMondayIso()

        return """You are a task extraction AI assistant. Extract structured tasks from the following user input.

Current date: $today

Instructions:
- Extract ALL tasks mentioned in the input
- For each task, set "description" to a clear, human-readable summary (NEVER null)
- Generate unique IDs like task_1, task_2, task_3, etc.
- Infer priority from context: urgent/ASAP/important = "high", soon/this week = "medium", eventually/someday = "low"
- Categorize tasks logically: work, personal, shopping, health, finance, etc.
- Parse dates intelligently: 
  * "today" = $today
  * "tomorrow" = $tomorrow
  * "next week" = $nextWeek
  * "Monday" = $nextMonday
  * "day after tomorrow" = ${DateHelper.getDayAfterTomorrowIso()}
  * If no date mentioned, set dueDate to null
- Identify dependencies from phrases like "before X", "after Y", "once Z is done"
- Default status is always "pending"

User Input:
"$userInput"

Return ONLY a single JSON object that strictly follows the schema above.
Do NOT include any explanations, markdown, or text outside the JSON."""
    }
}
