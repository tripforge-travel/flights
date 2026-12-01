package travel.tripforge.flights.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.flights.holds.Hold;
import travel.tripforge.flights.holds.HoldExceptions;
import travel.tripforge.flights.holds.HoldService;
import travel.tripforge.flights.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HoldsController.class)
class HoldsControllerTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 12);
    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");

    @Autowired
    MockMvc mvc;
    @MockBean
    HoldService holds;

    private Hold hold() {
        return new Hold("b-1", "FL00001", DAY, DAY.plusDays(1), 2, NOW, NOW.plusSeconds(900));
    }

    @Test
    void placesAHold() throws Exception {
        when(holds.place("b-1", "FL00001", DAY, DAY.plusDays(1), 2)).thenReturn(hold());

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":\"b-1\",\"itemId\":\"FL00001\",\"date\":\"2027-03-12\",\"seats\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.seats").value(2))
                .andExpect(jsonPath("$.date").value("2027-03-12"))
                .andExpect(jsonPath("$.expiresAt").value("2027-03-01T10:15:00Z"));
    }

    @Test
    void soldOutIsAConflict() throws Exception {
        when(holds.place(anyString(), anyString(), any(), any(), anyInt()))
                .thenThrow(new HoldExceptions.NotAvailable("FL00001", DAY, 0, 2));

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":\"b-1\",\"itemId\":\"FL00001\",\"date\":\"2027-03-12\",\"seats\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void invalidRequestIsABadRequest() throws Exception {
        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":\"FL00001\",\"date\":\"2027-03-12\",\"seats\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmsAHold() throws Exception {
        Hold hold = hold();
        hold.moveTo(HoldStatus.CONFIRMED, NOW);
        when(holds.confirm(hold.getId())).thenReturn(hold);

        mvc.perform(post("/holds/{id}/confirm", hold.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void releasesAHold() throws Exception {
        Hold hold = hold();
        hold.moveTo(HoldStatus.RELEASED, NOW);
        when(holds.release(hold.getId())).thenReturn(hold);

        mvc.perform(delete("/holds/{id}", hold.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RELEASED"));
    }

    @Test
    void unknownHoldIsNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(holds.confirm(id)).thenThrow(new HoldExceptions.HoldNotFound(id));

        mvc.perform(post("/holds/{id}/confirm", id)).andExpect(status().isNotFound());
    }
}
