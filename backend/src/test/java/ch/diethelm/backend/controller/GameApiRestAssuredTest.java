package ch.diethelm.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThan;

/**
 * Vergleich zu {@link GameControllerTest}: derselbe Fall «Liste», aber gegen einen echten
 * Server auf zufälligem Port mit echter H2-Datenbank (Testdaten aus data.sql).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class GameApiRestAssuredTest {

    @LocalServerPort
    private int port;

    @Test
    void getAllGames_echterServer_liefert200MitNichtLeererListe() {
        given()
                .port(port)
        .when()
                .get("/api/games")
        .then()
                .statusCode(200)
                .body("size()", greaterThan(0));
    }
}
