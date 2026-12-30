package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class UniverseRegistrationTest {

    @Test
    void newAgentGetsCreditsAndASmallShipAtSolStation() {
        Universe universe = Universe.milestoneOne();

        Agent agent = universe.register("PHILOSOPHER");

        assertEquals("PHILOSOPHER", agent.callsign());
        assertEquals(1_000, agent.credits());
        assertEquals(1, agent.ships().size());

        Ship ship = agent.ships().getFirst();
        assertEquals("PHILOSOPHER-1", ship.symbol());
        assertEquals(ShipClass.SMALL, ship.shipClass());
        assertEquals(ShipStatus.IDLE, ship.status());
        assertEquals("SOL-STATION", ship.location().symbol());
        assertTrue(ship.cargo().isEmpty());
        assertEquals(50, ship.tankHydrogen());
    }

    @ParameterizedTest
    @MethodSource("callsigns")
    void callsignMustMatchTheFormat(String callsign, boolean accepted) {
        Universe universe = Universe.milestoneOne();

        if (accepted) {
            assertEquals(callsign, universe.register(callsign).callsign());
            return;
        }
        assertThrows(InvalidCallsignException.class, () -> universe.register(callsign));
        assertThrows(IllegalArgumentException.class, () -> universe.agent(callsign));
        assertEquals("PHILOSOPHER", universe.register("PHILOSOPHER").callsign());
    }

    static Stream<Arguments> callsigns() {
        return Stream.of(
                Arguments.of(null, false),
                Arguments.of("AB", false),
                Arguments.of("ABCDEFGHIJKLM", false),
                Arguments.of("ABC", true),
                Arguments.of("ABCDEFGHIJKL", true),
                Arguments.of("philosopher", false),
                Arguments.of("PHI LOSOPHER", false),
                Arguments.of("A_1-B", true));
    }

    @Test
    void duplicateCallsignIsRefusedAndTheFirstAgentIsKept() {
        Universe universe = Universe.milestoneOne();
        Agent first = universe.register("PHILOSOPHER");

        assertThrows(CallsignTakenException.class, () -> universe.register("PHILOSOPHER"));

        Agent kept = universe.agent("PHILOSOPHER");
        assertSame(first, kept);
        assertEquals(1_000, kept.credits());
        assertEquals("PHILOSOPHER-1", kept.ships().getFirst().symbol());
    }

    @Test
    void simultaneousRegistrationsCannotShareACallsign() throws Exception {
        for (int round = 0; round < 200; round++) {
            assertOneRegistrationWins(Universe.milestoneOne(), "PHILOSOPHER", 32);
        }
    }

    private static void assertOneRegistrationWins(Universe universe, String callsign, int threads)
            throws Exception {
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        List<Throwable> unexpected = Collections.synchronizedList(new ArrayList<>());
        List<Thread> workers = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            Thread worker = new Thread(() -> {
                ready.countDown();
                await(start);
                try {
                    universe.register(callsign);
                    successes.incrementAndGet();
                } catch (CallsignTakenException ignored) {
                } catch (Throwable error) {
                    unexpected.add(error);
                }
            });
            workers.add(worker);
            worker.start();
        }

        await(ready);
        start.countDown();
        for (Thread worker : workers) {
            worker.join();
        }

        assertTrue(unexpected.isEmpty(), unexpected::toString);
        assertEquals(1, successes.get());
        assertEquals(callsign, universe.agent(callsign).callsign());
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
