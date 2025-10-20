# Implementierungsplan: Adaptive Rep-Counter App (v2.0)

## 1. Vision & Wissenschaftliche Grundlage

**Ziel:** Eine minimalistische App, die nicht nur Wiederholungen zählt, sondern einen Verhaltensänderungsprozess moderiert. Sie fördert den Aufbau von Bewegungsgewohnheiten ("Habit Building") durch die wissenschaftlich validierten Prinzipien von "Micro-Habits" und "Habit Stacking". Das Kernprodukt ist die Adhärenz, das Feature ist das Training.

**Kernprinzipien:**

*   **Reibungslosigkeit:** Das Protokollieren eines Satzes muss die einfachste Aktion in der App sein, um die Gewohnheitsschleife (Auslösereiz-Routine-Belohnung) zu maximieren.
*   **Intelligente Automatisierung:** Die App agiert als adaptiver Coach. Sie steuert die Progression basierend auf wissenschaftlichen Prinzipien (Progressive Überlastung, Autoregulation), um den Nutzer von manuellen Planungsentscheidungen zu entlasten.
*   **Modularität:** Die Architektur muss es erlauben, Progressions-Algorithmen und Trainingsstrategien auszutauschen, ohne die Kernanwendung zu verändern.
*   **Offenheit:** Eine klar definierte Schnittstelle für externe Trigger (NFC) ist essenziell, um das Training nahtlos in den Alltag zu integrieren.

## 2. Technologiestack & Architektur (Android Studio)

Der Stack bleibt wie in v1.0 definiert, da er für diese Komplexität ideal geeignet ist: Kotlin, MVVM, Jetpack Compose, Room, Coroutines, Hilt, WorkManager.

## 3. Detaillierte Feature-Planung & Algorithmen

### 3.1. Überarbeitetes Datenmodell (Room Entities)

Das ursprüngliche Modell ist unzureichend. Wir benötigen eine hierarchische Struktur, um die Progression in der Calisthenics abzubilden.

*   **`ExerciseCategory` (Übungskategorie)**
    *   `id: Int` (PK)
    *   `name: String` (z.B. "Pushup", "Pullup")
    *   `isActive: Boolean`
*   **`ExerciseVariation` (Übungsvariation)**
    *   `id: Int` (PK)
    *   `categoryId: Int` (FK zu `ExerciseCategory`)
    *   `name: String` (z.B. "Standard-Liegestütze", "Diamant-Liegestütze")
    *   `progressionLevel: Int` (z.B. 1 für Wand-Liegestütze, 4 für Standard, etc.)
    *   `description: String` (Kurze Anleitung)
    *   `videoUrl: String` (Optional, für spätere Features)
*   **`UserProgress` (Fortschritt des Nutzers)**
    *   `id: Int` (PK)
    *   `categoryId: Int` (FK zu `ExerciseCategory`, für welche Kategorie gilt dieser Fortschritt?)
    *   `currentVariationId: Int` (FK zu `ExerciseVariation`, die aktuelle Übung des Nutzers)
    *   `repsPerSet: Int` (Die aktuelle Wiederholungszahl im Double-Progression-Zyklus)
    *   `dailyGoal: Int` (Das für heute gültige, dynamisch berechnete Volumenziel)
*   **`WorkoutSet` (Absolviertes Set)**
    *   `id: Int` (PK)
    *   `variationId: Int` (FK zu `ExerciseVariation`)
    *   `repsCompleted: Int`
    *   `timestamp: Long`
*   **`DailyLog` (Tagesprotokoll für Autoregulation)**
    *   `id: Int` (PK)
    *   `date: Long` (Datum des Eintrags)
    *   `readiness: String` ("Stark", "Normal", "Müde")

### 3.2. Kernfunktionen (UI & Logik)

**Hauptbildschirm (Dashboard):**

*   Eine Liste der aktiven `ExerciseCategory`-Counter.
*   Jeder Eintrag zeigt:
    *   `name` der Kategorie ("Pushups").
    *   Aktuelle `ExerciseVariation` ("Level 4: Standard-Liegestütze").
    *   Kreisförmiger Fortschrittsbalken: "Heute: 30 / 50".
