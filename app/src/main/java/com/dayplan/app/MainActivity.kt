package com.dayplan.app

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var database: EventDatabase
    private lateinit var adapter: EventAdapter
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        database = EventDatabase(this)

        emptyView = findViewById(R.id.emptyView)
        val recycler = findViewById<RecyclerView>(R.id.eventList)
        adapter = EventAdapter(mutableListOf()) { showEditor(it) }
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<FloatingActionButton>(R.id.addEvent).setOnClickListener {
            showEditor(null)
        }
        requestNotificationPermission()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::database.isInitialized) refresh()
    }

    private fun refresh() {
        val events = database.allEvents()
        adapter.replace(events)
        emptyView.visibility = if (events.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showEditor(existing: Event?) {
        val view = layoutInflater.inflate(R.layout.dialog_event, null)
        val title = view.findViewById<EditText>(R.id.eventTitleInput)
        val notes = view.findViewById<EditText>(R.id.eventNotesInput)
        val dateButton = view.findViewById<TextView>(R.id.eventDateButton)
        val timeButton = view.findViewById<TextView>(R.id.eventTimeButton)
        val reminder = view.findViewById<AutoCompleteTextView>(R.id.reminderInput)

        val calendar = Calendar.getInstance()
        if (existing != null) {
            title.setText(existing.title)
            notes.setText(existing.notes)
            calendar.timeInMillis = existing.startTimeMillis
        } else {
            calendar.add(Calendar.HOUR_OF_DAY, 1)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
        }

        val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        fun updateDateTime() {
            dateButton.text = dateFormat.format(calendar.time)
            timeButton.text = timeFormat.format(calendar.time)
        }
        updateDateTime()

        val reminders = listOf("At start", "5 min before", "15 min before", "30 min before", "1 hour before", "1 day before")
        reminder.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, reminders))
        reminder.setText(reminderLabel(existing?.reminderMinutes ?: 15), false)

        dateButton.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setSelection(calendar.timeInMillis)
                .build()
            picker.addOnPositiveButtonClickListener { millis ->
                val selected = Calendar.getInstance().apply { timeInMillis = millis }
                calendar.set(Calendar.YEAR, selected.get(Calendar.YEAR))
                calendar.set(Calendar.MONTH, selected.get(Calendar.MONTH))
                calendar.set(Calendar.DAY_OF_MONTH, selected.get(Calendar.DAY_OF_MONTH))
                updateDateTime()
            }
            picker.show(supportFragmentManager, "date")
        }
        timeButton.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(calendar.get(Calendar.HOUR_OF_DAY))
                .setMinute(calendar.get(Calendar.MINUTE))
                .build()
            picker.addOnPositiveButtonClickListener {
                calendar.set(Calendar.HOUR_OF_DAY, picker.hour)
                calendar.set(Calendar.MINUTE, picker.minute)
                calendar.set(Calendar.SECOND, 0)
                updateDateTime()
            }
            picker.show(supportFragmentManager, "time")
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "New schedule" else "Edit schedule")
            .setView(view)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .apply {
                if (existing != null) setNeutralButton("Delete") { _, _ ->
                    ReminderScheduler.cancel(this@MainActivity, existing.id)
                    database.delete(existing.id)
                    refresh()
                }
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val eventTitle = title.text.toString().trim()
                if (eventTitle.isEmpty()) {
                    title.error = "Enter a title"
                    return@setOnClickListener
                }
                val minutes = reminderMinutes(reminder.text.toString())
                val event = Event(
                    id = existing?.id ?: 0,
                    title = eventTitle,
                    notes = notes.text.toString().trim(),
                    startTimeMillis = calendar.timeInMillis,
                    reminderMinutes = minutes
                )
                val eventId = if (existing == null) database.insert(event) else {
                    ReminderScheduler.cancel(this, existing.id)
                    database.update(event)
                    existing.id
                }
                ReminderScheduler.schedule(this, event.copy(id = eventId))
                dialog.dismiss()
                refresh()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (!alarmManager.canScheduleExactAlarms()) showExactAlarmPrompt()
                }
            }
        }
        dialog.show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                100
            )
        }
    }

    private fun showExactAlarmPrompt() {
        AlertDialog.Builder(this)
            .setTitle("Allow exact alarms")
            .setMessage("DayPlan needs exact alarm access so reminders arrive on time.")
            .setPositiveButton("Open settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun reminderMinutes(label: String): Int = when (label) {
        "At start" -> 0
        "5 min before" -> 5
        "15 min before" -> 15
        "30 min before" -> 30
        "1 hour before" -> 60
        "1 day before" -> 1440
        else -> 15
    }

    private fun reminderLabel(minutes: Int): String = when (minutes) {
        0 -> "At start"
        5 -> "5 min before"
        15 -> "15 min before"
        30 -> "30 min before"
        60 -> "1 hour before"
        1440 -> "1 day before"
        else -> "15 min before"
    }
}
