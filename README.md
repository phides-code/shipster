# Shipster

A persistent, headless spaceship navigating game. You play by writing a bot, in any language, that talks to an HTTP API.

Bots mine asteroid fields and planets, haul goods between star systems, and trade at stations where prices follow supply. Hydrogen is both the fuel and a trade good. There are no pirates and no combat: the challenge is distance, fuel, and scarcity.

## Status

Early development. The server loads the universe map and supports agent registration. A registered agent can use its token to read its own credits and ships, and to read systems, waypoints, capabilities, and mine-site stock. Agents are kept in memory and are lost when the server stops. Travel, mining, and trading are not built yet.

Milestone 1 is a playable API: registration, travel, jumps, mining, trading, and an economy that moves once a minute.

## Requirements

- Java 21
- Maven 3.9 or later

## Build and test

```bash
mvn test
```

## Run

```bash
mvn compile exec:java
```

The server listens on port 8080. Check it with:

```bash
curl http://localhost:8080/health
```

## Documentation

- [Game rules](docs/rules.md): the source of truth for behavior
- [API contract](api/openapi.yaml): the planned HTTP API, in OpenAPI 3
- [Domain sketch](docs/domain.md): the objects that keep the rules

### Browse the API contract

With Docker, run this from the project root, then open <http://localhost:8081>. Press Ctrl+C to stop it.

```bash
docker run --rm -p 127.0.0.1:8081:80 \
  -v "$(pwd)/api/openapi.yaml:/usr/share/nginx/html/openapi.yaml:ro" \
  -e SPEC_URL=openapi.yaml \
  redocly/redoc
```

With Node.js, build a single HTML file and open `target/api.html`:

```bash
npx @redocly/cli build-docs api/openapi.yaml -o target/api.html
```

## Layout

```text
api/                             OpenAPI contract
docs/                            Rules and domain sketch
src/main/java/shipster/api/      HTTP server
src/main/java/shipster/domain/   Game model, free of HTTP and SQL
src/test/java/shipster/          Tests, in matching packages
```
