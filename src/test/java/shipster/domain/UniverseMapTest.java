package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UniverseMapTest {

    private Universe universe;

    @BeforeEach
    void loadMilestoneOneMap() {
        universe = Universe.milestoneOne();
    }

    @Test
    void loadsSolProximaAndSirius() {
        assertEquals(Set.of("SOL", "PROXIMA", "SIRIUS"), universe.systemSymbols());
        assertEquals(new Coordinates(0, 0, 0), universe.system("SOL").coordinates());
        assertEquals(new Coordinates(10, 0, 0), universe.system("PROXIMA").coordinates());
        assertEquals(new Coordinates(0, 18, 0), universe.system("SIRIUS").coordinates());
    }

    @Test
    void solHasTheWaypointsAndLocalCoordinatesFromTheRules() {
        StarSystem sol = universe.system("SOL");

        assertEquals(
                Set.of("SOL-GATE", "SOL-STATION", "EARTH", "SOL-BELT"),
                sol.waypointSymbols());
        assertEquals(new Coordinates(0, 0, 0), sol.waypoint("SOL-GATE").coordinates());
        assertEquals(new Coordinates(2, 0, 0), sol.waypoint("SOL-STATION").coordinates());
        assertEquals(new Coordinates(0, 2, 0), sol.waypoint("EARTH").coordinates());
        assertEquals(new Coordinates(2, 2, 0), sol.waypoint("SOL-BELT").coordinates());
    }

    @Test
    void proximaAndSiriusHaveTheWaypointsFromTheRules() {
        assertEquals(
                Set.of("PROXIMA-GATE", "PROXIMA-B", "PROXIMA-BELT"),
                universe.system("PROXIMA").waypointSymbols());
        assertEquals(
                Set.of("SIRIUS-GATE", "SIRIUS-STATION", "SIRIUS-B", "SIRIUS-BELT"),
                universe.system("SIRIUS").waypointSymbols());
    }

    @Test
    void earthIsAPopulatedPlanetWithNoMarket() {
        Waypoint earth = universe.system("SOL").waypoint("EARTH");

        assertEquals(WaypointType.PLANET, earth.type());
        assertEquals(10_000, earth.population());
        assertTrue(earth.mineable());
        assertFalse(earth.hasMarket());
        assertFalse(earth.jumpGate());
    }

    @Test
    void solStationIsAMarket() {
        Waypoint station = universe.system("SOL").waypoint("SOL-STATION");

        assertEquals(WaypointType.STATION, station.type());
        assertEquals(1_000, station.population());
        assertTrue(station.hasMarket());
        assertFalse(station.mineable());
    }

    @Test
    void solBeltIsAMineableAsteroidField() {
        Waypoint belt = universe.system("SOL").waypoint("SOL-BELT");

        assertEquals(WaypointType.ASTEROID_FIELD, belt.type());
        assertTrue(belt.mineable());
        assertFalse(belt.hasMarket());
        assertEquals(0, belt.population());
    }
}