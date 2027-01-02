package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UniversePersistenceTest {

    @Test
    void savedAgentIsRestoredIntoANewUniverse() {
        List<Agent> savedAgents = new ArrayList<>();
        NewAgentStore store = savedAgents::add;
        Universe.milestoneOne().register("PHILOSOPHER", store);

        Universe restored = Universe.milestoneOne(savedAgents);

        Agent agent = restored.agent("PHILOSOPHER");
        assertEquals("PHILOSOPHER", agent.callsign());
        assertEquals(1_000, agent.credits());
        assertEquals("PHILOSOPHER-1", agent.ships().getFirst().symbol());
    }
}
