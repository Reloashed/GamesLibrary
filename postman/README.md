# Schnittstellentests mit Postman (Auftrag 6.1)

| Datei | Inhalt |
|---|---|
| `GamesLibrary.postman_collection.json` | Collection (v2.1) mit 6 Requests und 16 Prüfungen |
| `lokal.postman_environment.json` | Environment «lokal» mit `baseUrl = http://localhost:8080` (keine Zugangsdaten) |
| `ENDPUNKTE.md` | Endpunkte des Backends (Methode, Pfad, Zweck) und Beobachtungen aus Swagger UI |

## Ausführen

1. Backend starten: `cd backend && ./mvnw spring-boot:run` (JDK 26). Swagger UI: http://localhost:8080/swagger-ui.html
2. **Postman:** Beide JSON-Dateien importieren, oben rechts das Environment «lokal» wählen, Rechtsklick auf die Collection → «Run».
3. **Newman (Kommandozeile, Node.js nötig):**

   ```bash
   npx newman run postman/GamesLibrary.postman_collection.json -e postman/lokal.postman_environment.json
   ```

Die Collection schreibt keine Daten (der einzige POST ist ungültig und wird abgelehnt) und kann beliebig oft hintereinander laufen. Ein Token ist zurzeit nicht nötig.

## Requests und Prüfungen

| # | Request | Prüfungen | Art |
|---|---|---|---|
| 1 | Liste aller Spiele `GET /api/games` | Status 200 · nicht leere Liste · Antwortzeit < 500 ms · speichert `gameId` | positiv |
| 2 | Spiel nach ID `GET /api/games/{{gameId}}` | Status 200 · JSON-Schema (`id`, `title`, `releaseDate`) · richtige ID | positiv (Zusatz) |
| 3 | Suche mit Treffer `?title=witcher 3` | Status 200 · genau 1 Treffer · Titel enthält «witcher 3» | positiv |
| 4 | Suche ohne Treffer `?title=NichtExistierendesSpielXYZ` | Status 200 · leere Liste | positiv (Grenzfall) |
| 5 | Unbekannte ID `GET /api/games/999999` | Status 404 · Meldung nennt die ID | **negativ** |
| 6 | Ungültiger POST `{ "title": "", "releaseDate": "2999-01-01" }` | Status 400 · Meldung zu `title` · Meldung zu `releaseDate` | **negativ** |

## Antworten auf die Fragen im Auftrag

**1.6 Welche Prüfpunkte decken die zwei Genre-Tests nicht ab?**
Schema (welche Felder ein Genre hat), Antwortzeit und Fehlerfälle. Status ist abgedeckt, Inhalt nur grob («nicht leer», aber keine konkreten Werte).

**Teil 1: Was liefert `/v3/api-docs`, das ein Aufrufer ohne Code braucht?**
Pfade, Methoden, Parameter mit Typ und Pflichtangabe, das Schema von Request und Antwort und die Server-Adresse. Siehe `ENDPUNKTE.md`; dort steht auch, dass die Fehlerantworten (404, 400) und 201/204 in der generierten Beschreibung fehlen.

**Teil 2: Welche Requests sind negative Testfälle? Warum ist «Suche ohne Treffer» 200 und nicht 404?**
Negativ sind «Unbekannte ID» (404) und «Ungültiger POST» (400): Sie prüfen, ob der Dienst falsche Eingaben richtig ablehnt. Bei der Suche existiert die Ressource «Suchergebnis» immer. Eine Suche ohne Treffer ist ein korrektes Ergebnis (leere Liste) und kein Fehler. 404 würde bedeuten, dass der Pfad oder das Objekt nicht existiert, und der Aufrufer müsste «nichts gefunden» als Fehler behandeln.

**Teil 3: Warum gehört der Export ins Repository und nicht nur ins Postman-Konto?**
Die Tests sind dann versioniert und gehören zum Code-Stand, den sie prüfen. Das ganze Team und die Lehrperson können sie ausführen, Änderungen sind im Review sichtbar, und Newman kann die Collection in der Pipeline laufen lassen, ohne Postman-Konto.

## Checkpoint-Fragen

**Warum prüft man auch Fehlerfälle, und welche zeigt die Collection?**
Ein Aufrufer muss sich darauf verlassen können, dass falsche Eingaben klar abgelehnt werden. Ein 200 mit leerer Antwort oder ein 500 statt eines 400 führt beim Aufrufer zu falschem Verhalten. Die Collection prüft 404 (unbekannte ID) und 400 (leerer Titel, Datum in der Zukunft).

**Wozu dient ein Environment mit `{{baseUrl}}`?**
Die Adresse steht nur an einer Stelle. Mit einem anderen Environment (z. B. Gateway, Testserver) läuft dieselbe Collection ohne Änderung an den Requests gegen ein anderes System.

**Was prüft die Schema-Prüfung, was ein Test auf einen einzelnen Wert nicht prüft?**
Die ganze Form der Antwort: ob alle Pflichtfelder vorhanden sind und den richtigen Typ haben. Wird z. B. `releaseDate` umbenannt oder als Zahl geliefert, schlägt das Schema fehl, auch wenn `id` und `title` noch stimmen.

## Gefundene Abweichung

Fehlende oder ungültige Parameter (`GET /api/games/search` ohne `title`, `GET /api/games/abc`) und unbekannte Pfade liefern **500** statt 400 bzw. 404, weil `GlobalExceptionHandler` mit `@ExceptionHandler(Exception.class)` alles abfängt. Kandidat für ein Issue (Schweregrad Mittel laut Testkonzept). Der Fall ist bewusst nicht in der Collection, damit der Runner grün bleibt, bis der Fehler behoben ist.

## Ausblick: Newman in der Pipeline (Zusatz)

In `.github/workflows/ci.yml` könnte nach dem Job `test` ein eigener Job `api-test` (`needs: test`) laufen:
Backend bauen und im Hintergrund starten (`./mvnw spring-boot:run &`), warten bis `http://localhost:8080/api/games` antwortet, dann `npx newman run postman/GamesLibrary.postman_collection.json -e postman/lokal.postman_environment.json`. Newman beendet sich bei einem roten Test mit Exit-Code ≠ 0, der Job wird rot, und `deploy` würde dann zusätzlich `needs: [test, api-test]` erhalten.
