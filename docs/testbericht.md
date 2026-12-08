# Testbericht games-service (backend)

**Datum:** 08.12.2026 · **Verfasser:** Severin und Remo (Testverantwortliche, Team GamesLibrary) · **Commit:** `fe2371a` · **Pipeline:** [Lauf 48014811852](https://github.com/Reloashed/GamesLibrary/actions/runs/48014811852), grün (`test` und `deploy`)

## Umfang
**Getestet:** Controller-Schicht mit MockMvc (`GameControllerTest`, Service gemockt), Service-Logik und Hilfsklassen (Unit-Tests), Zusammenspiel Controller–Service–H2 (`@SpringBootTest`, REST-Assured), alles mit Profil `h2`. **Nicht getestet:** PostgreSQL (Produktivdatenbank), Steam-Proxy (`SteamController`, 6 % Abdeckung), Gateway, Frontend. Die Postman-Collection (6.1) läuft nicht in der Pipeline und ist hier nicht gezählt.

## Ergebnis je Testfall
| ID | Testfall (Klasse) | Erwartet | Ergebnis |
|---|---|---|---|
| T1 | Liste: zwei Spiele (`GameControllerTest`) | 200, 2 Einträge, erster Titel «Portal» | bestanden |
| T2 | Suche `title=portal` (`GameControllerTest`) | 200, Titel des Treffers | bestanden |
| T3 | Unbekannte ID 99 (`GameControllerTest`) | 404, Feld `message` | bestanden |
| T4 | Bekannte ID 1 (`GameControllerTest`) | 200, `id`, `title`, `releaseDate` | bestanden |
| T5 | POST ohne Titel (`GameControllerTest`) | 400, `details.title`, Service nicht aufgerufen | bestanden |
| T6 | Suche ohne `title` (`GameControllerTest`) | 400 (HTTP-Konvention) | **nicht durchgeführt** (`@Disabled`, D1); ohne `@Disabled`: 500 |
| T7–T10 | `GameApiIntegrationTest`: Liste, Suche mit / ohne Treffer, ID 999999 | 200 / 1 Treffer / leer / 404 | 4 bestanden |
| T11 | `GameApiRestAssuredTest`: Liste über echten Port | 200, Liste nicht leer | bestanden |
| T12–T20 | `GameServiceTest` (CRUD, unbekannte ID, Mock + `verify`) | Rückgabewerte, Exceptions | 9 bestanden |
| T21–T26 | `TitleNormalizerTest` (inkl. 3 Grenzwerte `null`, `""`, `"   "`) | normalisierter Titel bzw. Exception | 6 bestanden |
| T27–T28 | `GameBadgesTest` (feste `Clock`) | neu / nicht neu | 2 bestanden |
| T29 | `BackendApplicationTests.contextLoads` | Kontext startet | bestanden (mit `h2`); ohne Profil: Error (D2) |

## Offene Defekte
| ID | Beschreibung | Schweregrad | Komponente |
|---|---|---|---|
| D1 | `GET /api/games/search` ohne `title` liefert 500 statt 400 (Issue #4). Ursache: `@ExceptionHandler(Exception.class)` fängt auch Client-Fehler ab. Betrifft ebenso `GET /api/games/abc`. | hoch (Fehler) | `GlobalExceptionHandler` |
| D2 | `contextLoads` braucht ohne Profil `h2` eine laufende PostgreSQL; lokal schlägt `./mvnw verify` ohne Datenbank fehl, die Pipeline ist grün, weil sie `h2` setzt. | mittel | `BackendApplicationTests` |

## Kennzahlen (Quelle: eigener Lauf `./mvnw verify` und Pipeline-Log, Commit `fe2371a`)
| Kennzahl | Rechnung | Ergebnis |
|---|---|---|
| Testabdeckung (JaCoCo «Total», Instruktionen) | 288 von 414 | **69 %** (`GameController` 41 %, `GameService` 100 %) |
| Durchlaufquote | 28 durchgeführt (29 Tests run − 1 Skipped) / 29 geplant | **96,6 %** |
| Erfolgsquote | 28 bestanden / 28 durchgeführt | **100 %** |
| Fehlerdichte Modul | 1 Defekt im Produktivcode (D1) / 263 Zeilen Code × 1000 | **3,8** je 1000 Zeilen |
| Fehlerdichte `GlobalExceptionHandler` | 1 / 46 Zeilen × 1000 | **21,7** je 1000 Zeilen (übrige Klassen: 0) |

Gezählt sind Zeilen ohne Leerzeilen und Kommentare. D2 liegt im Testcode und zählt nicht zur Fehlerdichte des Produktivcodes.

## Empfehlung
**Nicht freigeben**, solange D1 offen ist: Die Erfolgsquote von 100 % entsteht nur, weil der einzige Test für diesen Fall (T6) übersprungen wird; die Durchlaufquote von 96,6 % zeigt genau diese Lücke. Nach der Behebung von D1 (eigener Handler für fehlende und ungültige Parameter, T6 wieder aktiv und grün) kann der Stand freigegeben werden; D2 ist mittel und blockiert die Freigabe nicht, sollte aber mit `@ActiveProfiles("h2")` behoben werden.
