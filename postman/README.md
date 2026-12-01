# 6.1 Postman und OpenAPI

| Datei | Inhalt |
|---|---|
| `ENDPUNKTE.md` | Endpunkte des games-service (Methode, Pfad, Zweck) und Beobachtungen aus Swagger UI |
| `GamesLibrary.postman_collection.json` | Collection (v2.1) mit sechs Requests und 18 Prüfungen |
| `lokal.postman_environment.json` | Environment «lokal» mit `baseUrl = http://localhost:8080` (Gateway), kein Passwort |
| `runner.png` | Screenshot des Collection-Runner-Laufs |

## Ausführen

Reihenfolge beim Start: Eureka-Server (8761), `backend` (games-service, 8081), `gateway` (8080).

- **Postman:** Collection und Environment importieren, Environment «lokal» wählen,
  Rechtsklick auf «GamesLibrary», «Run».
- **Kommandozeile (Newman):**
  `npx newman run postman/GamesLibrary.postman_collection.json -e postman/lokal.postman_environment.json`

## Requests und Prüfungen

| Request | Prüfungen |
|---|---|
| Liste aller Spiele | Status 200, Liste nicht leer, jedes Spiel hat `id` und `title`, Antwortzeit unter 500 ms, Header `X-Gateway`; speichert `gameId` |
| Spiel nach ID (Zusatz) | Status 200, JSON-Schema mit Pflichtfeldern `id`, `title`, `releaseDate`, richtige `id` |
| Suche mit Treffer (`witcher 3`) | Status 200, genau ein Treffer, Titel «The Witcher 3: Wild Hunt» |
| Suche ohne Treffer | Status 200, leere Liste |
| Unbekannte ID (999999) | Status 404, Meldung «nicht gefunden» |
| Ungültiger POST | Status 400, Meldung nennt den Titel, Meldung nennt das Erscheinungsdatum |

## Antworten auf die Fragen im Blatt

**1.6: Welche Prüfpunkte decken die zwei Genre-Tests nicht ab?**
Abgedeckt sind nur Status (200) und ein Teil des Inhalts (Liste nicht leer). Es fehlen das
Schema (haben die Genres die richtigen Felder?), die Antwortzeit und die Fehlerfälle.
Auch beim Inhalt wird nur «nicht leer» geprüft, keine konkreten Werte.

**Teil 1: Welche Information liefert `/v3/api-docs`, die ein Aufrufer ohne Blick in den Code braucht?**
Alle Pfade mit ihren HTTP-Methoden, die Parameter (Name, Pfad oder Query, Typ, Pflicht), die Form
des Request-Bodys und das Schema der Antworten (`Game` mit `id`, `title`, `description`, `imageUrl`,
`releaseDate`). In unserem Service fehlen dort allerdings die Fehlercodes (siehe `ENDPUNKTE.md`).

**Teil 2: Welche Requests sind negative Testfälle?**
«Unbekannte ID» (erwartet 404) und «Ungültiger POST» (erwartet 400). Beide schicken absichtlich
eine falsche Eingabe und prüfen, dass der Dienst sie klar ablehnt.

**Teil 2: Warum ist bei «Suche ohne Treffer» 200 mit leerer Liste richtig und nicht 404?**
Die Ressource «Suche» gibt es, und die Suche hat fehlerfrei funktioniert, das Ergebnis ist nur leer.
404 bedeutet «diese Ressource gibt es nicht», wie bei einem Spiel mit unbekannter ID. Mit 200 und `[]`
kann der Aufrufer die Antwort immer gleich behandeln (Liste anzeigen, eventuell «keine Treffer»)
und muss keinen Fehler abfangen.

**Teil 3: Warum gehört der Export ins Repository und nicht nur ins Postman-Konto?**
So ist die Collection versioniert und gehört zum Code, den sie prüft: Ändert sich die Schnittstelle,
ändern sich die Tests im selben Commit. Alle im Team und die Lehrperson haben dieselben Tests ohne
Zugang zu einem Postman-Konto, und die Collection kann mit Newman in der Pipeline laufen.

**Zusatz: Newman in der Pipeline aus Auftrag 5.3**
Ein zusätzlicher Job nach `test` in `.github/workflows/ci.yml`: Eureka, games-service und Gateway
im Hintergrund starten (`./mvnw spring-boot:run &`), warten bis `http://localhost:8080/api/games`
antwortet, dann `npx newman run postman/GamesLibrary.postman_collection.json -e postman/lokal.postman_environment.json`.
Newman beendet sich bei einem roten Test mit einem Fehlercode, dadurch wird der Pipeline-Lauf rot.

**Checkpoint: Warum prüft man auch Fehlerfälle, und welche zeigt unsere Collection?**
Ein Aufrufer muss sich darauf verlassen können, dass falsche Eingaben klar gemeldet werden, statt
dass er 200 mit leerem Inhalt oder 500 bekommt. Unsere Collection prüft 404 (unbekannte ID) und
400 (leerer Titel, Datum in der Zukunft) inklusive der Fehlermeldung.

**Checkpoint: Wozu dient ein Environment mit `{{baseUrl}}`?**
Die Adresse steht nur an einer Stelle. Mit einem anderen Environment (z. B. Testserver statt Notebook)
laufen dieselben Requests gegen einen anderen Server, ohne dass man einen Request ändern muss.

**Checkpoint: Was prüft die Schema-Prüfung, was ein Test auf einen einzelnen Wert nicht?**
Sie prüft die ganze Form der Antwort auf einmal: ob alle Pflichtfelder vorhanden sind und ob sie
den richtigen Typ haben. Ein Test auf einen Wert merkt nicht, wenn ein anderes Feld fehlt, umbenannt
wurde oder plötzlich einen anderen Typ hat.
