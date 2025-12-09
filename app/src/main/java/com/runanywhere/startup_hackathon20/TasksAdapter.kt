package com.runanywhere.startup_hackathon20

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TasksAdapter(private var tasks: List<Task>) : RecyclerView.Adapter<TasksAdapter.TaskViewHolder>() {

    class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val priorityChip: TextView = view.findViewById(R.id.priorityChip)
        val taskDescription: TextView = view.findViewById(R.id.taskDescription)
        val taskDate: TextView = view.findViewById(R.id.taskDate)
        val taskCategory: TextView = view.findViewById(R.id.taskCategory)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]

        // Priority chip
        val priority = task.priority?.uppercase() ?: "MEDIUM"
        holder.priorityChip.text = priority
        holder.priorityChip.setBackgroundColor(
            when (priority) {
                "HIGH" -> Color.parseColor("#EF5350")
                "MEDIUM" -> Color.parseColor("#FFA726")
                else -> Color.parseColor("#66BB6A")
            }
        )

        // Description
        holder.taskDescription.text = task.description ?: "Untitled task"

        // Date
        val dateDisplay = DateHelper.formatDateForDisplay(task.dueDate)
        holder.taskDate.text = "\uD83D\uDDD3️ $dateDisplay"  // 🗓️


        // Strike-through for past tasks
        val isPast = DateHelper.isPastDate(task.dueDate)
        if (isPast) {
            holder.taskDescription.paintFlags =
                holder.taskDescription.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.taskDescription.paintFlags =
                holder.taskDescription.paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }




        // Category
        val categoryIcon = when (task.category) {
            "shopping" -> "🛒"
            "work" -> "💼"
            "personal" -> "👤"
            "health" -> "🏥"
            "finance" -> "💰"
            else -> "📦"
        }
        holder.taskCategory.text = "$categoryIcon ${task.category ?: "other"}"
    }

    override fun getItemCount() = tasks.size

    fun updateTasks(newTasks: List<Task>) {
        tasks = newTasks
        notifyDataSetChanged()
    }
}
