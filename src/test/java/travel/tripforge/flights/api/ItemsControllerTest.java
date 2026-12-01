package travel.tripforge.flights.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.flights.catalog.Flight;
import travel.tripforge.flights.catalog.FlightRepository;
import travel.tripforge.flights.holds.HoldService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemsController.class)
class ItemsControllerTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 12);
    private static final Flight CHEAP = new Flight("FL00001", "TF1001", "SkyLink", "LON", "NYC", "08:15", 480, 200, 310.5, "GBP");
    private static final Flight FULL = new Flight("FL00002", "TF1002", "SkyLink", "LON", "NYC", "12:00", 470, 150, 420.0, "GBP");

    @Autowired
    MockMvc mvc;
    @MockBean
    FlightRepository flights;
    @MockBean
    HoldService holds;

    @Test
    void returnsFlightsWithEnoughSeatsLeftOnTheDay() throws Exception {
        when(flights.findByOriginAndDestination("LON", "NYC", PageRequest.of(0, 50, Sort.by("fare"))))
                .thenReturn(List.of(CHEAP, FULL));
        when(holds.available(anyMap(), eq(DAY), eq(DAY.plusDays(1))))
                .thenReturn(Map.of("FL00001", 12, "FL00002", 1));

        mvc.perform(get("/items").param("origin", "lon").param("destination", "nyc")
                        .param("date", "2027-03-12").param("passengers", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("FL00001"))
                .andExpect(jsonPath("$[0].fare").value(310.5))
                .andExpect(jsonPath("$[0].currency").value("GBP"))
                .andExpect(jsonPath("$[0].seatsAvailable").value(12))
                .andExpect(jsonPath("$[0].departure").value("2027-03-12T08:15:00"))
                .andExpect(jsonPath("$[0].arrival").value("2027-03-12T16:15:00"));
    }

    @Test
    void rejectsAMissingOrInvalidDate() throws Exception {
        mvc.perform(get("/items").param("origin", "LON").param("destination", "NYC"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/items").param("origin", "LON").param("destination", "NYC").param("date", "12/03/2027"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsALimitOutOfRange() throws Exception {
        mvc.perform(get("/items").param("origin", "LON").param("destination", "NYC")
                        .param("date", "2027-03-12").param("limit", "1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsOneFlightWithSeatsForADate() throws Exception {
        when(flights.findById("FL00001")).thenReturn(Optional.of(CHEAP));
        when(holds.available(Map.of("FL00001", 200), DAY, DAY.plusDays(1))).thenReturn(Map.of("FL00001", 199));

        mvc.perform(get("/items/FL00001").param("date", "2027-03-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flightNumber").value("TF1001"))
                .andExpect(jsonPath("$.seatsAvailable").value(199));
    }

    @Test
    void returnsOneFlightWithoutADate() throws Exception {
        when(flights.findById("FL00001")).thenReturn(Optional.of(CHEAP));

        mvc.perform(get("/items/FL00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").doesNotExist());
        verify(holds, org.mockito.Mockito.never()).available(anyMap(), any(), any());
    }

    @Test
    void unknownFlightIsNotFound() throws Exception {
        when(flights.findById("NOPE")).thenReturn(Optional.empty());

        mvc.perform(get("/items/NOPE")).andExpect(status().isNotFound());
    }
}
