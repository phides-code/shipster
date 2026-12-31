package shipster.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class StarSystem {

    private final String symbol;
    private final Coordinates coordinates;
    private final Map<String, Waypoint> waypoints;

    public StarSystem(String symbol, Coordinates coordinates, Collection<Waypoint> waypoints) {
        this.symbol = symbol;
        this.coordinates = coordinates;
        this.waypoints = new LinkedHashMap<>();
        for (Waypoint waypoint : waypoints) {
            this.waypoints.put(waypoint.symbol(), waypoint);
        }
    }

    public String symbol() {
        return symbol;
    }

    public Coordinates coordinates() {
        return coordinates;
    }

    public Set<String> waypointSymbols() {
        return Set.copyOf(waypoints.keySet());
    }

    public List<Waypoint> waypoints() {
        return List.copyOf(waypoints.values());
    }

    public boolean hasWaypoint(String symbol) {
        return waypoints.containsKey(symbol);
    }

    public Waypoint waypoint(String symbol) {
        return findWaypoint(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Unknown waypoint: " + symbol));
    }

    public Optional<Waypoint> findWaypoint(String symbol) {
        return Optional.ofNullable(waypoints.get(symbol));
    }
}
