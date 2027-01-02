package shipster.domain;

@FunctionalInterface
public interface NewAgentStore {

    /** For a universe kept only in memory. */
    NewAgentStore NONE = agent -> { };

    void save(Agent agent);
}
