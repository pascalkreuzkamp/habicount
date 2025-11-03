package com.example.repcount.data

@kotlinx.serialization.Serializable // Hinzufügen
enum class ActivityType {
    REPETITION, // Standard Wiederholungen
    WEIGHTED,   // Wiederholungen mit Gewicht
    TIME        // Zeitbasierte Dauer (z.B. in Sekunden)
}