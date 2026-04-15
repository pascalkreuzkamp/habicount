# Habicount: Adaptive Habit Tracker

Habicount is an Android habit-tracking app designed to make daily habit and training logging fast, consistent, and adaptive. It combines lightweight manual tracking with autoregulation strategies so users can progress steadily without excessive planning overhead.

## Vision

The app focuses on three core principles:

- Low friction: logging should be quick and effortless.
- Adaptive intelligence: daily goals are adjusted automatically based on recent performance and readiness.
- Flexible planning: support both fixed weekday routines and interval-based schedules.

## Key Features

### Dashboard (Single-Screen Workflow)

The dashboard acts as the operational center of the app:

- Day navigation using horizontal swipes and arrow controls.
- Weekly progress ring based on active training days.
- Built-in statistics, including:
  - Annual consistency heatmap.
  - 14-day volume trend chart.
  - Current active-day streak.
- Daily activity list for the selected date.

### Flexible Scheduling

Habicount supports two schedule models:

- Weekday schedule: assign specific days (for example, Monday/Wednesday/Friday) for fixed routines.
- Interval schedule: repeat activities every X days for rotating programs.

### Autoregulation

The training logic adapts to user state and progress:

- Daily readiness check (for example: Strong, Normal, Tired).
- Dynamic targets based on recent performance:
  - Volume target via moving weighted average (MWMA) of recent days.
  - Intensity progression using double-progression logic.
  - Readiness-based adjustment (for example, reduced target on low-readiness days).

### Data Model Highlights

- `ExerciseCategory`: base exercise entity (for example, push-ups) with schedule data (`scheduledDayMask` or `repetitionRate`).
- `ExerciseVariation`: specific exercise variant with difficulty.
- `UserProgress`: per-category progress state (target, reps per set, and related metrics).
- `WorkoutSet`: a completed set entry.

## Technology Stack

Habicount is built as Android application with:

- Kotlin
- Jetpack Compose (Material 3)
- MVVM architecture
- Room (SQLite) with migrations
- Hilt for dependency injection
- Kotlin Coroutines and Flow
- WorkManager for scheduled daily updates
- Jetpack Navigation Compose

## Setup

### Prerequisites

- Android Studio Ladybug or newer
- JDK 17
- Android SDK API level 35 (or compatible)

### Build and Run

```bash
git clone <repository-url>
cd habicount
./gradlew installDebug
```

## Development Status

### Completed

- Core data model and Room database
- Dashboard UI and navigation
- Add/edit activity flows (Material 3 dialogs)
- Weekday and interval scheduling
- Statistics (heatmap and trends)
- Autoregulation (readiness input and target adjustment)
- Database migrations
- NFC integration for quick logging
- Extended gamification mechanics

### Planned

- Cloud backup and sync

