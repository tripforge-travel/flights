package travel.tripforge.flights.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates a deterministic test catalog. Route k connects cities k/2 and k/2+1 of {@link Cities#ALL},
 * outbound for even k and return for odd k, so the first routes are LON-NYC and NYC-LON.
 */
public final class FlightCatalogGenerator {

    private static final String[] AIRLINES = {"TripForge Air", "Atlantic Blue", "SkyLink", "Northern Wings", "Pacific Jet"};

    private FlightCatalogGenerator() {
    }

    public static List<Flight> generate(SeedProperties p) {
        Random random = new Random(p.randomSeed());
        List<Cities.City> cities = Cities.ALL;
        int routes = Math.max(1, p.routes());
        List<Flight> flights = new ArrayList<>(p.flightsPerDay());
        int seq = 0;
        for (int r = 0; r < routes; r++) {
            int pair = (r / 2) % (cities.size() - 1);
            Cities.City a = cities.get(pair);
            Cities.City b = cities.get(pair + 1);
            Cities.City origin = r % 2 == 0 ? a : b;
            Cities.City destination = r % 2 == 0 ? b : a;
            int perRoute = p.flightsPerDay() / routes + (r < p.flightsPerDay() % routes ? 1 : 0);
            int duration = 60 + random.nextInt(720);
            double routeUsd = 60 + duration * (0.6 + random.nextDouble() * 0.6);
            for (int i = 0; i < perRoute; i++) {
                int minuteOfDay = (int) ((long) i * 1440 / perRoute) + random.nextInt(Math.max(1, 1440 / perRoute));
                minuteOfDay = Math.min(minuteOfDay, 1439);
                double fareUsd = routeUsd * (0.75 + random.nextDouble() * 0.7);
                seq++;
                flights.add(new Flight(
                        "FL%05d".formatted(seq),
                        "TF%04d".formatted(1000 + seq),
                        AIRLINES[random.nextInt(AIRLINES.length)],
                        origin.code(),
                        destination.code(),
                        "%02d:%02d".formatted(minuteOfDay / 60, minuteOfDay % 60),
                        duration + random.nextInt(31) - 15,
                        120 + random.nextInt(200),
                        Cities.localAmount(fareUsd, origin.currency()),
                        origin.currency()));
            }
        }
        return flights;
    }
}
