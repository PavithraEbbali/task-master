# Task Master – Voice to Task Manager

Task Master is an Android app that turns natural speech into structured tasks using on‑device AI, stores them in a local database, visualizes them on a calendar, and sends daily reminder notifications.

## What This App Does

Task Master lets a user:

- Press a microphone button and speak freely about upcoming tasks.
- Transcribe speech to text using Android’s `SpeechRecognizer`.
- Use an LLM (via RunAnywhere SDK + Groq API) to extract clean, structured tasks (description, priority, category, due date, status).
- Save tasks in a local Room database.
- View tasks in two ways:
    - View extracted tasks on the home screen immediately after recording.
    - Browse all tasks by date in the **Task History** screen with a calendar.

- Get a daily notification summarizing today’s and overdue tasks, plus a test button to trigger the reminder immediately.

## Core Features

### Voice‑first task capture

- Long, natural sentences are converted into multiple structured tasks.
- Uses Android `SpeechRecognizer` and a custom LLM prompt.

### On‑device + cloud AI

- RunAnywhere SDK initializes and manages a local Qwen 2.5 model for task understanding.
- Groq API is used to generate JSON describing tasks from the transcription.

### Structured task storage (Room)

- `TaskEntity` table with fields such as `description`, `priority`, `category`, `dueDate` (ISO), `status`, `dependenciesJson`, `createdAt`.
- DAO queries for:
    - Tasks by due date.
    - All tasks for notification summaries.
    - Distinct due dates for calendar coloring.

### History calendar with color coding

- Implemented using `com.applandeo:material-calendar-view`.
- Colored dot indicators:
    - **Red** – Past days with tasks (overdue).
    - **Green** – Today’s tasks.
    - **Blue** – Tomorrow’s tasks.
    - **Orange** – Future days (day after tomorrow and beyond).
- Legend row explains the colors.
- Tapping a date updates the task list below to show only tasks for that day.

### Task list UI enhancements

- Priority chips (High / Medium / Low) with different colors.
- Category icons (work, personal, shopping, etc.).
- Past‑due tasks are automatically shown with strike‑through text.

### Daily reminder notifications (WorkManager)

- A `DailyReminderWorker` reads all tasks from Room and counts:
    - Tasks due today.
    - Tasks overdue (due before today).
- Shows a notification via `NotificationCompat` on a dedicated channel:
    - Title: **Task Master – Daily summary**
    - Body: “You have X task(s) today. Y task(s) are overdue.”
- Scheduled as a periodic WorkManager job running roughly once every 24 hours.
- Uses Android 13+ `POST_NOTIFICATIONS` permission for notification posting.
- Additional **Test Notification** button on the main screen enqueues a one‑time worker to trigger the reminder instantly for demo/testing.

## App Flow

### MainActivity (Home screen)

- Requests microphone and notification permissions.
- Initializes `SpeechRecognizer` and RunAnywhere model loading.
- **Record Task** button starts/stops voice capture.
- Once transcription is ready, sends it to Groq LLM, parses JSON into `Task` objects, displays them, and persists to Room.
- Shows the most recent extracted tasks in a RecyclerView.
- **View History** button opens `HistoryActivity`.
- **Test Notification** button runs `DailyReminderWorker` immediately.

### HistoryActivity (Task History)

- Shows Applandeo `CalendarView` at the top.
- Legend row with colored dots (red/green/blue/orange) and labels.
- RecyclerView below lists tasks for the currently selected date.
- On calendar day click:
    - Converts the clicked date to ISO string.
    - Loads tasks for that date from Room.
- `decorateCalendar()` queries all due dates and sets dot indicators based on temporal position (past, today, tomorrow, future).

### MyApplication

- Initializes RunAnywhere SDK, registers the Qwen model, and scans for downloaded models.
- Creates the notification channel `daily_tasks_channel` for daily reminders on Android O+.

### DailyReminderWorker

- Background worker used for:
    - Periodic 24‑hour reminders.
    - One‑time **Test Notification** trigger.
- Executes entirely off the main thread using WorkManager’s worker API.

## Key Files

- `MyApplication.kt` – Application class; initializes RunAnywhere SDK and creates the notification channel.
- `MainActivity.kt` – Voice capture, LLM integration, main task list UI, history navigation, daily reminder scheduling, and test notification button.
- `HistoryActivity.kt` – Calendar‑based task history with color‑coded dots and click‑to‑filter behavior.
- `Task.kt`, `TaskList.kt` – Data models for tasks returned by the LLM.
- `TaskEntity.kt`, `TaskDao.kt`, `TaskDatabase.kt` – Room entities, DAO, and database singleton.
- `TasksAdapter.kt` – RecyclerView adapter for displaying tasks with priority chips, category icons, and strike‑through for past tasks.
- `DailyReminderWorker.kt` – WorkManager worker that reads tasks from Room and posts a daily summary notification.
- `PromptBuilder.kt`, `GroqApiService.kt` – Prompt construction and HTTP API integration for Groq LLM.

## How to Run

### 1. Clone the repository

git clone <your-repo-url>
cd <your-repo-folder>

### 2. Open in Android Studio and run

- Open Android Studio.
- Select **File → Open** and choose the project folder.
- Click the **Run** button (green play icon).

**OR** build from command line:

./gradlew assembleDebug

### Configure API keys

- Open `app/src/main/java/com/runanywhere/startup_hackathon20/GroqApiService.kt`.
- Replace `"YOUR_GROQ_API_KEY_HERE"` with your own Groq API key from [https://console.groq.com](https://console.groq.com).

### Install and run on a physical device (recommended)

- Android 7.0 (API 24) or higher.
- Internet connection for:
    - Downloading the Qwen model via RunAnywhere.
    - Calling the Groq API.
- Sufficient storage for the model (~374 MB for Qwen 0.5B).

### First‑time steps inside the app

- Grant microphone and notification permissions when prompted.
- Wait for the app to download and load the Qwen model (status text will show progress).
- Press **🎤 RECORD TASK**, speak your tasks, and wait for extraction.
- Use **View History** to see the calendar visualization.
- Press **Test Notification** to check the daily reminder behavior immediately.

## Technologies Used

- **Kotlin** for all app code.
- **RunAnywhere SDK** for on‑device LLM model management and inference.[web:13]
- **Groq API** for cloud‑based task extraction in structured JSON.
- **Room (AndroidX)** for local persistent storage of tasks.
- **WorkManager** for reliable background daily reminders.[web:17]
- **Applandeo Material Calendar View** for modern calendar UI and event decorations.[web:2]
- **AndroidX NotificationCompat** and notification channels for user alerts.[web:18]

## Possible Future Improvements

- Store and use exact due **time** as well as date for per‑task alarms.
- Add filters for categories and priorities on both home and history screens.
- Support editing, completing, or deleting tasks from the UI.
- Sync tasks to a backend or cloud storage.
- Add multi‑language voice input and prompts.

## License

This project follows the license terms of the RunAnywhere SDK and any other libraries used. Respect all third‑party licenses and never redistribute models or SDK components beyond their allowed terms.
