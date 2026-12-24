package shipster.domain;

public enum ShipClass {
    SMALL(40, 100, 20);

    private final int holdCapacity;
    private final int tankCapacity;
    private final int cruiseSpeed;

    ShipClass(int holdCapacity, int tankCapacity, int cruiseSpeed) {
        this.holdCapacity = holdCapacity;
        this.tankCapacity = tankCapacity;
        this.cruiseSpeed = cruiseSpeed;
    }

    public int holdCapacity() {
        return holdCapacity;
    }

    public int tankCapacity() {
        return tankCapacity;
    }

    public int cruiseSpeed() {
        return cruiseSpeed;
    }
}