*   Prominenter "+"-Button, um ein Set mit den aktuellen `repsPerSet` hinzuzufügen.
*   Prominente Anzeige der "Streak" (z.B. "🔥 14 Tage").

**Autoregulations-Abfrage:**

*   Beim ersten App-Start des Tages erscheint ein unaufdringlicher Dialog: "Wie fühlst du dich heute?" mit den drei Optionen.

### 3.3. Algorithmisches Framework: Dynamische Progression

Dies ist das Herzstück der App und wird durch einen täglichen `WorkManager`-Job gesteuert.

#### 3.3.1. Algorithmus für das Tagesziel (Volumen)

**Formel:** Modifizierter gewichteter gleitender Durchschnitt (MWMA).
`DailyGoal = floor( (WMA_10-Day * ConsistencyMultiplier) + PerformanceBonus )`

**Implementierungsdetails:**

*   **`WMA_10-Day`**: Ein gewichteter gleitender Durchschnitt der Gesamtwiederholungen der letzten 10 aktiven Tage. Jüngste Tage werden stärker gewichtet (Tag 10 * 10, Tag 9 * 9, ..., Tag 1 * 1).
*   **`ConsistencyMultiplier`**: Belohnt Konsistenz. Wenn die Streak >= 5 Tage beträgt, ist der Multiplikator 1.05, ansonsten 1.0.
*   **`PerformanceBonus`**: Belohnt außergewöhnliche Anstrengung. Wenn `Reps_Gestern > DailyGoal_Gestern * 1.2`, wird ein Bonus von 5 hinzugefügt, sonst 0.
*   **`Autoregulations-Anpassung`**: Das Ergebnis dieser Formel wird täglich durch die Nutzereingabe modifiziert (siehe Tabelle).

#### 3.3.2. Algorithmus für die Satzintensität (Double Progression)

**Logikablauf:**

1.  **Definiere Ziel-Wiederholungsbereich:** Ein fester Bereich (z.B. 8-12 Wiederholungen) wird in der App-Logik hinterlegt. Bei Beginn einer neuen `ExerciseVariation` startet der Nutzer am unteren Ende (8 Reps/Set).
2.  **Progression 1 (Wiederholungen):** Wenn der Nutzer sein `dailyGoal` an einem Tag erreicht, wird `repsPerSet` am nächsten Tag um 1 erhöht (bis das Maximum des Bereichs erreicht ist).
3.  **Progression 2 (Intensität - "Level Up"):** Sobald der Nutzer sein Tagesziel mit der maximalen Wiederholungszahl des Bereichs (12) erreicht, löst das System ein "Level Up" aus:
    *   `currentVariationId` in `UserProgress` wird auf die nächste `ExerciseVariation` in der Hierarchie gesetzt.
    *   `repsPerSet` wird auf den unteren Wert des Bereichs (8) zurückgesetzt.
4.  **WICHTIG - Gekoppelte Anpassung:** Um Überlastung zu vermeiden, wird das Tagesziel für den nächsten Tag automatisch angepasst: `DailyGoal_Nach_LevelUp = MWMA * 0.90`. Diese 10%-ige Reduktion federt die höhere Intensität der neuen Übung ab.

### 3.4. Autoregulation & Ermüdungsmanagement

**Tägliche Anpassung:** Die morgendliche Nutzereingabe modifiziert die Ziele für den Tag gemäß der folgenden Logik:

| Nutzereingabe          | Anpassung Tagesziel     | Anpassung Wiederholungen/Satz      |
| :--------------------- | :---------------------- | :--------------------------------- |
| Stark & Energiegeladen | +10%                    | Ziel auf oberes Ende des Bereichs  |
| Normal                 | Keine Änderung (100%)   | Ziel auf mittleren Bereich         |
| Müde & Angeschlagen    | -15%                    | Ziel auf unteres Ende des Bereichs |

**Prädiktives Ermüdungsmanagement:** Das System analysiert die `DailyLog`-Einträge. Wenn der Nutzer 3 oder mehr Mal in 7 Tagen "Müde & Angeschlagen" meldet, wird automatisch das "Reaktive Deload"-Protokoll ausgelöst.

### 3.5. Plateau-Erkennung & Reaktiver Deload

