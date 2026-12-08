package ch.diethelm.backend.controller;

import ch.diethelm.backend.model.Game;
import ch.diethelm.backend.service.GameService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameService gameService;

    private Game game(long id, String title, LocalDate releaseDate) {
        return Game.builder().id(id).title(title).releaseDate(releaseDate).build();
    }

    @Test
    void getAllGames_zweiSpieleVorhanden_liefert200MitZweiEintraegen() throws Exception {
        // Arrange
        when(gameService.getAllGames()).thenReturn(List.of(
                game(1L, "Portal", LocalDate.of(2007, 10, 10)),
                game(2L, "Portal 2", LocalDate.of(2011, 4, 19))));

        // Act + Assert
        mockMvc.perform(get("/api/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Portal"));
    }

    @Test
    void searchByTitle_einTreffer_liefert200MitTitelDesTreffers() throws Exception {
        // Arrange
        when(gameService.searchByTitle("portal"))
                .thenReturn(List.of(game(1L, "Portal", LocalDate.of(2007, 10, 10))));

        // Act + Assert
        mockMvc.perform(get("/api/games/search").param("title", "portal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Portal"));
    }

    @Test
    void getGameById_bekannteId_liefert200MitSpiel() throws Exception {
        // Arrange
        when(gameService.getGameById(1L))
                .thenReturn(game(1L, "Portal", LocalDate.of(2007, 10, 10)));

        // Act + Assert
        mockMvc.perform(get("/api/games/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Portal"))
                .andExpect(jsonPath("$.releaseDate").value("2007-10-10"));
    }

    @Test
    void getGameById_unbekannteId_liefert404MitMessage() throws Exception {
        // Arrange
        when(gameService.getGameById(99L))
                .thenThrow(new NoSuchElementException("Spiel mit ID 99 nicht gefunden"));

        // Act + Assert
        mockMvc.perform(get("/api/games/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Spiel mit ID 99 nicht gefunden"));
    }

    @Test
    void createGame_ohneTitel_liefert400MitMeldungZumTitel() throws Exception {
        // Arrange
        String json = """
                { "releaseDate": "2020-01-01" }
                """;

        // Act + Assert
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.title").value("Titel darf nicht leer sein"));

        // ungültige Daten dürfen den Service nie erreichen
        verify(gameService, never()).createGame(any());
    }

    @Disabled("Defekt D1 / Issue #4: liefert 500 statt 400, solange GlobalExceptionHandler "
            + "MissingServletRequestParameterException mit dem Exception-Handler abfängt")
    @Test
    void searchByTitle_ohneParameterTitle_liefert400() throws Exception {
        // Act + Assert: nach HTTP-Konvention ist ein fehlender Pflichtparameter ein Client-Fehler (400)
        mockMvc.perform(get("/api/games/search"))
                .andExpect(status().isBadRequest());

        verify(gameService, never()).searchByTitle(any());
    }
}
