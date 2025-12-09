package com.runanywhere.startup_hackathon20

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.runanywhere.sdk.public.RunAnywhere
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.runanywhere.sdk.public.extensions.listAvailableModels
import kotlinx.coroutines.flow.collect
import com.runanywhere.startup_hackathon20.GroqApiService
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.TimeUnit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager



private lateinit var historyButton: Button

private lateinit var tasksRecyclerView: RecyclerView
private lateinit var tasksAdapter: TasksAdapter

private var loadedModelId: String? = null

class MainActivity : AppCompatActivity() {

    private val TAG = "TaskMaster"
    private val RECORD_AUDIO_PERMISSION_CODE = 101

    private var isRecording = false
    private var speechRecognizer: SpeechRecognizer? = null

    private lateinit var statusText: TextView
    private lateinit var recordButton: Button
    private lateinit var transcriptionText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        recordButton = findViewById(R.id.recordButton)
        transcriptionText = findViewById(R.id.transcriptionText)
        historyButton = findViewById(R.id.historyButton)
        scheduleDailyReminder()

        historyButton.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        val testNotificationButton: Button = findViewById(R.id.testNotificationButton)
        testNotificationButton.setOnClickListener {
            testNotificationNow()
        }


        checkAndRequestPermissions()
        initializeSpeechRecognizer()
        setupRecordButton()
        ensureModelLoaded()
        tasksRecyclerView = findViewById(R.id.tasksRecyclerView)
        tasksRecyclerView.layoutManager = LinearLayoutManager(this)
        tasksAdapter = TasksAdapter(emptyList())
        tasksRecyclerView.adapter = tasksAdapter

