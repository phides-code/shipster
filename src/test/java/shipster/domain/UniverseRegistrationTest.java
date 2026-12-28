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
import org.junit.jupiter.api.Test;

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
