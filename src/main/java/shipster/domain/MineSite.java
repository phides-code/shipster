package shipster.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class MineSite {

    static final int STARTING_STOCK = 200;

    private final Map<String, Integer> currentByGood;
    private final Map<String, Integer> maxByGood;

    private MineSite(Set<String> goods) {
        Map<String, Integer> stock = new LinkedHashMap<>();
        for (String good : goods) {
            stock.put(good, STARTING_STOCK);
        }
        this.currentByGood = Map.copyOf(stock);
        this.maxByGood = Map.copyOf(stock);
    }

    static MineSite full(Set<String> goods) {
        return new MineSite(goods);
    }

    public Set<String> goods() {
        return currentByGood.keySet();
    }

    public int current(String good) {
        return currentByGood.get(good);
    }

    public int max(String good) {
        return maxByGood.get(good);
    }
}
