package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UniversePersistenceTest {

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
}
