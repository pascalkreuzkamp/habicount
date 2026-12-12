package com.example.repcount.data

@kotlinx.serialization.Serializable
enum class ActivityType {
    REPETITION, // plain repetitions
    WEIGHTED, // repetitions with added weight
    TIME // duration in seconds
}