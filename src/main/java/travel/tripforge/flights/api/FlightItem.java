package travel.tripforge.flights.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import travel.tripforge.flights.catalog.Flight;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A flight as the API returns it. {@code fare} is the base fare per seat in {@code currency};
 * {@code date}, {@code departure}, {@code arrival} and {@code seatsAvailable} are set when a date is given.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlightItem(
        String id,
        String flightNumber,
        String airline,
        String origin,
        String destination,
        String departureTime,
        int durationMinutes,
        BigDecimal fare,
        String currency,
        LocalDate date,
        LocalDateTime departure,
        LocalDateTime arrival,
        Integer seatsAvailable) {

    static FlightItem of(Flight f, LocalDate date, Integer seatsAvailable) {
        LocalDateTime departure = date == null ? null : date.atTime(LocalTime.parse(f.departureTime()));
        return new FlightItem(f.id(), f.flightNumber(), f.airline(), f.origin(), f.destination(), f.departureTime(),
                f.durationMinutes(), BigDecimal.valueOf(f.fare()).setScale(2, RoundingMode.HALF_UP), f.currency(),
                date, departure, departure == null ? null : departure.plusMinutes(f.durationMinutes()), seatsAvailable);
    }
}
