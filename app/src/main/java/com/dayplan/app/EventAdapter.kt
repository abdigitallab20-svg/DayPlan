package com.dayplan.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class EventAdapter(
    private val events: MutableList<Event>,
    private val onClick: (Event) -> Unit
) : RecyclerView.Adapter<EventAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.eventTitle)
        val date: TextView = view.findViewById(R.id.eventDate)
        val notes: TextView = view.findViewById(R.id.eventNotes)
        val reminder: TextView = view.findViewById(R.id.eventReminder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = events.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val event = events[position]
        holder.title.text = event.title
        holder.date.text = dateFormat.format(event.startTimeMillis)
        holder.notes.text = event.notes.ifBlank { "No notes" }
        holder.notes.visibility = if (event.notes.isBlank()) View.GONE else View.VISIBLE
        holder.reminder.text = reminderLabel(event.reminderMinutes)
        holder.itemView.setOnClickListener { onClick(event) }
    }

    fun replace(newEvents: List<Event>) {
        events.clear()
        events.addAll(newEvents)
        notifyDataSetChanged()
    }

    private fun reminderLabel(minutes: Int): String = when (minutes) {
        0 -> "At start"
        5 -> "5 min before"
        15 -> "15 min before"
        30 -> "30 min before"
        60 -> "1 hour before"
        1440 -> "1 day before"
        else -> "$minutes min before"
    }
}
