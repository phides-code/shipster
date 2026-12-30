package shipster.domain;

import java.util.Map;

public final class Cargo {

    private final Map<String, Integer> unitsByGood;

    private Cargo(Map<String, Integer> unitsByGood) {
        this.unitsByGood = Map.copyOf(unitsByGood);
    }

    public static Cargo empty() {
        return new Cargo(Map.of());
    }

    public boolean isEmpty() {
        return unitsByGood.isEmpty();
    }

    /** Units held of each good. The returned map cannot be changed. */
    public Map<String, Integer> unitsByGood() {
        return unitsByGood;
    }
}
