package shipster.domain;

import java.util.Optional;
import java.util.OptionalInt;

public final class Waypoint {

    private final String symbol;
    private final WaypointType type;
    private final Coordinates coordinates;
    private final MineSite mineSite;

    public Waypoint(String symbol, WaypointType type, Coordinates coordinates, MineSite mineSite) {
        this.symbol = symbol;
        this.type = type;
        this.coordinates = coordinates;
        this.mineSite = mineSite;
    }

    public String symbol() {
        return symbol;
    }

    public WaypointType type() {
        return type;
    }

    public Coordinates coordinates() {
        return coordinates;
    }

    public OptionalInt population() {
        return switch (type) {
            case PLANET -> OptionalInt.of(10_000);
            case STATION -> OptionalInt.of(1_000);
            case ASTEROID_FIELD, JUMP_GATE -> OptionalInt.empty();
        };
    }

    public boolean mineable() {
        return type == WaypointType.PLANET || type == WaypointType.ASTEROID_FIELD;
    }

    public boolean hasMarket() {
        return type == WaypointType.STATION;
    }

    public boolean jumpGate() {
        return type == WaypointType.JUMP_GATE;
    }

    public Optional<MineSite> mineSite() {
        return Optional.ofNullable(mineSite);
    }
}
