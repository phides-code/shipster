package shipster.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import shipster.domain.Agent;
import shipster.domain.CallsignTakenException;
import shipster.domain.Cargo;
import shipster.domain.Coordinates;
import shipster.domain.InvalidCallsignException;
import shipster.domain.MineSite;
import shipster.domain.Ship;
import shipster.domain.StarSystem;
import shipster.domain.Universe;
import shipster.domain.Waypoint;

public final class ApiServer {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String AUTHENTICATED_CALLSIGN = "authenticatedCallsign";
    private static final Logger LOG = LoggerFactory.getLogger(ApiServer.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final Universe universe;
    private final RegistrationStore store;
    private final AgentAccounts accounts;
    private final Javalin http;

    public ApiServer(Universe universe, RegistrationStore store) {
        this.universe = universe;
        this.store = store;
        this.accounts = new AgentAccounts(universe, store);
        this.http = Javalin.create(config -> config.showJavalinBanner = false);
        http.get("/health", this::health);
        http.post("/register", this::register);
        http.before("/my/*", this::requireAuthenticatedAgent);
        http.before("/systems", this::requireAuthenticatedAgent);
        http.before("/systems/*", this::requireAuthenticatedAgent);
        http.get("/my/agent", this::myAgent);
        http.get("/my/ships", this::myShips);
        http.get("/my/ships/{ship}", this::myShip);
        http.get("/systems", this::listSystems);
        http.get("/systems/{system}", this::getSystem);
        http.get("/systems/{system}/waypoints", this::listWaypoints);
        http.get("/systems/{system}/waypoints/{waypoint}", this::getWaypoint);
    }

    /** Port 0 binds any free port; {@link #port()} reports the one chosen. */
    public void start(int port) {
        http.start(port);
    }

    public void stop() {
        http.stop();
        store.close();
    }

    public int port() {
        return http.port();
    }

    private void health(Context context) {
        context.json(new HealthResponse("UP", universe.systemSymbols().size()));
    }

    private void register(Context context) {
        Optional<RegisterRequest> request = readRegisterRequest(context.body());
        if (request.isEmpty()) {
            refuse(context, 400, "INVALID_REQUEST", "Registration request could not be read");
            return;
        }
        AgentAccounts.Registration registration;
        try {
            registration = accounts.register(request.get().callsign());
        } catch (InvalidCallsignException exception) {
            refuse(
                    context,
                    400,
                    "INVALID_REQUEST",
                    "Callsign must be 3 to 12 characters: uppercase letters, digits, _ and -");
            return;
        } catch (CallsignTakenException exception) {
            refuse(context, 409, "CALLSIGN_TAKEN", "Callsign is already taken");
            return;
        } catch (StorageException exception) {
            LOG.error("Registration failed", exception);
            refuse(context, 500, "INTERNAL_ERROR", "Registration could not be completed");
            return;
        }
        Agent agent = registration.agent();
        context.status(201).json(new RegisterResponse(
                registration.token(),
                new AgentResponse(agent.callsign(), agent.credits()),
                shipResponse(agent.ships().getFirst())));
    }

    private static Optional<RegisterRequest> readRegisterRequest(String body) {
        try {
            JsonNode root = JSON.readTree(body);
            if (root == null || !root.isObject()) {
                return Optional.empty();
            }
            JsonNode callsign = root.get("callsign");
            if (callsign == null || !callsign.isTextual()) {
                return Optional.empty();
            }
            return Optional.of(new RegisterRequest(callsign.asText()));
        } catch (JsonProcessingException exception) {
            return Optional.empty();
        }
    }

    private void requireAuthenticatedAgent(Context context) {
        String callsign = callsignFromBearerToken(context);
        if (callsign == null) {
            refuse(context, 401, "UNAUTHORIZED", "A valid token is required");
            context.skipRemainingHandlers();
            return;
        }
        context.attribute(AUTHENTICATED_CALLSIGN, callsign);
    }

    private String callsignFromBearerToken(Context context) {
        String authorization = context.header("Authorization");
        if (authorization == null || !startsWithBearerScheme(authorization)) {
            return null;
        }
        return accounts.callsign(authorization.substring(BEARER_PREFIX.length()));
    }

    private static boolean startsWithBearerScheme(String authorization) {
        return authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }

    private void myAgent(Context context) {
        Agent agent = authenticatedAgent(context);
        context.json(new AgentResponse(agent.callsign(), agent.credits()));
    }

    private void myShips(Context context) {
        Agent agent = authenticatedAgent(context);
        context.json(agent.ships().stream().map(this::shipResponse).toList());
    }

    private void myShip(Context context) {
        Agent agent = authenticatedAgent(context);
        Optional<Ship> ship = agent.ship(context.pathParam("ship"));
        if (ship.isEmpty()) {
            refuse(context, 404, "NOT_FOUND", "Ship not found");
            return;
        }
        context.json(shipResponse(ship.get()));
    }

    private void listSystems(Context context) {
        context.json(universe.systems().stream().map(this::systemResponse).toList());
    }

    private void getSystem(Context context) {
        Optional<StarSystem> system = universe.findSystem(context.pathParam("system"));
        if (system.isEmpty()) {
            refuse(context, 404, "NOT_FOUND", "System not found");
            return;
        }
        context.json(systemResponse(system.get()));
    }

    private void listWaypoints(Context context) {
        Optional<StarSystem> found = universe.findSystem(context.pathParam("system"));
        if (found.isEmpty()) {
            refuse(context, 404, "NOT_FOUND", "System not found");
            return;
        }
        StarSystem system = found.get();
        context.json(system.waypoints().stream()
                .map(waypoint -> waypointResponse(system, waypoint))
                .toList());
    }

    private void getWaypoint(Context context) {
        Optional<StarSystem> found = universe.findSystem(context.pathParam("system"));
        if (found.isEmpty()) {
            refuse(context, 404, "NOT_FOUND", "System not found");
            return;
        }
        StarSystem system = found.get();
        Optional<Waypoint> waypoint = system.findWaypoint(context.pathParam("waypoint"));
        if (waypoint.isEmpty()) {
            refuse(context, 404, "NOT_FOUND", "Waypoint not found");
            return;
        }
        context.json(waypointResponse(system, waypoint.get()));
    }

    private static WaypointResponse waypointResponse(StarSystem system, Waypoint waypoint) {
        Coordinates coordinates = waypoint.coordinates();
        return new WaypointResponse(
                waypoint.symbol(),
                system.symbol(),
                waypoint.type().name(),
                new CoordinatesResponse(coordinates.x(), coordinates.y(), coordinates.z()),
                new WaypointCapabilitiesResponse(
                        waypoint.mineable(), waypoint.hasMarket(), waypoint.jumpGate()),
                populationResponse(waypoint),
                waypoint.mineSite().map(ApiServer::mineSiteResponse).orElse(null));
    }

    private static Integer populationResponse(Waypoint waypoint) {
        OptionalInt population = waypoint.population();
        return population.isPresent() ? population.getAsInt() : null;
    }

    private static MineSiteResponse mineSiteResponse(MineSite site) {
        return new MineSiteResponse(site.goods().stream()
                .map(good -> new MineStockResponse(good, site.current(good), site.max(good)))
                .toList());
    }

    private SystemResponse systemResponse(StarSystem system) {
        Coordinates coordinates = system.coordinates();
        return new SystemResponse(
                system.symbol(),
                new CoordinatesResponse(coordinates.x(), coordinates.y(), coordinates.z()),
                List.copyOf(system.waypointSymbols()));
    }

    private Agent authenticatedAgent(Context context) {
        return universe.agent(context.attribute(AUTHENTICATED_CALLSIGN));
    }

    private static void refuse(Context context, int status, String code, String message) {
        context.status(status).json(new ErrorResponse(new ApiError(code, message)));
    }

    private static List<CargoItemResponse> cargoResponse(Cargo cargo) {
        return cargo.unitsByGood().entrySet().stream()
                .map(entry -> new CargoItemResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private ShipResponse shipResponse(Ship ship) {
        return new ShipResponse(
                ship.symbol(),
                ship.shipClass().name(),
                ship.status().name(),
                ship.holdCapacity(),
                ship.tankCapacity(),
                ship.cruiseSpeed(),
                ship.tankHydrogen(),
                cargoResponse(ship.cargo()),
                new LocationResponse(
                        universe.systemOf(ship.location().symbol()),
                        ship.location().symbol()));
    }

    private record HealthResponse(String status, int systems) {
    }

    private record RegisterRequest(String callsign) {
    }

    private record RegisterResponse(String token, AgentResponse agent, ShipResponse ship) {
    }

    private record AgentResponse(String callsign, int credits) {
    }

    private record SystemResponse(
            String symbol, CoordinatesResponse coordinates, List<String> waypointSymbols) {
    }

    private record CoordinatesResponse(double x, double y, double z) {
    }

    private record WaypointResponse(
            String symbol,
            String system,
            String type,
            CoordinatesResponse coordinates,
            WaypointCapabilitiesResponse capabilities,
            Integer population,
            MineSiteResponse mineSite) {
    }

    private record WaypointCapabilitiesResponse(boolean mineable, boolean market, boolean jumpGate) {
    }

    private record MineSiteResponse(List<MineStockResponse> stocks) {
    }

    private record MineStockResponse(String good, int current, int max) {
    }

    private record ShipResponse(
            String symbol,
            @JsonProperty("class") String shipClass,
            String status,
            int holdCapacity,
            int tankCapacity,
            int cruiseSpeed,
            int tankHydrogen,
            List<CargoItemResponse> cargo,
            LocationResponse location) {
    }

    private record CargoItemResponse(String good, int quantity) {
    }

    private record LocationResponse(String system, String waypoint) {
    }

    private record ErrorResponse(ApiError error) {
    }

    private record ApiError(String code, String message) {
    }
}
