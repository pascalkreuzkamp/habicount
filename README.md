# Habicount

Habicount is an Android app for tracking daily habits and bodyweight training. I built it because I wanted logging a set to take one tap, and I wanted the daily targets to adjust themselves instead of me rewriting a training plan every few weeks.

## Features

**Dashboard.** One screen shows the selected day: the planned activities with their progress, a weekly progress ring, the current streak, a yearly heatmap and a 14 day volume chart. Swipe or use the arrows to move between days. Sets can also be added to past days.

**Scheduling.** An activity either runs on fixed weekdays (for example Monday, Wednesday and Friday) or every N days.

**Activity types.** Repetitions, repetitions with added weight, and timed holds. Timed activities start a countdown overlay and log the set when it finishes.

**Adaptive targets.** A background job recalculates the daily goal from a weighted moving average of the last ten days. When the rep target is reached consistently, the app moves to the next, harder variation of the exercise (double progression). A short readiness check each morning raises or lowers the day's goal.

**NFC tags.** Every activity has a URI like `repcount://addset?id=3` that can be written to an NFC tag. Tapping the phone on the tag logs a set in the background and shows a notification. `repcount://starttimer?id=3` starts the timer for timed activities.

**Backup.** Export and import of all data as a JSON file. Imports from older app versions are migrated to the current data model.

## Tech stack

Kotlin, Jetpack Compose with Material 3, MVVM, Room, Hilt, Coroutines and Flow, WorkManager and Navigation Compose. Charts use Vico.

The data model in short:

| Entity | Purpose |
| --- | --- |
| `ExerciseCategory` | An exercise such as push-ups, with its schedule |
| `ExerciseVariation` | A concrete variant of the exercise with a progression level |
| `UserProgress` | Current variation, reps per set and daily goal per category |
| `WorkoutSet` | One logged set |
| `GeneralActivityType`, `GeneralActivityLog` | Simple yes/no activities such as bouldering |

## Building

You need Android Studio (Ladybug or newer), JDK 17 and the Android SDK 35. The app requires Android 12 (API 31) or newer.

```bash
git clone https://github.com/pascalkreuzkamp/habicount.git
cd habicount
./gradlew installDebug
```

The package name is still `com.example.repcount` from the early prototype.

## Status

Cloud sync is not implemented yet. Use the JSON export for backups.

## License

MIT, see [LICENSE](LICENSE).
