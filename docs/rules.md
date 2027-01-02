# Shipster rules

Milestone 1. This document is the source of truth for game behavior. The API and the domain model follow these rules.

## 1. Scope

Shipster is a persistent, headless spaceship navigating game. Players write bots that act through an HTTP API.

Milestone 1 includes:

- One shared universe
- Multiple agents
- Navigation, jumps, mining, trading, and hydrogen fuel
- A world tick that moves the economy

Milestone 1 excludes:

- NPCs
- Pirates and combat
- Contracts
- Buying additional ships
- Ship upgrades
- A graphical client

## 2. Universe

The universe contains three star systems. Each system has galactic coordinates `x, y, z`. Distance between systems is the Euclidean distance of those coordinates.

| System  | Role                                        | Station | Galactic coordinates |
| ------- | ------------------------------------------- | ------- | -------------------- |
| SOL     | Starting system, market, consumer           | Yes     | `(0, 0, 0)`          |
| PROXIMA | Near mining system: hydrogen, ore, and food | No      | `(10, 0, 0)`         |
| SIRIUS  | Far system: second market and industry      | Yes     | `(0, 18, 0)`         |

Jump distances and costs, same for every ship class:

| Jump             | Distance   | Hydrogen | Small-ship duration |
| ---------------- | ---------- | -------- | ------------------- |
| SOL ↔ PROXIMA    | 10         | 10       | 30 seconds          |
| SOL ↔ SIRIUS     | 18         | 18       | 54 seconds          |
| PROXIMA ↔ SIRIUS | about 20.6 | 21       | about 62 seconds    |

A ship at a jump gate may jump directly to any other system's gate, if the tank holds enough hydrogen. Cost and time follow the 3D distance between the two systems.

Each waypoint has local coordinates `x, y, z` inside its system. Distance inside a system is the Euclidean distance of those local coordinates.

### SOL waypoints

| Waypoint    | Type           | Local coordinates |
| ----------- | -------------- | ----------------- |
| SOL-GATE    | Jump gate      | `(0, 0, 0)`       |
| SOL-STATION | Station        | `(2, 0, 0)`       |
| EARTH       | Planet         | `(0, 2, 0)`       |
| SOL-BELT    | Asteroid field | `(2, 2, 0)`       |

### PROXIMA waypoints

| Waypoint     | Type           | Local coordinates |
| ------------ | -------------- | ----------------- |
| PROXIMA-GATE | Jump gate      | `(0, 0, 0)`       |
| PROXIMA-B    | Planet         | `(0, 2, 0)`       |
| PROXIMA-BELT | Asteroid field | `(2, 2, 0)`       |

### SIRIUS waypoints

| Waypoint       | Type           | Local coordinates |
| -------------- | -------------- | ----------------- |
| SIRIUS-GATE    | Jump gate      | `(0, 0, 0)`       |
| SIRIUS-STATION | Station        | `(2, 0, 0)`       |
| SIRIUS-B       | Planet         | `(0, 2, 0)`       |
| SIRIUS-BELT    | Asteroid field | `(2, 2, 0)`       |

Adjacent hops of 2 units take 6 seconds for a small ship. The diagonal from a station or belt to a planet is about 2.8 units and takes about 8.5 seconds.

### Waypoints

A waypoint is a named place in a system. Type and capabilities:

| Type           | Population | Mineable | Market | Jump |
| -------------- | ---------- | -------- | ------ | ---- |
| Planet         | Yes        | Yes      | No     | No   |
| Asteroid field | No         | Yes      | No     | No   |
| Station        | Yes        | No       | Yes    | No   |
| Jump gate      | No         | No       | No     | Yes  |

Planets and stations have population. A station's population is smaller than a planet's. In milestone 1 the population number is recorded and does not yet scale demand. Station demand uses the fixed rates in section 10. PROXIMA-B records unmet food demand; that system has no station.

### Extraction yields