**Algorithmische Plateau-Definition:** Ein Plateau wird erkannt, wenn zwei aufeinanderfolgende Wochen beide folgenden Kriterien erfüllen:

*   Wöchentliche Volumensteigerung < 5%.
*   Intensitätsprogression = `False` (Kein "Level Up" und keine Steigerung der `repsPerSet`).

**Automatisiertes Deload-Protokoll:**

*   **Auslöser:** Plateau-Erkennung ODER prädiktive Ermüdungs-Warnung.
*   **Dauer:** 4-tägige "Aktive Erholungsphase".
*   **Logik:**
    *   `dailyGoal` wird auf 50% des aktuellen 10-Tage-WMA gesetzt.
    *   `repsPerSet` wird temporär um 2-3 Wiederholungen reduziert.
*   **UI/UX:** Die App kommuniziert dies proaktiv: "Zeit für aktive Erholung! Konzentriere dich die nächsten 4 Tage auf perfekte Form, um stärker zurückzukommen." Dies framed den Deload als strategisches Tool, nicht als Rückschritt.

### 3.6. Datenvisualisierung für Motivation

*   **Dashboard:** Siehe 3.2.
*   **Statistik-Seite:**
    *   **Kalender-Heatmap:** Die wichtigste Visualisierung. Jeder Tag des Jahres wird basierend auf dem absolvierten Volumen eingefärbt. Dient als starker visueller Trigger, die "Kette nicht zu brechen". \[Image einer GitHub-Beitrags-Heatmap]
    *   **Gesamtvolumen-Trend:** Liniendiagramm, das das wöchentliche Gesamtvolumen anzeigt.
    *   **Kraftlevel-Fortschritt:** Eine visuelle Zeitleiste, die anzeigt, wann ein Nutzer von einer `ExerciseVariation` zur nächsten aufgestiegen ist.
    *   **Woche-zu-Woche-Vergleich:** Balkendiagramm, das das Volumen der aktuellen Woche mit den vier vorherigen vergleicht, inklusive prozentualer Veränderung.
*   **Motivierende Nachrichten:** Automatisch generierte Pop-ups bei Meilensteinen ("Neuer Rekord! Du hast 15% mehr als an deinem bisher besten Tag geleistet!").

### 3.7. NFC-Konnektivität

Die Implementierung bleibt wie in v1.0 geplant (via `BroadcastReceiver`), ist aber jetzt noch mächtiger, da ein Scan einen Satz der aktuell relevanten Übungsvariation hinzufügt.

## 4. Struktur & Modularität

**Strategy Pattern:** Die Implementierung der Algorithmen (MWMA, Double Progression) erfolgt über Interfaces (`VolumeStrategy`, `IntensityStrategy`), um sie austauschbar zu machen. Hilt injiziert die konkreten Implementierungen in den `WorkManager`-Job.

## 5. Implementierungsphasen

### Phase 1: Datenmodell & UI-Grundlagen (1 Woche)
*   Die Room-Datenbank mit den neuen Entities und DAOs aufsetzen.
*   Den Hauptbildschirm mit Dummy-Daten entwickeln.

### Phase 2: Statische Logik & Visualisierung (1.5 Wochen)
*   DAO-Queries für die Datenaggregation implementieren.
*   Datenvisualisierung mit einer Chart-Bibliothek.

### Phase 3: Dynamische Ziele (1 Woche)
*   WorkManager aufsetzen.
*   Die GoalUpdateStrategy implementieren und den Worker die Ziele nächtlich anpassen lassen.
*   (Optional) Die Logik für dynamische repsPerSet einbauen.

### Phase 4: NFC-Integration (3-4 Tage)
*   Den BroadcastReceiver implementieren.
*   Die Logik zum Hinzufügen eines Sets im Hintergrund fertigstellen.
*   Eine Hilfeseite in der App erstellen, die erklärt, wie NFC-Tags programmiert werden.

### Phase 5: Feinschliff & Testing (laufend)
*   UI-Polishing, Animationen, haptisches Feedback.
*   Unit-Tests für ViewModels und die Goal-Strategie.
*   Manuelles Testen der kompletten User-Flows.

Dieser Plan bietet eine robuste und professionelle Grundlage für Ihre App. Er ist von Anfang an auf Wartbarkeit und Erweiterbarkeit ausgelegt.
