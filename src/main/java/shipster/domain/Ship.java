package shipster.domain;

public final class Ship {

    private static final int STARTING_TANK_HYDROGEN = 50;

    private final String symbol;
    private final ShipClass shipClass;
    private final ShipStatus status;
    private final Waypoint location;
    private final Cargo cargo;
    private final int tankHydrogen;

    private Ship(
            String symbol,
            ShipClass shipClass,
            ShipStatus status,
            Waypoint location,
            Cargo cargo,
            int tankHydrogen) {
        this.symbol = symbol;
        this.shipClass = shipClass;
        this.status = status;
        this.location = location;
        this.cargo = cargo;
        this.tankHydrogen = tankHydrogen;
    }

    public static Ship starter(String callsign, Waypoint location) {
        return new Ship(
                callsign + "-1",
                ShipClass.SMALL,
                ShipStatus.IDLE,
                location,
                Cargo.empty(),
                STARTING_TANK_HYDROGEN);
    }

    /** Rebuilds a ship from saved state. Cargo is not saved yet, so the hold is empty. */
    public static Ship restore(
            String symbol,
            ShipClass shipClass,
            ShipStatus status,
            Waypoint location,
            int tankHydrogen) {
        return new Ship(symbol, shipClass, status, location, Cargo.empty(), tankHydrogen);
    }

    public String symbol() {
        return symbol;
    }

    public ShipClass shipClass() {
        return shipClass;
    }

    public ShipStatus status() {
        return status;
    }

    public Waypoint location() {
        return location;
    }

    public Cargo cargo() {
        return cargo;
    }

    public int tankHydrogen() {
        return tankHydrogen;
    }

    public int holdCapacity() {
        return shipClass.holdCapacity();
    }

    public int tankCapacity() {
        return shipClass.tankCapacity();
    }

    public int cruiseSpeed() {
        return shipClass.cruiseSpeed();
    }
}
