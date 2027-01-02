package shipster.domain;

import java.time.Instant;

public record Trip(
        Waypoint origin, Waypoint destination, Instant departureTime, Instant arrivalTime) {

    boolean isDue(Instant now) {
        return !now.isBefore(arrivalTime);
    }
}
