# Endpunkte der GamesLibrary (Backend)

Die Schnittstelle wird mit **springdoc-openapi 3.2.0** dokumentiert. Bei laufendem Backend (`cd backend && ./mvnw spring-boot:run`):

| Adresse | Inhalt |
|---|---|
| http://localhost:8080/swagger-ui.html | Swagger UI (ansehen und ausprobieren) |
| http://localhost:8080/v3/api-docs | OpenAPI-Beschreibung als JSON |

Im Repository gibt es kein Gateway: Das Backend läuft direkt auf Port 8080. Swagger UI und Postman sprechen deshalb dieselbe Adresse an.

## Endpunkte

| Methode | Pfad | Zweck | Erfolg | Fehlerfälle (beobachtet) |
|---|---|---|---|---|
| GET | `/api/games` | Alle Spiele als Liste abrufen | 200 | – |
| GET | `/api/games/{id}` | Ein Spiel über seine ID abrufen | 200 | 404 bei unbekannter ID, 500 bei nicht numerischer ID |
| GET | `/api/games/search?title=...` | Spiele nach Titel suchen (Teilbegriff, Gross-/Kleinschreibung egal) | 200 (auch bei 0 Treffern: leere Liste) | 500 ohne Parameter `title` |
| POST | `/api/games` | Neues Spiel anlegen (Body: `title`, `releaseDate`, optional `description`, `imageUrl`) | 201 | 400 bei leerem Titel oder Datum in der Zukunft |
| PUT | `/api/games/{id}` | Bestehendes Spiel vollständig überschreiben | 200 | 404 bei unbekannter ID, 400 bei ungültigem Body |
| DELETE | `/api/games/{id}` | Spiel löschen | 204 | 404 bei unbekannter ID |
| GET | `/api/steam/search?term=...` | Proxy zur Steam-Suche (externer Dienst) | 200 | 500 wenn Steam nicht erreichbar |
| GET | `/api/steam/game/{appId}` | Proxy zu den Steam-Spieldetails (externer Dienst) | 200 | 500 wenn Steam nicht erreichbar |

## Beobachtungen aus Teil 1

**Swagger UI, `GET /api/games/search` mit `title = witcher 3`:**
Status `200`, Antwort ist eine Liste mit genau einem Spiel:

```json
[{ "id": 2, "title": "The Witcher 3: Wild Hunt", "releaseDate": "2015-05-19", "...": "..." }]
```

**`/v3/api-docs`, Pfad `/api/games/{id}`:**
Dokumentiert sind die Methoden `get`, `put` und `delete` mit dem Pfadparameter `id` (`integer`, `int64`, Pflicht). Als Antwort ist bei allen drei nur `200` mit dem Schema `Game` eingetragen. Die tatsächlichen Antworten `404` (unbekannte ID) und `204` (DELETE) fehlen in der Beschreibung, ebenso `201` bei `POST /api/games`. springdoc kennt nur, was in den Controllern steht. Für eine vollständige Beschreibung bräuchte es `@ApiResponse`-Annotationen.

**Was liefert `/v3/api-docs`, das ein Aufrufer ohne Blick in den Code braucht?**
Alle Pfade mit ihren HTTP-Methoden, die Parameter (Name, Ort `path`/`query`, Typ, Pflicht ja/nein), den Aufbau des Request-Bodys und der Antwort (Schema `Game` mit Feldern und Typen) sowie die Server-Adresse. Damit kann ein Frontend oder ein anderer Dienst die Schnittstelle aufrufen, ohne den Java-Code zu lesen.

**Gefundene Abweichung (Kandidat für ein Issue):**
`GET /api/games/search` ohne `title`, `GET /api/games/abc` und unbekannte Pfade wie `GET /gibtsnicht` liefern `500 Internal Server Error` statt `400` bzw. `404`. Ursache: `GlobalExceptionHandler` fängt mit `@ExceptionHandler(Exception.class)` auch Client-Fehler ab. Laut Testkonzept Schweregrad **Mittel**.
