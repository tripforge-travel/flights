package travel.tripforge.flights.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.flights.catalog.Flight;
import travel.tripforge.flights.catalog.FlightRepository;
import travel.tripforge.flights.holds.HoldExceptions;
import travel.tripforge.flights.holds.HoldService;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/items")
public class ItemsController {

    private final FlightRepository flights;
    private final HoldService holds;

    public ItemsController(FlightRepository flights, HoldService holds) {
        this.flights = flights;
        this.holds = holds;
    }

    /** Flights on a route that operate on {@code date} with at least {@code passengers} seats left, cheapest first. */
    @GetMapping
    public List<FlightItem> search(
            @RequestParam @Pattern(regexp = "[A-Za-z]{3}") String origin,
            @RequestParam @Pattern(regexp = "[A-Za-z]{3}") String destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "1") @Min(1) @Max(9) int passengers,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        List<Flight> found = flights.findByOriginAndDestination(origin.toUpperCase(Locale.ROOT),
                destination.toUpperCase(Locale.ROOT), PageRequest.of(0, limit, Sort.by("fare")));
        Map<String, Integer> seats = holds.available(
                found.stream().collect(Collectors.toMap(Flight::id, Flight::seats)), date, date.plusDays(1));
        return found.stream()
                .filter(f -> seats.get(f.id()) >= passengers)
                .map(f -> FlightItem.of(f, date, seats.get(f.id())))
                .toList();
    }

    /** One flight; with {@code date}, also its seats left on that day. */
    @GetMapping("/{id}")
    public FlightItem get(@PathVariable String id,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Flight flight = flights.findById(id).orElseThrow(() -> new HoldExceptions.ItemNotFound(id));
        Integer seats = date == null ? null
                : holds.available(Map.of(flight.id(), flight.seats()), date, date.plusDays(1)).get(flight.id());
        return FlightItem.of(flight, date, seats);
    }
}
