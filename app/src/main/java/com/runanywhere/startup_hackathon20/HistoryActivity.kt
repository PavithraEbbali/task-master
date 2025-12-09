package com.runanywhere.startup_hackathon20

import android.os.Bundle
import com.applandeo.materialcalendarview.CalendarView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import com.applandeo.materialcalendarview.listeners.OnDayClickListener
import com.applandeo.materialcalendarview.EventDay
import java.time.LocalDate
import android.graphics.Color



class HistoryActivity : AppCompatActivity() {

    private lateinit var calendarView: CalendarView
    private lateinit var historyRecyclerView: RecyclerView
    private lateinit var adapter: TasksAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        calendarView = findViewById(R.id.calendarView)
        historyRecyclerView = findViewById(R.id.historyRecyclerView)

        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TasksAdapter(emptyList())
        historyRecyclerView.adapter = adapter

        val todayIso = DateHelper.getTodayIso()
        loadTasksForDate(todayIso)

        calendarView.setOnDayClickListener(object : OnDayClickListener {
            override fun onDayClick(eventDay: EventDay) {
                val calendar = eventDay.calendar
                val localDate = calendar.time.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                val iso = localDate.toString()
                loadTasksForDate(iso)
            }
        })

        decorateCalendar()
    }


    private fun loadTasksForDate(isoDate: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = TaskDatabase.getInstance(this@HistoryActivity).taskDao()
            val entities = dao.getTasksByDueDate(isoDate)
            val tasks = entities.map { e ->
                Task(
                    id = e.id,
                    description = e.description,
                    priority = e.priority,
                    category = e.category,
                    dueDate = e.dueDate,
                    status = e.status,
                    dependencies = emptyList()
                )
            }
            withContext(Dispatchers.Main) {
                adapter.updateTasks(tasks)
            }
        }
    }

    private fun decorateCalendar() {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = TaskDatabase.getInstance(this@HistoryActivity).taskDao()
            val allDates = dao.getAllDueDates()

            val today = LocalDate.now()
            val tomorrow = today.plusDays(1)
            val dayAfterTomorrow = today.plusDays(2)

            val events = mutableListOf<EventDay>()

            allDates.forEach { isoDate ->
                try {
                    val taskDate = LocalDate.parse(isoDate)
                    val calendar = java.util.Calendar.getInstance()
                    calendar.set(taskDate.year, taskDate.monthValue - 1, taskDate.dayOfMonth)

                    val iconRes = when {
                        taskDate.isBefore(today) -> R.drawable.dot_red
                        taskDate.isEqual(today) -> R.drawable.dot_green
                        taskDate.isEqual(tomorrow) -> R.drawable.dot_blue
                        taskDate.isEqual(dayAfterTomorrow) || taskDate.isAfter(dayAfterTomorrow) ->
                            R.drawable.dot_orange
                        else -> R.drawable.dot_red
                    }

                    events.add(EventDay(calendar, iconRes))
                } catch (_: Exception) {
                }
            }

            withContext(Dispatchers.Main) {
                calendarView.setEvents(events)
            }
        }
    }


}
