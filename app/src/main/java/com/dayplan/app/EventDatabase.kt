package com.dayplan.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class EventDatabase(context: Context) :
    SQLiteOpenHelper(context, "dayplan.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                notes TEXT NOT NULL,
                start_time INTEGER NOT NULL,
                reminder_minutes INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS events")
        onCreate(db)
    }

    fun insert(event: Event): Long {
        val values = ContentValues().apply {
            put("title", event.title)
            put("notes", event.notes)
            put("start_time", event.startTimeMillis)
            put("reminder_minutes", event.reminderMinutes)
        }
        return writableDatabase.insert("events", null, values)
    }

    fun update(event: Event): Int {
        val values = ContentValues().apply {
            put("title", event.title)
            put("notes", event.notes)
            put("start_time", event.startTimeMillis)
            put("reminder_minutes", event.reminderMinutes)
        }
        return writableDatabase.update("events", values, "id=?", arrayOf(event.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("events", "id=?", arrayOf(id.toString()))
    }

    fun allEvents(): List<Event> {
        val events = mutableListOf<Event>()
        readableDatabase.query(
            "events", null, null, null, null, null, "start_time ASC"
        ).use { cursor ->
            val id = cursor.getColumnIndexOrThrow("id")
            val title = cursor.getColumnIndexOrThrow("title")
            val notes = cursor.getColumnIndexOrThrow("notes")
            val startTime = cursor.getColumnIndexOrThrow("start_time")
            val reminder = cursor.getColumnIndexOrThrow("reminder_minutes")
            while (cursor.moveToNext()) {
                events += Event(
                    cursor.getLong(id),
                    cursor.getString(title),
                    cursor.getString(notes),
                    cursor.getLong(startTime),
                    cursor.getInt(reminder)
                )
            }
        }
        return events
    }
}
