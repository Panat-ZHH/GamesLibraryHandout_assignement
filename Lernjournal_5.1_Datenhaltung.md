# Lernjournal M321 – 5.1 Datenhaltung: Database per Service

Setup: games-service 8081 mit PostgreSQL 17 im Docker (`games-db`, Port 5432, Volume `games-db-data`).
Passwort steht nur in `.env` (in `.gitignore`), Repository enthält nur `.env.example`.

## Nachweise

```
$ docker compose ps
NAME       IMAGE         SERVICE    STATUS                    PORTS
games-db   postgres:17   games-db   Up 28 seconds (healthy)   0.0.0.0:5432->5432/tcp

$ docker compose exec games-db psql -U games -d gamesdb -c "SELECT version();"
PostgreSQL 17.12 (Debian 17.12-1.pgdg13+1) on aarch64-unknown-linux-gnu

$ docker compose exec games-db psql -U games -d gamesdb -c "SELECT count(*) FROM games;"
 count
-------
   336
```

Log beim Start: `HikariPool-1 - Start completed`, `Database driver: PostgreSQL JDBC Driver`,
`Database dialect: PostgreSQLDialect`, `Started BackendApplication in 3.2 seconds`.

| Schritt | count |
|---|---|
| Erster Start mit `mode: always` | 336 |
| Neustart mit `mode: never` | 336 |
| `POST /api/games` Testspiel → `201`, `"id":337` | 337 |
| Service stoppen, `docker compose down` (ohne `-v`), `up -d`, Service starten | 337, Testspiel noch da |
| Testweise `mode: always`, Neustart | 673 |
| Aufräumen: `down -v`, `up -d`, einmal `always`, dann `never` | 336 |

Profil h2 (Container gestoppt, ohne `DB_PASSWORD`): `The following 1 profile is active: "h2"`,
`jdbc:h2:mem:gamesdb`, `/api/games/1` liefert Zelda. `SPRING_PROFILES_ACTIVE=h2 ./mvnw test`: 10 Tests grün.

## Kapitel 1.4

**Warum darf der künftige rating-service die Tabelle `games` nicht per SQL lesen, obwohl er die Spiele-ID braucht? Zwei Wege, wie er trotzdem zu den Daten kommt.**

Die Tabelle gehört dem games-service, ihr Schema ist dessen interne Sache. Liest ein anderer Service
direkt per SQL mit, bricht er, sobald der games-service eine Spalte umbenennt, und die beiden Services
lassen sich nicht mehr unabhängig ändern, deployen oder skalieren.
1. Über die API des Besitzers: `GET /api/games/{id}` am games-service (via Eureka/Gateway).
2. Über Ereignisse: Der games-service publiziert z. B. `game-created` / `game-deleted`, der
   rating-service hält sich eine eigene Kopie der benötigten Spiel-IDs.

## Teil 1

**Was tun die drei Teile von `docker compose exec games-db psql …`?**
- `docker compose exec`: führt einen Befehl in einem laufenden Container des Compose-Projekts aus.
- `games-db`: der Service-Name aus `docker-compose.yml`, also in welchem Container.
- `psql`: der PostgreSQL-Kommandozeilenclient, der im Container läuft und sich lokal (ohne Passwort) mit `gamesdb` als Benutzer `games` verbindet.

**Unterschied Container `games-db` und Volume `games-db-data`? Was geht beim Löschen verloren?**
Der Container ist die laufende Instanz des Images `postgres:17` (Programm + Konfiguration), das Volume ist
der Speicherplatz für die Datenbankdateien (`/var/lib/postgresql/data`), unabhängig vom Container.
Löscht man nur den Container (`docker compose down`), gehen nur der Prozess und sein Zustand verloren, die
Daten bleiben (Beweis: 337 Zeilen nach dem Neustart). Löscht man auch das Volume (`down -v`), sind alle
Daten weg; beim nächsten Start legt Postgres die Datenbank neu an und liest dabei auch `POSTGRES_PASSWORD` neu.

## Teil 2

**Wie heisst die Spalte für `imageUrl`?** `image_url` (Hibernate wandelt camelCase in snake_case um).
Die anderen Spalten: `id` (bigint, identity), `title`, `description`, `release_date`.

**Welche Zeile sorgt dafür, dass Hibernate die Tabelle anlegt, bevor `data.sql` Zeilen einfügt?**
`spring.jpa.defer-datasource-initialization: true`. Ohne sie liefe `data.sql` vor Hibernate und die
INSERTs würden auf eine noch nicht existierende Tabelle `games` treffen.

## Teil 3

**Warum 673 statt 337 mit `mode: always`?**
Mit `ddl-auto: update` bleibt die Tabelle samt Daten erhalten. `mode: always` führt `data.sql` trotzdem
bei jedem Start aus, die INSERTs haben keine festen IDs, also legt PostgreSQL die 336 Spiele einfach
nochmals mit neuen IDs an: 337 + 336 = 673. Bei H2 mit `create-drop` fiel das nie auf, weil die Tabelle
bei jedem Start leer war. Darum `mode: never`, sobald die Daten einmal drin sind (sauberer: Migration mit Flyway).

**rating-service: PostgreSQL oder MongoDB?**
PostgreSQL. Bewertungen haben eine feste, einheitliche Struktur (Spiel-ID, Sterne, Kommentar, Datum)
und werden typischerweise pro Spiel aggregiert (Durchschnitt, Anzahl), was SQL mit `GROUP BY` direkt kann.

**Warum greift der rating-service nicht per SQL auf `games` zu? Was passiert mit seinen Bewertungen, wenn ein Spiel gelöscht wird? Welcher Begriff beschreibt die Zeit, in der beide Datenbanken verschieden sind?**
Database per Service: nur der Besitzer liest und schreibt seine Tabellen, sonst koppelt man die Services
über das Schema. Wird ein Spiel gelöscht, erfährt der rating-service das über das Ereignis `game-deleted`
und löscht danach in einer eigenen lokalen Transaktion die zugehörigen Bewertungen. Schlägt das fehl,
macht eine Kompensation das Löschen rückgängig (Spiel wieder aktivieren) – diese Abfolge ist eine Saga.
Bis das Ereignis verarbeitet ist, kennt der rating-service das Spiel noch: diese Zeitspanne heisst
Eventual Consistency.

## Checkpoint-Fragen

- **Eventual Consistency / Saga, warum nötig?** Mit einer Datenbank pro Service gibt es keine gemeinsame
  ACID-Transaktion mehr. Daten werden darum erst nach kurzer Zeit überall gleich (Eventual Consistency), und
  Prozesse über mehrere Services laufen als Folge lokaler Transaktionen mit Kompensationen (Saga).
- **Wann MongoDB statt PostgreSQL?** Wenn die Daten als ganze Dokumente mit wechselnder Struktur
  gelesen und geschrieben werden und keine Joins nötig sind, z. B. Steam-Zwischenspeicher (rohe JSON-Antworten) oder Wunschliste.
