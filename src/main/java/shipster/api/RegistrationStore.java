package shipster.api;

import java.util.Map;
import shipster.domain.Agent;

/** Keeps each registered agent together with the hash of its token. */
public interface RegistrationStore extends AutoCloseable {

    void save(Agent agent, String tokenHash);

    /** The callsign that owns each saved token hash. */
    Map<String, String> callsignsByTokenHash();

    @Override
    void close();
}
