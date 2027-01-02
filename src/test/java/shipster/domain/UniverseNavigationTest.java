package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UniverseNavigationTest {

    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");

    @ParameterizedTest
    @CsvSource({"EARTH, 8485", "SOL-GATE, 6000"})
    void navigatingStartsATripTimedByDistance(String destination, long millis) {
        Universe universe = Universe.milestoneOne();
        universe.register("PHILOSOPHER");

        Ship returned = universe.navigate("PHILOSOPHER", "PHILOSOPHER-1", destination, NOW);

        Ship ship = universe.agent("PHILOSOPHER").ship("PHILOSOPHER-1").orElseThrow();
        assertEquals(ShipStatus.IN_TRANSIT, returned.status());
        assertEquals(ShipStatus.IN_TRANSIT, ship.status());
        assertEquals("SOL-STATION", ship.location().symbol());
        assertEquals(50, ship.tankHydrogen());

        Trip trip = ship.trip().orElseThrow();
        assertEquals("SOL-STATION", trip.origin().symbol());
        assertEquals(destination, trip.destination().symbol());
        assertEquals(NOW, trip.departureTime());
        assertEquals(NOW.plusMillis(millis), trip.arrivalTime());
    }
}
