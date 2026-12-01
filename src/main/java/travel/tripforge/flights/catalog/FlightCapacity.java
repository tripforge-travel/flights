package travel.tripforge.flights.catalog;

import org.springframework.stereotype.Component;
import travel.tripforge.flights.holds.CapacityProvider;

import java.util.OptionalInt;

@Component
public class FlightCapacity implements CapacityProvider {

    private final FlightRepository flights;

    public FlightCapacity(FlightRepository flights) {
        this.flights = flights;
    }

    @Override
    public OptionalInt capacityOf(String itemId) {
        return flights.findById(itemId).map(f -> OptionalInt.of(f.seats())).orElse(OptionalInt.empty());
    }
}
