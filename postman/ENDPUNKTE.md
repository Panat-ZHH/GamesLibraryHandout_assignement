# Endpunkte des games-service

Quelle: Swagger UI direkt am Service, `http://localhost:8081/swagger-ui.html`
(OpenAPI-JSON unter `http://localhost:8081/v3/api-docs`).
Von aussen (Frontend, Postman) wird der Service über das Gateway angesprochen:
`http://localhost:8080`. Das Gateway leitet `/api/games/**` an den games-service weiter.

| Methode | Pfad | Zweck | Antworten (beobachtet) |
|---|---|---|---|
| GET | `/api/games` | Alle Spiele als Liste abrufen | 200 |
| GET | `/api/games/{id}` | Ein Spiel über seine ID abrufen | 200, 404 (ID unbekannt) |
| GET | `/api/games/search?title=...` | Spiele suchen, deren Titel den Suchbegriff enthält (Gross-/Kleinschreibung egal) | 200 (Liste, auch leer) |
| POST | `/api/games` | Neues Spiel anlegen | 201, 400 (Validierung: Titel leer, Datum leer oder in der Zukunft) |
| POST | `/api/games/import/{steamAppId}` | Spiel über den steam-service importieren und speichern | 201, 404, 502, 503 |
| PUT | `/api/games/{id}` | Bestehendes Spiel ändern | 200, 400, 404 |
| DELETE | `/api/games/{id}` | Spiel löschen | 204, 404 |

## Weitere Endpunkte (steam-service, Port 8082, über das Gateway unter `/api/steam/**`)

| Methode | Pfad | Zweck |
|---|---|---|
| GET | `/api/steam/search?term=...` | Spiele im Steam Store suchen |
| GET | `/api/steam/game/{appId}` | Details zu einem Steam-Spiel abrufen |

## Beobachtungen aus Teil 1

- **Swagger UI, `GET /api/games/search` mit `title=witcher 3`:** Status 200, die Antwort ist
  eine Liste mit genau einem Spiel: `id` 2, «The Witcher 3: Wild Hunt», `releaseDate` 2015-05-19.
- **`/v3/api-docs` (OpenAPI 3.1), Pfad `/api/games/{id}`:** enthält die Methoden `get`, `put` und `delete`,
  den Pfadparameter `id` (Pflicht, `integer`/`int64`) und als Antwort nur `200` mit dem Schema `Game`.
- **Lücke in der Beschreibung:** springdoc dokumentiert bei allen Pfaden nur `200`, auch bei
  `POST` (liefert tatsächlich 201) und `DELETE` (liefert 204). Die Fehlerantworten 400 und 404 aus dem
  `GlobalExceptionHandler` fehlen. Wer nur die OpenAPI-Beschreibung liest, weiss also nicht, dass eine
  unbekannte ID 404 liefert. Genau diese Fälle prüft die Postman-Collection deshalb von aussen.
  Verbessern liesse sich das mit `@ApiResponse`-Annotationen an den Controller-Methoden.
- **Was liefert `/v3/api-docs` einem Aufrufer, ohne dass er in den Code schauen muss?**
  Alle Pfade mit HTTP-Methode, die Parameter (Name, Ort, Typ, Pflicht oder nicht), die Form
  des Request-Bodys und der Antworten (Schema `Game` mit `id`, `title`, `description`, `imageUrl`,
  `releaseDate`) und die möglichen Statuscodes. Das ist genau der Vertrag, gegen den ein Frontend
  oder ein anderer Dienst programmiert.
