package shipster.api;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AgentTokens {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, String> callsignsByToken = new ConcurrentHashMap<>();

    public String issue(String callsign) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        callsignsByToken.put(token, callsign);
        return token;
    }

    public String callsign(String token) {
        return callsignsByToken.get(token);
    }
}
