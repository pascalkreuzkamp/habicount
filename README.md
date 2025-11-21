# Adaptive Rep-Counter App v2.0

## 1. Vision & Konzept

**Ziel:** Eine minimalistische, aber mächtige App, die nicht nur Wiederholungen zählt, sondern den gesamten Prozess des Gewohnheitsaufbaus ("Habit Building") unterstützt. Sie kombiniert manuelles Tracking mit intelligenter Automatisierung und Autoregulation, um den Nutzer optimal zu fordern, ohne ihn zu überfordern.

**Kernprinzipien:**
*   **Reibungslosigkeit:** Das Protokollieren muss extrem einfach sein.
*   **Intelligenz:** Die App passt Ziele dynamisch an (Autoregulation).
*   **Flexibilität:** Unterstützung für verschiedene Trainingsarten (Wiederholungen, Zeit, Gewicht) und Zeitpläne (Wochentage, Intervalle).

---

## 2. Features & Funktionalität

### 2.1. Dashboard (Single-Screen Design)
Das Dashboard ist die Zentrale der App. Es bietet:
*   **Kalender-Navigation:** Wischen Sie nach links/rechts oder nutzen Sie die Pfeile, um zwischen Tagen zu navigieren.
*   **Wochen-Fortschritt:** Ein Ring-Indikator zeigt den Fortschritt der aktuellen Woche basierend auf "aktiven Tagen" (Tage mit Training).
*   **Integrierte Statistiken:**
    *   **Heatmap:** Visualisiert die Konsistenz über das Jahr.
    *   **Trend-Chart:** Zeigt das Volumen der letzten 14 Tage.
    *   **Streak:** Zählt die ununterbrochene Serie aktiver Tage.
*   **Aktivitäts-Liste:** Alle geplanten Übungen für den gewählten Tag.

### 2.2. Flexibles Scheduling
Die App unterstützt zwei Arten der Planung:
*   **Wochentage (Standard):** Wählen Sie spezifische Tage (z.B. Mo, Mi, Fr). Ideal für feste Routinen.
*   **Intervall:** Wiederholung alle X Tage (z.B. alle 3 Tage). Ideal für rotierende Pläne.

### 2.3. Autoregulation (The Brain)
Die App passt sich dem Nutzer an:
*   **Daily Readiness:** Morgendliche Abfrage der Tagesform ("Stark", "Normal", "Müde").
*   **Dynamische Ziele:**
    *   **Volumen (MWMA):** Das Tagesziel basiert auf dem gewichteten Durchschnitt der letzten 10 Tage.
    *   **Intensität (Double Progression):** Automatische Steigerung der Wiederholungen/Gewichte bei Zielerreichung.
    *   **Anpassung:** Die Tagesform modifiziert das Tagesziel (z.B. -15% bei Müdigkeit).

### 2.4. Datenmodell
*   **ExerciseCategory:** Die Basis-Übung (z.B. "Liegestütze"). Enthält den Zeitplan (`scheduledDayMask` oder `repetitionRate`).
*   **ExerciseVariation:** Spezifische Variante (z.B. "Diamant-Liegestütze") mit Schwierigkeitsgrad.
*   **UserProgress:** Speichert den aktuellen Fortschritt (Ziel, Reps/Set) pro Kategorie.
*   **WorkoutSet:** Ein absolvierter Satz.

---

## 3. Technologiestack & Architektur

Die App ist als moderne Android-Anwendung konzipiert:

*   **Sprache:** Kotlin
*   **UI:** Jetpack Compose (Material 3)
*   **Architektur:** MVVM (Model-View-ViewModel)
*   **Datenbank:** Room (SQLite) mit Migrationen
*   **Dependency Injection:** Hilt
*   **Asynchronität:** Kotlin Coroutines & Flow
*   **Hintergrundjobs:** WorkManager (für tägliche Updates)
*   **Navigation:** Jetpack Navigation Compose

---

## 4. Setup & Installation

1.  **Voraussetzungen:**
    *   Android Studio Ladybug oder neuer.
    *   JDK 17.
    *   Android SDK API Level 35 (oder kompatibel).

2.  **Projekt klonen:**
    ```bash
    git clone <repository-url>
    cd habicount
    ```

3.  **Bauen & Ausführen:**
    ```bash
    ./gradlew installDebug
    ```

---

## 5. Entwicklungsstatus

**Abgeschlossen:**
- [x] Grundlegendes Datenmodell & Datenbank
- [x] Dashboard UI & Navigation
- [x] Hinzufügen/Bearbeiten von Aktivitäten (Material 3 Dialoge)
- [x] Wochentags- & Intervall-Planung
- [x] Statistiken (Heatmap, Trends)
- [x] Autoregulation (Readiness Dialog, Ziel-Anpassung)
- [x] Datenbank-Migrationen

**Geplant:**
- [ ] NFC-Integration für schnelles Loggen
- [ ] Erweiterte Gamification
- [ ] Cloud-Backup / Sync

---

*Erstellt mit Antigravity.*
