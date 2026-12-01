package travel.tripforge.flights.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A scheduled flight that operates every day. Seats per day are {@code seats}; what is left on a
 * given day is {@code seats} minus that day's holds.
 *
 * @param departureTime local departure time, {@code HH:mm}
 * @param fare          base fare per seat, in {@code currency} (the origin's currency)
 */
@Document("flights")
@CompoundIndex(name = "route_fare", def = "{'origin': 1, 'destination': 1, 'fare': 1}")
public record Flight(
        @Id String id,
        String flightNumber,
        String airline,
        String origin,
        String destination,
        String departureTime,
        int durationMinutes,
        int seats,
        double fare,
        String currency) {
}