        Log.d(TAG, "MainActivity initialized")


    }

    private fun checkAndRequestPermissions() {
        // Microphone
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                RECORD_AUDIO_PERMISSION_CODE
            )
        } else {
            statusText.text = "Ready to record tasks!"
        }

        // Notifications (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    102
                )
            }
        }
    }


    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == RECORD_AUDIO_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                statusText.text = "Ready! Tap to record."
                initializeSpeechRecognizer()
                Toast.makeText(this, "Microphone permission granted", Toast.LENGTH_SHORT).show()
            } else {
                statusText.text = "Microphone permission required"
                recordButton.isEnabled = false
            }
        }
    }

    private fun initializeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition not available on this device"
            recordButton.isEnabled = false
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "Ready for speech")
            }

            override fun onBeginningOfSpeech() {
                Log.d(TAG, "Speech started")
                runOnUiThread { transcriptionText.text = "Listening..." }
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                Log.d(TAG, "Speech ended")
                runOnUiThread { statusText.text = "Processing..." }
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "No speech detected. Please try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "No speech input. Please speak louder."
                    SpeechRecognizer.ERROR_NETWORK ->
                        "Network error. Try again."
                    else -> "Error occurred. Please try again."
                }
                Log.e(TAG, "Speech error: $error - $msg")
                runOnUiThread {
                    statusText.text = msg
                    transcriptionText.text = ""
                    resetRecordingState()
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResults(results: Bundle?) {
                val matches =
                    results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val text = matches[0]
                    Log.d(TAG, "Final transcription: $text")
                    runOnUiThread {
                        transcriptionText.text = text
                        statusText.text = "Voice captured! Extracting tasks..."
                    }
                    // 🔥 Milestone 5: send transcription to LLM
                    processWithLLM(text)
                }
                resetRecordingState()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches =
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    runOnUiThread { transcriptionText.text = matches[0] + "..." }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        Log.d(TAG, "SpeechRecognizer initialized")
    }

    private fun setupRecordButton() {
        recordButton.setOnClickListener {
            if (!isRecording) startRecording() else stopRecording()
        }
    }

    private fun startRecording() {
        isRecording = true
        recordButton.text = "⏹️ STOP RECORDING"
        statusText.text = "Recording... Speak your tasks!"
        transcriptionText.text = "Listening..."

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.startListening(intent)
        Log.d(TAG, "Started listening")
    }

    private fun stopRecording() {
        speechRecognizer?.stopListening()
        Log.d(TAG, "Stopped listening")
        resetRecordingState()
    }

    private fun resetRecordingState() {
        isRecording = false
        recordButton.text = "🎤 RECORD TASK"
    }

    // 🔥 LLM integration


    private fun ensureModelLoaded() {
        // Disable button until model ready
        recordButton.isEnabled = false
        statusText.text = "Loading AI model..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val models = listAvailableModels()
                val qwen = models.firstOrNull { it.name.contains("Qwen", ignoreCase = true) }

                if (qwen == null) {
                    Log.e(TAG, "No Qwen model found")
                    withContext(Dispatchers.Main) {
                        statusText.text = "Model not found"
                        recordButton.isEnabled = false
                    }
                    return@launch
                }

                Log.d(TAG, "Found model: ${qwen.name}, isDownloaded=${qwen.isDownloaded}")

                // Download if needed
                if (!qwen.isDownloaded) {
                    withContext(Dispatchers.Main) {
                        statusText.text = "Downloading AI model (374MB)..."
                    }

                    RunAnywhere.downloadModel(qwen.id).collect { progress ->
                        val pct = (progress * 100).toInt()
                        Log.d(TAG, "Download: $pct%")
                        withContext(Dispatchers.Main) {
                            statusText.text = "Downloading: $pct%"
                        }
                    }
                }

                // Load model
                withContext(Dispatchers.Main) {
                    statusText.text = "Loading model into memory..."
                }

                val success = RunAnywhere.loadModel(qwen.id)
                Log.d(TAG, "loadModel returned: $success")

                if (success) {
                    loadedModelId = qwen.id
                    Log.d(TAG, "Loaded modelId set to $loadedModelId")


                }


                // Wait a bit for SDK to fully initialize
                kotlinx.coroutines.delay(2000)

                withContext(Dispatchers.Main) {
                    if (success) {
                        recordButton.isEnabled = true
                        statusText.text = "Ready to record tasks!"
                        Toast.makeText(this@MainActivity, "AI ready!", Toast.LENGTH_LONG).show()
                    } else {
                        statusText.text = "Model failed to load"
                        recordButton.isEnabled = false
                        Toast.makeText(this@MainActivity, "Model load failed", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Model load exception: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    statusText.text = "Model error: ${e.message}"
                    recordButton.isEnabled = false
                }
            }
        }
    }


    private fun processWithLLM(transcription: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Building prompt for cloud LLM...")
                val prompt = PromptBuilder.buildTaskExtractionPrompt(transcription)

                withContext(Dispatchers.Main) {
                    statusText.text = "AI is extracting tasks..."
                }

                // Call Groq cloud LLM
                val rawResponse = GroqApiService.generateTasksJson(prompt)
                Log.d(TAG, "Cloud LLM raw response:\n$rawResponse")

                withContext(Dispatchers.Main) {
                    parseAndDisplayTasks(rawResponse)
                }
            } catch (e: Exception) {
                Log.e(TAG, "LLM error: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    statusText.text = "Error extracting tasks."
                    Toast.makeText(
                        this@MainActivity,
                        "Failed to extract tasks: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }




    private fun parseAndDisplayTasks(jsonString: String) {
        try {
            Log.d(TAG, "Parsing JSON:\n$jsonString")

            val gson = Gson()
            val taskList = gson.fromJson(jsonString, TaskList::class.java)

            Log.d(TAG, "Parsed ${taskList.tasks.size} tasks")
            taskList.tasks.forEach { t ->
                Log.d(TAG, "- ${t.description} [${t.priority}] due=${t.dueDate}")
            }

            statusText.text = "Found ${taskList.tasks.size} tasks!"
            showTaskSummary(taskList.tasks)
            saveTasksToDatabase(taskList.tasks)

        } catch (e: Exception) {
            Log.e(TAG, "JSON parsing failed: ${e.message}", e)
            statusText.text = "Could not parse tasks."
            Toast.makeText(
                this,
                "AI output was not valid JSON. Try again speaking clearly.",
                Toast.LENGTH_LONG
            ).show()
        }
    }


    private fun saveTasksToDatabase(tasks: List<Task>) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TaskDatabase.getInstance(this@MainActivity).taskDao()
                val entities = tasks.map { t ->
                    TaskEntity(
                        id = t.id,
                        description = t.description,
                        priority = t.priority,
                        category = t.category,
                        dueDate = t.dueDate,
                        status = t.status,
                        dependenciesJson = Gson().toJson(t.dependencies ?: emptyList<String>()),
                        createdAt = System.currentTimeMillis()
                    )
                }
                dao.insertTasks(entities)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save tasks: ${e.message}", e)
            }
        }
    }




    private fun showTaskSummary(tasks: List<Task>) {
        if (tasks.isEmpty()) {
            transcriptionText.text = "No tasks detected from your sentence."
            tasksAdapter.updateTasks(emptyList())
            return
        }

        transcriptionText.text = "✨ Extracted ${tasks.size} task${if (tasks.size > 1) "s" else ""}!"
        tasksAdapter.updateTasks(tasks)
    }

    private fun scheduleDailyReminder() {
        val workRequest = PeriodicWorkRequestBuilder<DailyReminderWorker>(
            24, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(
                "daily_task_reminder",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
    }

    private fun testNotificationNow() {
        // Run the worker immediately (one-time)
        val testRequest = androidx.work.OneTimeWorkRequestBuilder<DailyReminderWorker>().build()
        WorkManager.getInstance(this).enqueue(testRequest)
        Toast.makeText(this, "Checking tasks... notification coming soon", Toast.LENGTH_SHORT).show()
    }






    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }
}
