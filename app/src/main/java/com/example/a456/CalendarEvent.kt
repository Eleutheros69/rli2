package com.example.a456

import java.util.*

data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startTime: String,
    val endTime: String,
    val location: String,
    val color: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val hasReminder: Boolean = false
)