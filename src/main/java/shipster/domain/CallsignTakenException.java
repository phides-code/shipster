package shipster.domain;

public final class CallsignTakenException extends RuntimeException {

    public CallsignTakenException(String callsign) {
        super("Callsign taken: " + callsign);
    }
}