| Site           | Yields                                        |
| -------------- | --------------------------------------------- |
| Asteroid field | Iron ore, hydrogen                            |
| Planet         | Hydrogen; EARTH and PROXIMA-B also yield food |
| Station        | Nothing                                       |
| Jump gate      | Nothing                                       |

Metal is never mined. Industrial stations produce it from iron ore.

SOL's planet and PROXIMA's planet yield food. SIRIUS's planet yields only hydrogen.

## 3. Agents

Registration creates:

- An agent with a unique callsign
- An API token
- Credits: 1,000
- One small ship, docked at the SOL station

The starting ship has:

- Empty cargo hold
- Fuel tank half full of hydrogen
- Enough starting credits to buy a little hydrogen or food

Each agent sees and commands only its own ships and credits. Markets, waypoints, and the universe clock are shared.

### Registration and ownership

- **R1.** A callsign is 3 to 12 characters: uppercase letters, digits, `_`, and `-`.
- **R2.** An agent's first ship is named `<callsign>-1`.
- **R3.** The token is shown once, at registration, and is required to read or command your own agent and ships. A lost token can't be recovered, but an admin can replace it.
- **R4.** Another agent's ship is reported as not found, exactly like a ship that doesn't exist.
- **R5.** Agents, tokens, credits, and ships survive a server restart.

## 4. Ships

A ship belongs to one agent. It has:

- Class: small, medium, or large
- Cargo hold
- Fuel tank
- Cruise speed
- Location: a waypoint, or in transit between waypoints
- Status: `IDLE`, `IN_TRANSIT`, or `EXTRACTING`

Class sets hold size, tank size, and cruise speed. Larger ships carry more, hold more hydrogen, and travel faster. Speed is in distance units per minute.

| Class  | Cargo hold | Fuel tank | Cruise speed |
| ------ | ---------- | --------- | ------------ |
| Small  | 40         | 100       | 20           |
| Medium | 80         | 200       | 25           |
| Large  | 150        | 350       | 30           |

A new small ship starts with 50 hydrogen in the tank.

Hydrogen in the tank is fuel. Hydrogen in the cargo hold is goods. Only tank hydrogen is burned.

Milestone 1 starts every agent with a small ship. Medium and large classes exist so the rules and later shipyard work have a place to land. Buying those ships is out of scope until a later milestone.

## 5. Time and actions

Travel and mining take real time.

A ship may start an action only when all of these are true:

- Status is `IDLE`
- The ship is present at the waypoint the action requires
- The action's other rules are satisfied

A ship that is `IN_TRANSIT` or `EXTRACTING` cannot start another action.

When a trip or an extract finishes, the ship becomes `IDLE` at the destination or the mining site at that moment. The change happens whether or not any bot reads the ship or attempts an action.

The universe clock is wall-clock time. Ship arrival and extract completion follow that clock. The once-a-minute economy tick does not land ships or finish extracts.

## 6. Travel

### In-system navigation

A ship may navigate from its current waypoint to another waypoint in the same system.

- Hydrogen cost: none
- Duration: local distance divided by cruise speed
- On start: status becomes `IN_TRANSIT`
- On arrival: status becomes `IDLE` at the destination

Navigation is refused if the ship is not idle, or if the destination is in another system.

### Jumps

A ship may jump only when it is idle at a jump gate.

- Destination: the gate of any other system
- Hydrogen cost: 1 hydrogen per unit of 3D distance between the two systems, rounded up to a whole unit. The same jump costs the same hydrogen for every ship class
- Duration: that same distance divided by cruise speed
- Fuel is taken from the tank when the jump starts
- Arrival is at the destination gate

A jump is refused unless the tank holds enough hydrogen for the whole trip. The ship stays where it is.

Because in-system travel costs no hydrogen, a ship that arrives at a gate with an empty tank can still navigate to a planet or asteroid field, mine hydrogen, and refuel.

## 7. Mining

