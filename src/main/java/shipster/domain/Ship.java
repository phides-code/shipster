package shipster.domain;

import java.time.Instant;
import java.util.Optional;

/** A ship at one moment. Changes produce a new instance. */
public final class Ship {

    private static final int STARTING_TANK_HYDROGEN = 50;
    private static final int MILLIS_PER_MINUTE = 60_000;

    private final String symbol;
    private final ShipClass shipClass;
    private final ShipStatus status;
    private final Waypoint location;
    private final Cargo cargo;
    private final int tankHydrogen;
    private final Trip trip;

    private Ship(
            String symbol,
            ShipClass shipClass,
            ShipStatus status,
            Waypoint location,
            Cargo cargo,
            int tankHydrogen,
            Trip trip) {
        this.symbol = symbol;
        this.shipClass = shipClass;
        this.status = status;
        this.location = location;
        this.cargo = cargo;
        this.tankHydrogen = tankHydrogen;
        this.trip = trip;
    }

    public static Ship starter(String callsign, Waypoint location) {
        return new Ship(
                callsign + "-1",
                ShipClass.SMALL,
                ShipStatus.IDLE,
                location,
                Cargo.empty(),
                STARTING_TANK_HYDROGEN,
                null);
    }

    /** Rebuilds a ship from saved state. Cargo is not saved yet, so the hold is empty. */
    public static Ship restore(
            String symbol,
            ShipClass shipClass,
            ShipStatus status,
            Waypoint location,
            int tankHydrogen) {
        return new Ship(symbol, shipClass, status, location, Cargo.empty(), tankHydrogen, null);
    }

    Ship depart(Waypoint destination, Instant now) {
        if (status != ShipStatus.IDLE) {
            throw new ShipNotIdleException(symbol);
        }
        Instant arrival = now.plusMillis(travelMillisTo(destination));
        Trip departure = new Trip(location, destination, now, arrival);
        return new Ship(
                symbol,
                shipClass,
                ShipStatus.IN_TRANSIT,
                location,
                cargo,
                tankHydrogen,
                departure);
    }

    boolean hasDueTrip(Instant now) {
        return trip != null && trip.isDue(now);
    }

    Ship arrive() {
        return new Ship(
                symbol, shipClass, ShipStatus.IDLE, trip.destination(), cargo, tankHydrogen, null);
    }

    private long travelMillisTo(Waypoint destination) {
        double distance = location.coordinates().distanceTo(destination.coordinates());
        return Math.round(distance / cruiseSpeed() * MILLIS_PER_MINUTE);
    }

    public Optional<Trip> trip() {
        return Optional.ofNullable(trip);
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
