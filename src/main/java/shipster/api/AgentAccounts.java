package shipster.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import shipster.domain.Agent;
import shipster.domain.Universe;

/** Registers agents with their tokens and identifies the agent a token belongs to. */
final class AgentAccounts {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final Universe universe;
    private final RegistrationStore store;
    private final Map<String, String> callsignsByTokenHash;

    AgentAccounts(Universe universe, RegistrationStore store) {
        this.universe = universe;
        this.store = store;
        this.callsignsByTokenHash = new ConcurrentHashMap<>(store.callsignsByTokenHash());
    }

    /** Registers an agent and saves it with a new token. The token works only once saved. */
    Registration register(String callsign) {
        String token = newToken();
        String tokenHash = hash(token);
        Agent agent = universe.register(callsign, newAgent -> store.save(newAgent, tokenHash));
        callsignsByTokenHash.put(tokenHash, agent.callsign());
        return new Registration(token, agent);
    }

    String callsign(String token) {
        return callsignsByTokenHash.get(hash(token));
    }

    private String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String hash(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] digest = sha256.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    record Registration(String token, Agent agent) {
    }
}
