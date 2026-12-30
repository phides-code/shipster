package shipster.domain;

public final class InvalidCallsignException extends RuntimeException {

    public InvalidCallsignException(String callsign) {
        super("Invalid callsign: " + callsign);
    }
}
