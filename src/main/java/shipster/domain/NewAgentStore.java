package shipster.domain;

@FunctionalInterface
public interface NewAgentStore {

    /** For a universe kept only in memory. */
    NewAgentStore NONE = agent -> { };

    /**
     * Saves a newly registered agent. {@link Universe} calls this after checking the callsign
     * and before accepting the agent, and never runs two saves at once.
     *
     * <p>If this throws, the agent is not accepted and the exception reaches the caller of
     * {@code register}. The store must then leave nothing saved for this agent.
     */
    void save(Agent agent);
}
