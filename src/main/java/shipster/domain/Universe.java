package shipster.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class Universe {

    private static final String STARTING_SYSTEM = "SOL";
    private static final String STARTING_STATION = "SOL-STATION";
    private static final Pattern CALLSIGN = Pattern.compile("^[A-Z0-9_-]{3,12}$");

    private final Map<String, StarSystem> systems;
    private final Map<String, Agent> agents = new LinkedHashMap<>();
    private final Object agentsLock = new Object();

    public Universe(Collection<StarSystem> systems) {
        this.systems = new LinkedHashMap<>();
        for (StarSystem system : systems) {
            this.systems.put(system.symbol(), system);
        }
    }

    public Agent register(String callsign) {
        return register(callsign, NewAgentStore.NONE);
    }

    public Agent register(String callsign, NewAgentStore store) {
        if (callsign == null || !CALLSIGN.matcher(callsign).matches()) {
            throw new InvalidCallsignException(callsign);
        }
        synchronized (agentsLock) {
            if (agents.containsKey(callsign)) {
                throw new CallsignTakenException(callsign);
            }
            Waypoint station = system(STARTING_SYSTEM).waypoint(STARTING_STATION);
            Ship ship = Ship.starter(callsign, station);
            Agent agent = Agent.starter(callsign, ship);
            store.save(agent);
            agents.put(callsign, agent);
            return agent;
        }
    }

    public Ship navigate(String callsign, String shipSymbol, String destination, Instant now) {
        synchronized (agentsLock) {
            Agent agent = agent(callsign);
            Ship departed = agent.ship(shipSymbol).orElseThrow().depart(waypoint(destination), now);
            replaceShip(callsign, departed);
            return departed;
        }
    }

    /** Finishes every trip that is due at {@code now}. */
    public void advance(Instant now) {
        synchronized (agentsLock) {
            for (Agent agent : List.copyOf(agents.values())) {
                for (Ship ship : agent.ships()) {
                    if (ship.hasDueTrip(now)) {
                        replaceShip(agent.callsign(), ship.arrive());
                    }
                }
            }
        }
    }

    private void replaceShip(String callsign, Ship changed) {
        agents.put(callsign, agent(callsign).withShip(changed));
    }

    public Agent agent(String callsign) {
        synchronized (agentsLock) {
            Agent agent = agents.get(callsign);
            if (agent == null) {
                throw new IllegalArgumentException("Unknown agent: " + callsign);
            }
            return agent;
        }
    }

    public static Universe milestoneOne(SavedAgentSource source) {
        Universe universe = milestoneOne();
        for (Agent agent : source.load(universe::waypoint)) {
            universe.agents.put(agent.callsign(), agent);
        }
        return universe;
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

    public List<StarSystem> systems() {
        return List.copyOf(systems.values());
    }

    public String systemOf(String waypointSymbol) {
        for (StarSystem system : systems.values()) {
            if (system.hasWaypoint(waypointSymbol)) {
                return system.symbol();
            }
        }
        throw new IllegalArgumentException("Unknown waypoint: " + waypointSymbol);
    }

    private Waypoint waypoint(String symbol) {
        return system(systemOf(symbol)).waypoint(symbol);
    }

    public StarSystem system(String symbol) {
        return findSystem(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Unknown system: " + symbol));
    }

    public Optional<StarSystem> findSystem(String symbol) {
        return Optional.ofNullable(systems.get(symbol));
    }

    private static StarSystem starSystem(
            String symbol, double x, double y, double z, List<Waypoint> waypoints) {
        return new StarSystem(symbol, new Coordinates(x, y, z), waypoints);
    }

    private static Waypoint waypoint(
            String symbol, WaypointType type, double x, double y, double z) {
        return new Waypoint(symbol, type, new Coordinates(x, y, z), initialMineSite(symbol, type));
    }

    private static MineSite initialMineSite(String symbol, WaypointType type) {
        return switch (type) {
            case ASTEROID_FIELD -> MineSite.full(Set.of("IRON_ORE", "HYDROGEN"));
            case PLANET -> MineSite.full(planetYields(symbol));
            case STATION, JUMP_GATE -> null;
        };
    }

    private static Set<String> planetYields(String symbol) {
        if (symbol.equals("EARTH") || symbol.equals("PROXIMA-B")) {
            return Set.of("HYDROGEN", "FOOD");
        }
        return Set.of("HYDROGEN");
    }
}
