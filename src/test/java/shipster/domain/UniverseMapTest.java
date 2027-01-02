package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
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
    void proximaWaypointsHaveTheTypesAndLocalCoordinatesFromTheRules() {
        StarSystem proxima = universe.system("PROXIMA");

        assertWaypoint(proxima, "PROXIMA-GATE", WaypointType.JUMP_GATE, new Coordinates(0, 0, 0));
        assertWaypoint(proxima, "PROXIMA-B", WaypointType.PLANET, new Coordinates(0, 2, 0));
        assertWaypoint(proxima, "PROXIMA-BELT", WaypointType.ASTEROID_FIELD, new Coordinates(2, 2, 0));
    }

    @Test
    void siriusWaypointsHaveTheTypesAndLocalCoordinatesFromTheRules() {
        StarSystem sirius = universe.system("SIRIUS");

        assertWaypoint(sirius, "SIRIUS-GATE", WaypointType.JUMP_GATE, new Coordinates(0, 0, 0));
        assertWaypoint(sirius, "SIRIUS-STATION", WaypointType.STATION, new Coordinates(2, 0, 0));
        assertWaypoint(sirius, "SIRIUS-B", WaypointType.PLANET, new Coordinates(0, 2, 0));
        assertWaypoint(sirius, "SIRIUS-BELT", WaypointType.ASTEROID_FIELD, new Coordinates(2, 2, 0));
    }

    private static void assertWaypoint(
            StarSystem system, String symbol, WaypointType type, Coordinates coordinates) {
        Waypoint waypoint = system.waypoint(symbol);
        assertEquals(type, waypoint.type(), symbol);
        assertEquals(coordinates, waypoint.coordinates(), symbol);
    }

    @Test
    void earthIsAPopulatedPlanetWithNoMarket() {
        Waypoint earth = universe.system("SOL").waypoint("EARTH");

        assertEquals(WaypointType.PLANET, earth.type());
        assertEquals(OptionalInt.of(10_000), earth.population());
        assertTrue(earth.mineable());
        assertFalse(earth.hasMarket());
        assertFalse(earth.jumpGate());
    }

    @Test
    void solStationIsAMarket() {
        Waypoint station = universe.system("SOL").waypoint("SOL-STATION");

        assertEquals(WaypointType.STATION, station.type());
        assertEquals(OptionalInt.of(1_000), station.population());
        assertTrue(station.hasMarket());
        assertFalse(station.mineable());
    }

    @Test
    void solBeltIsAMineableAsteroidField() {
        Waypoint belt = universe.system("SOL").waypoint("SOL-BELT");

        assertEquals(WaypointType.ASTEROID_FIELD, belt.type());
        assertTrue(belt.mineable());
        assertFalse(belt.hasMarket());
        assertEquals(OptionalInt.empty(), belt.population());
    }

    @Test
    void mineSitesStartFull() {
        assertFullSite("SOL", "SOL-BELT", Set.of("IRON_ORE", "HYDROGEN"));
        assertFullSite("PROXIMA", "PROXIMA-BELT", Set.of("IRON_ORE", "HYDROGEN"));
        assertFullSite("SIRIUS", "SIRIUS-BELT", Set.of("IRON_ORE", "HYDROGEN"));
        assertFullSite("SOL", "EARTH", Set.of("HYDROGEN", "FOOD"));
        assertFullSite("PROXIMA", "PROXIMA-B", Set.of("HYDROGEN", "FOOD"));
        assertFullSite("SIRIUS", "SIRIUS-B", Set.of("HYDROGEN"));

        assertNoMineSite("SOL", "SOL-STATION");
        assertNoMineSite("SOL", "SOL-GATE");
        assertNoMineSite("PROXIMA", "PROXIMA-GATE");
        assertNoMineSite("SIRIUS", "SIRIUS-STATION");
        assertNoMineSite("SIRIUS", "SIRIUS-GATE");
    }

    private void assertFullSite(String system, String waypoint, Set<String> goods) {
        MineSite site = universe.system(system).waypoint(waypoint).mineSite().orElseThrow();
        assertEquals(goods, site.goods());
        for (String good : goods) {
            assertEquals(200, site.current(good), good);
            assertEquals(200, site.max(good), good);
        }
    }

    private void assertNoMineSite(String system, String waypoint) {
        assertTrue(universe.system(system).waypoint(waypoint).mineSite().isEmpty());
    }
}