package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;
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

        Ship ship = shipOf(universe, "PHILOSOPHER");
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

    @Test
    void advanceFinishesADueTrip() {
        Universe universe = Universe.milestoneOne();
        universe.register("PHILOSOPHER");
        universe.register("SKEPTIC");
        universe.navigate("PHILOSOPHER", "PHILOSOPHER-1", "SOL-GATE", NOW);
        universe.navigate("SKEPTIC", "SKEPTIC-1", "EARTH", NOW);
        Instant arrival = NOW.plusMillis(6_000);

        universe.advance(arrival.minusMillis(1));
        assertEquals(ShipStatus.IN_TRANSIT, shipOf(universe, "PHILOSOPHER").status());

        universe.advance(arrival);
        Ship arrived = shipOf(universe, "PHILOSOPHER");
        assertEquals(ShipStatus.IDLE, arrived.status());
        assertEquals("SOL-GATE", arrived.location().symbol());
        assertTrue(arrived.trip().isEmpty());
        assertEquals(ShipStatus.IN_TRANSIT, shipOf(universe, "SKEPTIC").status());
    }

    @Test
    void busyShipCannotNavigate() {
        Universe universe = Universe.milestoneOne();
        universe.register("PHILOSOPHER");
        Ship departed = universe.navigate("PHILOSOPHER", "PHILOSOPHER-1", "EARTH", NOW);

        assertThrows(ShipNotIdleException.class, () -> universe.navigate(
                "PHILOSOPHER", "PHILOSOPHER-1", "SOL-GATE", NOW.plusSeconds(1)));

        assertEquals(departed.trip(), shipOf(universe, "PHILOSOPHER").trip());
    }

    private static Ship shipOf(Universe universe, String callsign) {
        return universe.agent(callsign).ship(callsign + "-1").orElseThrow();
    }
}
