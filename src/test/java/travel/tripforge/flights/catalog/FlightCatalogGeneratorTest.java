package travel.tripforge.flights.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class FlightCatalogGeneratorTest {

    @Test
    void generatesTheConfiguredVolumeOnTheConfiguredRoutes() {
        List<Flight> flights = FlightCatalogGenerator.generate(new SeedProperties(true, 50, 2000, 42));

        assertThat(flights).hasSize(2000);
        Set<String> routes = flights.stream().map(f -> f.origin() + "-" + f.destination()).collect(Collectors.toSet());
        assertThat(routes).hasSize(50).contains("LON-NYC", "NYC-LON");
        assertThat(flights).extracting(Flight::id).doesNotHaveDuplicates();
        assertThat(flights).allSatisfy(f -> {
            assertThat(f.fare()).isPositive();
            assertThat(f.seats()).isBetween(120, 319);
            assertThat(f.departureTime()).matches("\\d{2}:\\d{2}");
        });
    }

    @Test
    void faresAreInTheOriginCurrency() {
        List<Flight> flights = FlightCatalogGenerator.generate(new SeedProperties(true, 2, 10, 42));

        assertThat(flights).filteredOn(f -> f.origin().equals("LON")).allMatch(f -> f.currency().equals("GBP"));
        assertThat(flights).filteredOn(f -> f.origin().equals("NYC")).allMatch(f -> f.currency().equals("USD"));
    }

    @Test
    void isDeterministic() {
        SeedProperties p = new SeedProperties(true, 10, 100, 7);

        assertThat(FlightCatalogGenerator.generate(p)).isEqualTo(FlightCatalogGenerator.generate(p));
    }
}
