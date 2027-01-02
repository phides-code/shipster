package shipster.domain;

import java.util.List;
import java.util.Optional;

public final class Agent {

    private static final int STARTING_CREDITS = 1_000;

    private final String callsign;
    private final int credits;
    private final List<Ship> ships;

    private Agent(String callsign, int credits, List<Ship> ships) {
        this.callsign = callsign;
        this.credits = credits;
        this.ships = List.copyOf(ships);
    }

    public static Agent starter(String callsign, Ship ship) {
        return new Agent(callsign, STARTING_CREDITS, List.of(ship));
    }

    public static Agent restore(String callsign, int credits, List<Ship> ships) {
        return new Agent(callsign, credits, ships);
    }

    Agent withShip(Ship changed) {
        return new Agent(callsign, credits, ships.stream()
                .map(ship -> ship.symbol().equals(changed.symbol()) ? changed : ship)
                .toList());
    }

    public String callsign() {
        return callsign;
    }

    public int credits() {
        return credits;
    }

    public List<Ship> ships() {
        return ships;
    }

    public Optional<Ship> ship(String symbol) {
        return ships.stream()
                .filter(ship -> ship.symbol().equals(symbol))
                .findFirst();
    }
}
