package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class UniversePersistenceTest {

    private static final int TIMEOUT_SECONDS = 5;

    @Test
    void savedAgentIsRestoredIntoANewUniverse() {
        List<Agent> savedAgents = new ArrayList<>();
        NewAgentStore store = savedAgents::add;
        Universe.milestoneOne().register("PHILOSOPHER", store);

        Universe restored = Universe.milestoneOne(waypoints -> savedAgents);

        Agent agent = restored.agent("PHILOSOPHER");
        assertEquals("PHILOSOPHER", agent.callsign());
        assertEquals(1_000, agent.credits());
        assertEquals("PHILOSOPHER-1", agent.ships().getFirst().symbol());
    }

    @Test
    void failedSaveLeavesNoAgent() {
        Universe universe = Universe.milestoneOne();
        IllegalStateException failure = new IllegalStateException("disk full");
        NewAgentStore failingStore = agent -> {
            throw failure;
        };

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class, () -> universe.register("PHILOSOPHER", failingStore));

        assertSame(failure, thrown);
        assertThrows(IllegalArgumentException.class, () -> universe.agent("PHILOSOPHER"));
        assertEquals("PHILOSOPHER", universe.register("PHILOSOPHER").callsign());
    }

    @Test
    void savesNeverOverlap() throws Exception {
        Universe universe = Universe.milestoneOne();
        CountDownLatch firstSaveStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstSave = new CountDownLatch(1);
        CountDownLatch secondSaveStarted = new CountDownLatch(1);
        Thread first = new Thread(() -> universe.register("PHILOSOPHER", agent -> {
            firstSaveStarted.countDown();
            await(releaseFirstSave);
        }));
        Thread second = new Thread(
                () -> universe.register("SKEPTIC", agent -> secondSaveStarted.countDown()));

        first.start();
        try {
            assertTrue(firstSaveStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            second.start();
            awaitBlockedOrFinished(second);

            assertFalse(secondSaveStarted.getCount() == 0, "The second save overlapped the first");
        } finally {
            releaseFirstSave.countDown();
        }
        awaitFinished(first);
        awaitFinished(second);

        assertEquals("PHILOSOPHER", universe.agent("PHILOSOPHER").callsign());
        assertEquals("SKEPTIC", universe.agent("SKEPTIC").callsign());
    }

    private static void awaitBlockedOrFinished(Thread thread) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (thread.getState() != Thread.State.BLOCKED && thread.isAlive()) {
            assertTrue(System.nanoTime() < deadline, "The second registration never settled");
            Thread.sleep(1);
        }
    }

    private static void awaitFinished(Thread thread) throws InterruptedException {
        thread.join(TimeUnit.SECONDS.toMillis(TIMEOUT_SECONDS));
        assertFalse(thread.isAlive(), "Registration did not finish");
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
