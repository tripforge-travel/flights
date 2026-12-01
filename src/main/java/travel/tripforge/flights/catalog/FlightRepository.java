package travel.tripforge.flights.catalog;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface FlightRepository extends MongoRepository<Flight, String> {

    List<Flight> findByOriginAndDestination(String origin, String destination, Pageable page);
}
