# Testbericht games-service

08.12.2026 · Panat-ZHH (testverantwortlich), Team GamesLibrary (Panat-ZHH, JohanStefanes) · Commit `f62d70e`

## Umfang

Getestet: alle Tests im Ordner `backend`, neu die Controller-Schicht mit `GameControllerTest` (MockMvc, Service gemockt) für Liste, Suche und ID. Nicht getestet: POST/PUT/DELETE und Import über HTTP, PostgreSQL (Tests mit Profil `h2`), Gateway, steam-service, Frontend.

## Ergebnis je Testfall

| ID | Testfall | Erwartet | Ergebnis |
|---|---|---|---|
| T1 | `GameControllerTest`: Liste | 200, 2 Einträge, erster «Portal» | bestanden |
| T2 | `GameControllerTest`: Suche «portal» | 200, 1 Treffer «Portal» | bestanden |
| T3 | `GameControllerTest`: ID 99 unbekannt | 404, Feld `message` | bestanden |
| T4–T7 | `GameApiIntegrationTest` (Liste, Suche ±, ID unbekannt) | Status und JSON | 4/4 bestanden |
| T8–T16 | `GameServiceTest` (CRUD, Suche, unbekannte ID) | Rückgabe bzw. Exception | 9/9 bestanden |
| T17–T22 | `TitleNormalizerTest` | normalisierter Titel bzw. Exception | 6/6 bestanden |
| T23–T25 | `GameBadgesTest` (2), `BackendApplicationTests` (1) | neu/nicht neu, Kontext startet | 3/3 bestanden |

Pipeline: Run #16 auf `f62d70e` grün, Log `test (backend)`: «Tests run: 25, Failures: 0, Errors: 0, Skipped: 0» (gleich wie lokal).

## Offene Defekte

| ID | Beschreibung | Schweregrad | Komponente |
|---|---|---|---|
| D1 | `GET /api/games/search` ohne `title` liefert 500 statt 400 (Exception landet im allgemeinen Handler) | hoch (Fehler) | `GlobalExceptionHandler` |
| D2 | `GET /api/games/{id}` mit bekannter ID prüft kein Test über HTTP | mittel (ungeprüft) | `GameControllerTest` |
| D3 | Steam-Import (503/502/404) ohne automatisierten Test, Abdeckung 6 % | mittel (ungeprüft) | `SteamImportService` |
| D4 | `GameControllerIT` läuft nie mit und doppelt `GameApiIntegrationTest` | mittel (dupliziert) | Testcode `backend` |

## Kennzahlen

| Kennzahl | Rechnung | Ergebnis |
|---|---|---|
| Testabdeckung | JaCoCo «Total», Instructions 263 / 509 (`GameController` 11 / 51 = 22 %) | 52 % |
| Durchlaufquote | 25 durchgeführt (25 run − 0 skipped) / 25 geplant | 100 % |
| Erfolgsquote | 25 bestanden / 25 durchgeführt | 100 % |
| Fehlerdichte | 1 Defekt im Code (D1) / 107 ausführbare Zeilen × 1000; `GlobalExceptionHandler` 1 / 22 × 1000 | 9,3 bzw. 45 |

D2 bis D4 sind Lücken in den Tests, nicht im Code, und zählen nicht zur Fehlerdichte.

## Empfehlung

**Nicht freigeben**, solange D1 offen ist. Die Erfolgsquote von 100 % ändert daran nichts, weil kein Test den fehlenden Parameter prüft und ein Client für eine falsche Anfrage einen Serverfehler (500) bekommt. Die Korrektur ist klein (eigener Handler für `MissingServletRequestParameterException` plus MockMvc-Test); danach ist eine Freigabe vertretbar, D2 bis D4 folgen im nächsten Auftrag.
