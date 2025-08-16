package com.example.rozvrhnotif.data

data class ScheduleEntry(
    val id: Long = System.currentTimeMillis(),
    val subject: String,
    val location: String,
    /** 1 = Pondělí ... 7 = Neděle */
    val dayOfWeek: Int,
    /** začátek v minutách od půlnoci (např. 8:15 = 495) */
    val startMinutes: Int,
    /** konec v minutách od půlnoci */
    val endMinutes: Int,
    /** kolik minut předem poslat notifikaci (default 10) */
    val notifyMinutesBefore: Int = 10
)
