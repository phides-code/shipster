# Shipster domain sketch

Milestone 1. This sketch names the objects that keep [rules.md](rules.md). The HTTP adapter in [openapi.yaml](../api/openapi.yaml) translates requests into these operations and translates the results back. Persistence, the scheduler, and HTTP stay outside this model.

## Boundaries

```text
HTTP adapter  ->  Universe operations  ->  domain objects
Scheduler     ->  Universe.advance(now)
Universe      ->  NewAgentStore        (saves each new agent)
Universe      ->  SavedAgentSource     (loads saved agents at startup)
```

The domain owns these two storage interfaces. `Universe.register` takes a `NewAgentStore` and saves the new agent before accepting it. If saving fails, the agent does not exist. For each registration, the HTTP adapter supplies `NewAgentStore` as a callback that carries the token hash and asks the persistence adapter to save it alongside the agent, so the domain never sees it. At startup, `Universe` builds its systems and then loads saved agents from a `SavedAgentSource`, which the persistence adapter implements.

The domain does not parse JSON, read tokens, or open a database. It receives already-identified commands: this agent, this ship, this waypoint, this good, this quantity, this time.

A query returns state. A command either changes state or refuses with a domain error. Those errors map to the API `error.code` values.

## Objects

### Universe

The persistent world. It owns the clock, the systems, the agents, and the ships.

Responsibilities:

- Register an agent and grant the starting ship
- Look up systems, waypoints, markets, and an agent's ships
- Accept ship commands after checking that the agent owns the ship
- Advance time: finish due trips and extracts; once a minute, run the economy

`advance(now)` is the single heartbeat. It uses one clock. Motion and mining complete when their time has come. The economy steps when a minute has passed.

### StarSystem

A named star system with galactic coordinates and a set of waypoints.

It can measure distance to another system. It does not decide whether a jump is legal. The ship and the universe do that.

### Waypoint

A named place in a system, with local coordinates and a type: planet, asteroid field, station, or jump gate.

Capabilities are composed, not inherited:

| Capability | Present on |
| --- | --- |
| Population | Planet, station |
| MineSite | Planet, asteroid field |
| Market | Station |
| Jump gate | Jump gate |

A waypoint answers what it is and what it can do. It does not fly ships or move credits.

### MineSite

Stock of each good the site yields, with a maximum of 200.

- `canYield(good)`
- `extract(good, requested)` removes up to `requested` and returns the amount taken
- `regenerate()` adds 10 per good, without exceeding the maximum

### Market

Station stock and prices for hydrogen, iron ore, metal, and food.

- `quote()` returns stock, buy price, and sell price
- `sellPrice(good)` and `buyPrice(good)` follow the rules formula
- `remove(good, quantity)` for a purchase
- `add(good, quantity)` for a sale
- `consume(food, metal)` on the economy tick
- `refine()` only at SIRIUS-STATION: 4 ore become 2 metal, limited by ore on hand

A market does not know about ships. The purchase operation checks presence, hold space, and credits.

### Agent

Callsign, token identity, credits, and the ships it owns.

- `debit(credits)` and `credit(credits)` refuse a negative balance
- Registration starts at 1,000 credits

The token itself is an edge concern. The domain needs to know which agent is acting.

### Ship

One vessel owned by one agent.

State:

- Class, hold capacity, tank capacity, cruise speed
- Tank hydrogen and cargo
- Location and status: `IDLE`, `IN_TRANSIT`, or `EXTRACTING`
- Transit details when flying
- Extraction details when mining: good and completion time

Commands, each refused unless the ship is idle and the other rules hold:

- `navigate(destination, now)` — same system, no hydrogen, duration from local distance and speed
- `jump(destinationSystem, now)` — must be at a gate, destination is another system, burn tank hydrogen, duration from galactic distance and speed
- `extract(good, now)` — must be at a mineable waypoint, site must yield the good, hold must have room, site must have stock
- `transferHydrogen(quantity)` — cargo to tank, limited by both

Arrival and extract completion are not ship commands from the bot. `Universe.advance(now)` finishes them:

- Trip due: `IDLE` at the destination
- Extract due: goods enter the hold, site stock falls, `IDLE` at the site

A ship does not reprice a market or change an agent's credits.

## Operations

These are the domain use cases the API will call.

| API | Domain operation |
| --- | --- |
| `POST /register` | `Universe.register(callsign, store)` |
| `GET /systems...` | `Universe` lookups |
| `GET /my/agent`, `GET /my/ships` | Agent and ship lookups |
| `POST .../navigate` | `Universe.navigate(agent, ship, waypoint, now)` |
| `POST .../jump` | `Universe.jump(agent, ship, system, now)` |
| `POST .../extract` | `Universe.extract(agent, ship, good, now)` |
| `POST .../transfer` | `Universe.transferHydrogen(agent, ship, quantity)` |
| `POST .../purchase` | `Universe.purchase(agent, ship, good, quantity)` |
| `POST .../sell` | `Universe.sell(agent, ship, good, quantity)` |

Purchase and sale are universe operations because they touch ship cargo, agent credits, and market stock together. The price is the quote before stock changes.

## Time

One clock. `now` is an input to commands and to `advance`. Tests can freeze time.

When a trip or extract starts, the ship records its completion time. When `advance(now)` sees that time has come, the ship is finished. A later read only reports that state.

On startup, `advance(now)` must finish any trip or extract whose time passed while the process was down.

## First tests

These tests specify behavior. They should fail if the rule is broken.

Registration:

- A new agent receives 1,000 credits and one small ship idle at SOL-STATION, hold empty, tank 50
- A duplicate callsign is refused

Travel:

- Navigate from SOL-STATION to EARTH sets `IN_TRANSIT` and an arrival about 8.5 seconds later for a small ship
- After arrival time, `advance` leaves the ship `IDLE` at EARTH
- Navigate to a waypoint in another system is refused
- A busy ship cannot navigate

Jumps:

- Jump from SOL-GATE to PROXIMA burns 10 hydrogen and arrives at PROXIMA-GATE
- Jump from SOL-STATION is refused
- Jump with 9 hydrogen in the tank is refused and the ship stays put
- Jump from SOL to SIRIUS burns 18 hydrogen

Mining:

- Extract iron ore at SOL-BELT takes 15 seconds, then adds up to 5 ore and reduces site stock
- Extract at SOL-STATION is refused
- Extract metal is refused
- Extract with a full hold is refused

Hydrogen:

- Transfer moves cargo hydrogen into the tank
- Transfer cannot overfill the tank
- Purchase of hydrogen adds cargo, not tank fuel

Trade:

- Buy at SOL-STATION reduces credits and market stock, and fills cargo
- Sell increases credits and market stock, and empties cargo
- Trade away from the station is refused
- A sale uses the buy price quoted before the trade

Economy:

- One economy step consumes 5 food and 2 metal at each station
- SIRIUS refines 4 ore into 2 metal when ore is available
- Mine sites regenerate 10, without exceeding 200
- PROXIMA-B unmet food demand does not change any market price

Ownership:

- An agent cannot command another agent's ship

## What this sketch leaves out

Java packages, SQL tables, and HTTP status mapping. Those follow once the stories slice this model into implementable steps.
