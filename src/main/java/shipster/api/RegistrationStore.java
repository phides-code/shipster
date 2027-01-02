package shipster.api;

import java.util.Map;
import shipster.domain.Agent;

/** Keeps each registered agent together with the hash of its token. */
public interface RegistrationStore extends AutoCloseable {

    /** Saves both or neither. Throws {@link StorageException} if saving fails. */
    void save(Agent agent, String tokenHash);

    /** The callsign that owns each saved token hash. */
    Map<String, String> callsignsByTokenHash();

    @Override
    void close();
}
