package travel.tripforge.flights.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Test catalog loaded on first start (when the collection is empty).
 *
 * @param routes        number of routes (each city pair is served in both directions)
 * @param flightsPerDay flights operating per day across all routes
 * @param randomSeed    seed for the generator, so every environment gets the same catalog
 */
@ConfigurationProperties("catalog.seed")
public record SeedProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("10") int routes,
        @DefaultValue("100") int flightsPerDay,
        @DefaultValue("42") long randomSeed) {
}
