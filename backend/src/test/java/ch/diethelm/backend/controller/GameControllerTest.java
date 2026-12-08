package ch.diethelm.backend.controller;

import ch.diethelm.backend.model.Game;
import ch.diethelm.backend.service.GameService;
import ch.diethelm.backend.steam.SteamImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
class GameControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GameService gameService;

    // GameController braucht auch den SteamImportService, sonst startet der Kontext nicht
    @MockitoBean
    SteamImportService steamImportService;

    @Test
    void sollteAlleSpieleLiefern() throws Exception {
        Game portal = Game.builder().id(1L).title("Portal")
                .releaseDate(LocalDate.of(2007, 10, 10)).build();
        Game celeste = Game.builder().id(2L).title("Celeste")
                .releaseDate(LocalDate.of(2018, 1, 25)).build();
        when(gameService.getAllGames()).thenReturn(List.of(portal, celeste));

        mockMvc.perform(get("/api/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Portal"));
    }

    @Test
    void sollteTrefferLiefernWennTitelGesucht() throws Exception {
        Game portal = Game.builder().id(1L).title("Portal")
                .releaseDate(LocalDate.of(2007, 10, 10)).build();
        when(gameService.searchByTitle("portal")).thenReturn(List.of(portal));

        mockMvc.perform(get("/api/games/search").param("title", "portal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Portal"));
    }

    @Test
    void sollte404LiefernWennIdUnbekannt() throws Exception {
        when(gameService.getGameById(99L))
                .thenThrow(new NoSuchElementException("Spiel mit ID 99 nicht gefunden"));

        mockMvc.perform(get("/api/games/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Spiel mit ID 99 nicht gefunden"));
    }
}
