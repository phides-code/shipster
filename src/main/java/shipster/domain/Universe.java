package shipster.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Universe {

    private final Map<String, StarSystem> systems;

    public Universe(Collection<StarSystem> systems) {
        this.systems = new LinkedHashMap<>();
        for (StarSystem system : systems) {
            this.systems.put(system.symbol(), system);
        }
    }

    public static Universe milestoneOne() {
        return new Universe(List.of(
                starSystem("SOL", 0, 0, 0, List.of(
                        waypoint("SOL-GATE", WaypointType.JUMP_GATE, 0, 0, 0),
                        waypoint("SOL-STATION", WaypointType.STATION, 2, 0, 0),
                        waypoint("EARTH", WaypointType.PLANET, 0, 2, 0),
                        waypoint("SOL-BELT", WaypointType.ASTEROID_FIELD, 2, 2, 0))),
                starSystem("PROXIMA", 10, 0, 0, List.of(
                        waypoint("PROXIMA-GATE", WaypointType.JUMP_GATE, 0, 0, 0),
                        waypoint("PROXIMA-B", WaypointType.PLANET, 0, 2, 0),
                        waypoint("PROXIMA-BELT", WaypointType.ASTEROID_FIELD, 2, 2, 0))),
                starSystem("SIRIUS", 0, 18, 0, List.of(
                        waypoint("SIRIUS-GATE", WaypointType.JUMP_GATE, 0, 0, 0),
                        waypoint("SIRIUS-STATION", WaypointType.STATION, 2, 0, 0),
                        waypoint("SIRIUS-B", WaypointType.PLANET, 0, 2, 0),
                        waypoint("SIRIUS-BELT", WaypointType.ASTEROID_FIELD, 2, 2, 0)))));
    }

    public Set<String> systemSymbols() {
        return Set.copyOf(systems.keySet());
    }

    public StarSystem system(String symbol) {
        StarSystem system = systems.get(symbol);
        if (system == null) {
            throw new IllegalArgumentException("Unknown system: " + symbol);
        }
        return system;
    }

    private static StarSystem starSystem(
            String symbol, double x, double y, double z, List<Waypoint> waypoints) {
        return new StarSystem(symbol, new Coordinates(x, y, z), waypoints);
    }

    private static Waypoint waypoint(
            String symbol, WaypointType type, double x, double y, double z) {
        return new Waypoint(symbol, type, new Coordinates(x, y, z));
    }
}
