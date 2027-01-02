package shipster.domain;

import java.util.Collection;
import java.util.function.Function;

@FunctionalInterface
public interface SavedAgentSource {

    /**
     * Loads every saved agent. {@code waypoints} resolves a waypoint symbol to the waypoint
     * of the universe being built, and must be used to place each ship.
     */
    Collection<Agent> load(Function<String, Waypoint> waypoints);
}
