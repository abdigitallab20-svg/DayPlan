package com.dayplan.app

data class Event(
    val id: Long = 0,
    val title: String,
    val notes: String,
    val startTimeMillis: Long,
    val reminderMinutes: Int
) {
    val reminderTimeMillis: Long
        get() = startTimeMillis - reminderMinutes * 60_000L
}
