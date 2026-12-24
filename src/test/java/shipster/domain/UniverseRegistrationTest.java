package shipster.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
