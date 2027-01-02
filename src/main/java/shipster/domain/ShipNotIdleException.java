package shipster.domain;

public final class ShipNotIdleException extends RuntimeException {

    public ShipNotIdleException(String shipSymbol) {
        super("Ship is not idle: " + shipSymbol);
    }
}
