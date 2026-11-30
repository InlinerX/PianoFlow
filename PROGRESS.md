# Fortschritt
Alles bisher NICHT kompiliert/getestet (kein SDK/Netz in der Entwicklungsumgebung). Erst in Android Studio bauen.

## Phase 1 [~] Grundgerüst, Theme, Navigation, Startseite, Einstellungen (DataStore)
## Phase 3 [~] Bibliothek: Modell, Schwierigkeit, Suche, Sortierung, Filter
- [x] Favoriten und eigene Lieder dauerhaft (JSON-Datei `Library.kt`, statt Room – bewusst, weniger Build-Risiko; später austauschbar)
- [x] Eigene Lieder: bearbeiten, duplizieren, löschen, erscheinen in der Bibliothek, öffnen im Notenmodus
- [ ] "Zuletzt gespielt", mehr Lieder
## Phase 4 [~] Notenblatt (Modus A) – siehe SheetView; offen: Pausen, Tonart-Vorzeichen, ♭/♮, Bindebögen, Liedtext, Schlüssel-Glyphen, MusicXML/MIDI/PDF-Import
## Phase 5 [~] Song-Editor (`ui/editor/EditorScreen.kt`)
- [x] Titel, Komponist, Tempo, Taktart; Noten per Tastatur (Cursor je Hand), Notenwerte ganz–16tel, Punktierung, Akkord-Modus, Pausen (nur Zeitvorschub), letzte Note löschen, Undo/Redo, Anhören, Speichern, Oktavwechsel
- [ ] Noten direkt im Notenblatt antippen/verschieben/kopieren/einfügen/Länge ändern, Takte einfügen/entfernen, Wiederholungen, Tonarten & ♭, Pausen zeichnen, Taktprüfung (Noten über Taktgrenze), Einzeltakt-Wiedergabe, Lautstärke
## Phase 6 [~] Tastatur + Ton (siehe vorher)
## Phase 11/4b [~] Datei-Austausch
- [x] MIDI-Export und -Import (`io/MidiIO.kt`, Format 1; Unit-Test `MidiIOTest` – noch nicht ausgeführt)
- [x] MusicXML-Export und -Import (`io/MusicXmlIO.kt`, unkomprimiert) inkl. Akkorde, Backup/Forward, Bindebögen, Tempo, Taktart
- [x] Import-Bildschirm (Dateiauswahl, speichert in eigene Bibliothek), Export-Buttons im Notenblatt
- [ ] PDF-Export (PdfDocument), PDF-Anzeige/-Import, komprimierte .mxl, Tonarten/Vorzeichen/Pausen beim Import, Round-Trip-Tests für MusicXML
## Phase 7 [~] Mikrofon (`audio/MicEngine.kt`, `ui/mic/MicTestScreen.kt`)
- [x] RECORD_AUDIO nur zur Laufzeit, AudioRecord (UNPROCESSED, Fallback MIC), nur Ringpuffer im Speicher, Pegelanzeige, Kalibrierung (Grundrauschen), Empfindlichkeit, Rauschschwelle (Gate)
## Phase 8 [~] Tonerkennung (`audio/PitchDetector.kt`)
- [x] FFT + Spitzensuche + Oberton-Unterdrückung, Rohausgabe der Kandidaten im Testbildschirm; Unit-Tests `SpectrumAnalyzerTest` (Sinus-Synthese, noch nicht ausgeführt)
- [ ] Onset-Erkennung, Dauer, Abgleich mit erwarteten Noten, Tuning an echtem Keyboard (braucht Messungen vom Nutzer), Chroma/Template-Matching für Oktaven und Akkorde
## Offen: Phasen 2, 9, 10, 12–13 (Mikrofon, Erkennung, Lernmodus, Statistiken, Export, Tests, APK)

## Nächster Schritt
Notenblatt-Lücken (Pausen, Tonart-Vorzeichen, ♭), PDF-Export.
Dann Phase 9: Lernmodus (Abgleich Erkennung ↔ erwartete Noten, blaue Markierung nur bei sicherer Erkennung, Auto-Scroll).
