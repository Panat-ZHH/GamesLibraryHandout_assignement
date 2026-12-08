# Testbericht games-service

08.12.2026 · Panat-ZHH (testverantwortliche Person), Team GamesLibrary (Panat-ZHH, JohanStefanes) · Commit `f62d70e`

## Umfang

Getestet: der ganze Ordner `backend` (games-service) mit allen Tests des Moduls, neu die Controller-Schicht mit `GameControllerTest` (MockMvc, `GameService` gemockt) für `GET /api/games`, `/api/games/search` und `/api/games/{id}`. Nicht getestet: POST, PUT, DELETE und Import auf HTTP-Ebene, PostgreSQL (Tests laufen mit Profil `h2`), Gateway, steam-service, Frontend.

## Ergebnis je Testfall

| ID | Testfall | Erwartet | Ergebnis |
|---|---|---|---|
| T1 | `GameControllerTest.sollteAlleSpieleLiefern` | 200, 2 Einträge, erster Titel «Portal» | bestanden |
| T2 | `GameControllerTest.sollteTrefferLiefernWennTitelGesucht` | 200, 1 Treffer «Portal» | bestanden |
| T3 | `GameControllerTest.sollte404LiefernWennIdUnbekannt` | 404, Feld `message` | bestanden |
| T4–T7 | `GameApiIntegrationTest` (Liste, Suche Treffer/kein Treffer, ID unbekannt) | Status und JSON wie spezifiziert | 4 von 4 bestanden |
| T8–T16 | `GameServiceTest` (CRUD, Suche, Fehler bei unbekannter ID) | Rückgabe bzw. `NoSuchElementException` | 9 von 9 bestanden |
| T17–T22 | `TitleNormalizerTest` (trimmen, Leerzeichen, Grossschreibung, 3 leere Eingaben) | normalisierter Titel bzw. Exception | 6 von 6 bestanden |
| T23–T24 | `GameBadgesTest` (vor einer Woche / vor einem Jahr) | neu / nicht neu | 2 von 2 bestanden |
| T25 | `BackendApplicationTests.contextLoads` | Kontext startet | bestanden |

Pipeline: GitHub Actions Run #16 auf `f62d70e` grün. Log von `test (backend)`: «Tests run: 25, Failures: 0, Errors: 0, Skipped: 0», gleich wie lokal mit `./mvnw clean verify`.

## Offene Defekte

| ID | Beschreibung | Schweregrad | Komponente |
|---|---|---|---|
| D1 | `GET /api/games/search` ohne Parameter `title` liefert 500 «Ein interner Fehler ist aufgetreten» statt 400; der allgemeine Handler fängt die `MissingServletRequestParameterException` ab. Gefunden mit einer MockMvc-Anfrage ohne Parameter. | hoch (Fehler) | `GlobalExceptionHandler` |
| D2 | `GET /api/games/{id}` mit bekannter ID prüft kein Test über HTTP, nur der Fehlerfall 404. JaCoCo zeigt die Zeile `getGameById` als nicht ausgeführt (`GameController` 22 %). | mittel (ungeprüft) | `GameControllerTest` |
| D3 | Der Steam-Import (503/502/404) hat keinen automatisierten Test, nur die Prüfung mit curl aus 4.1; Abdeckung 6 % (5/81). | mittel (ungeprüft) | `SteamImportService` |
| D4 | `GameControllerIT` läuft nie mit (Surefire nimmt nur `*Test`/`*Tests`) und doppelt `GameApiIntegrationTest`. | mittel (dupliziert) | Testcode `backend` |

## Kennzahlen

| Kennzahl | Rechnung | Ergebnis |
|---|---|---|
| Testabdeckung | JaCoCo «Total», Instructions: 263 / 509 (`GameController` 11 / 51 = 22 %) | 52 % |
| Durchlaufquote | 25 durchgeführt (25 run − 0 skipped) / 25 geplant | 100 % |
| Erfolgsquote | 25 bestanden / 25 durchgeführt | 100 % |
| Fehlerdichte | 1 Defekt im Produktivcode (D1) / 107 Zeilen × 1000; `GlobalExceptionHandler`: 1 / 22 × 1000 | 9,3 bzw. 45 je 1000 Zeilen |

Zeilen = ausführbare Zeilen laut JaCoCo. D2 bis D4 sind Lücken in den Tests, nicht im Code, und zählen darum nicht zur Fehlerdichte.

## Empfehlung

**Nicht freigeben**, solange D1 offen ist. Die Erfolgsquote von 100 % ändert daran nichts: Den fehlenden Parameter hat bis jetzt kein Test geprüft, und ein Client bekommt für eine falsche Anfrage einen Serverfehler (500 statt 400). Die Korrektur ist klein (eigener Handler für `MissingServletRequestParameterException` plus ein MockMvc-Test); danach ist eine Freigabe vertretbar, D2 bis D4 folgen im nächsten Auftrag.