Extract is legal when the ship is idle at a mineable waypoint: a planet or an asteroid field.

- Duration of one extract: 15 seconds
- The agent names one good the site yields
- Yield: 5 units of that good, limited by free hold space and by the site's remaining stock of that good
- Status during the extract: `EXTRACTING`
- When the extract ends: goods enter the hold, site stock falls, status returns to `IDLE`

Each mine site starts full. For each good it yields:

- Maximum stock: 200
- Regeneration: 10 units per world tick, without exceeding 200

A full hold, an empty site, or a ship that is not idle and present causes the extract to be refused.

## 8. Hydrogen and refueling

Ships burn hydrogen from the tank. In-system flight burns none. Jumps burn the trip cost.

An idle ship may transfer hydrogen from its cargo hold into its tank, anywhere. Transfer is limited by free tank space and by cargo hydrogen on hand.

Buying hydrogen at a station always places it in the cargo hold. The agent then transfers to the tank if the ship needs fuel.

Hydrogen may be bought and sold for credits.

## 9. Markets

Markets exist only on stations.

A station market trades four goods:

- Hydrogen
- Iron ore
- Metal
- Food

An agent may buy or sell any of these goods, limited by:

- The ship's presence, idle, at that station
- Free cargo space, when buying
- Cargo on hand, when selling
- Station stock, when buying
- Agent credits, when buying
- Station payment: stations always have enough credits to buy goods from agents

Each station starts with 100 units of each of the four goods.

Base prices and target stock:

| Good     | Base price | Target stock |
| -------- | ---------- | ------------ |
| Hydrogen | 10         | 100          |
| Iron ore | 15         | 100          |
| Food     | 20         | 100          |
| Metal    | 30         | 100          |

The station's sell price to an agent, in credits per unit:

```
sellPrice = max(1, round(basePrice * targetStock / max(currentStock, 1)))
```

The station's buy price from an agent is 90% of that sell price, rounded to the nearest credit, and at least 1.

A purchase or sale uses the price quoted before that trade. After the trade, stock changes. The next quote uses the new stock.

A station cannot sell more than it has in stock.

## 10. Industry and demand

Population:

| Type    | Population |
| ------- | ---------- |
| Planet  | 10,000     |
| Station | 1,000      |

In milestone 1, demand uses fixed station rates rather than a population formula. Scaling demand by population is deferred. When that scaling arrives, a planet remains the larger source of demand.

Each station, on the world tick:

- Consumes 5 food from stock
- Consumes 2 metal from stock

If stock is short, the station consumes what it has and records the unmet amount.

PROXIMA-B records unmet food demand of 5 per tick. That shortage does not move any market price in milestone 1, because PROXIMA has no station. Hauling food to PROXIMA has no market.

SIRIUS-STATION is industrial. On the world tick it converts iron ore into metal: 4 ore become 2 metal, limited by ore on hand. SOL-STATION consumes metal and food; it does not refine ore.

## 11. World tick

About once a minute the universe:

1. Consumes food and metal from station stock according to demand
2. Converts iron ore into metal at industrial stations
3. Regenerates mine-site stock, without exceeding each site's maximum
4. Reprices each market from current stock

Player actions happen between ticks and change stock immediately. The next tick continues from that new state.

No NPC ships act on the tick in milestone 1. If agents do not deliver ore and food, stations run short and prices rise.

### Persistence

- **R6.** Market stock and mine-site stock survive a server restart.

## 12. What a bot can observe

The API must let a bot read:

- Systems, coordinates, and waypoints
- Waypoints, types, coordinates, and capabilities
- Market stock and prices
- Mine-site remaining stock and maximum stock, publicly
- Own credits, ships, location, status, tank, cargo, and the completion time of a trip or extract

## 13. Deferred

These are intentionally later than milestone 1:

- Scaling demand by population level
- A market or delivery point for PROXIMA's unmet demand
- Buying medium and large ships
- Ship upgrades
- Finite station credit balances
