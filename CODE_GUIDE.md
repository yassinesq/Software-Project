# Yallah Nsafro — Code Guide

Read this first. It explains the whole backend in simple English:
what every package and every class does, and in which order to read the code.

---

## 1. The big picture (the architecture in one page)

The app has two halves:

- **frontend/** — the website (HTML, CSS, JavaScript). It runs in the browser.
- **backend/** — a Java program (Spring Boot). It does two jobs: it *serves* the
  website files, and it answers the website's data requests at `/api/...` addresses.

When the website needs data, it calls the backend. Example addresses:

| Address | What it answers |
|---|---|
| `GET /api/health` | Are the live flight/hotel providers switched on? |
| `GET /api/fares` | The fare table from `backend/data/db.json` |
| `GET /api/flights` | Real flight offers from Duffel (or `{live:false}` in demo mode) |
| `GET /api/hotels` | Real hotel prices from LiteAPI (or `{live:false}` in demo mode) |
| `POST /api/plan` | **The full Java planning flow**: build an itinerary + budget for a trip |
| `POST /api/account/signup`, `/login`, `/change-password` | User accounts |
| `GET/POST /api/my-data...` | The logged-in user's saved journeys, destinations, preferences |

Inside the backend, the code is organized in **layers**. A request always flows
in this direction, never backwards:

```
controller  →  service  →  provider  →  (Duffel / LiteAPI / sample data)
    ↓             ↓
  model        repository / JsonDatabase (storage)
```

- **controller** = the doors. They receive HTTP requests and answer JSON. No real work inside.
- **service** = the brain. Searching, planning, budgets, accounts.
- **provider** = the translators to the outside world (travel APIs + demo data).
- **model** = the things themselves: a trip, a day, a flight, a price. Plain data + small rules.
- **repository** = where trip plans are kept (in memory for now).

---

## 2. Spring Boot in one page (the only framework magic)

Spring Boot is the framework that runs the backend. You only need 4 ideas:

1. **`@SpringBootApplication`** (on `YallahNsafroApplication`) — "this is the start
   of the app." Its `main` method starts everything, including a built-in web
   server (Tomcat) on port 8000.

2. **`@RestController` + `@GetMapping` / `@PostMapping`** (the controller classes) —
   "this method answers this address." Example: `@GetMapping("/health")` means
   *when the browser asks GET /api/health, run this method and send its return
   value back as JSON.* Spring converts Java objects to JSON automatically
   (a library called Jackson does it).

3. **`@Service`, `@Component`, `@Repository`** — "Spring, please create one object
   of this class and keep it." Classes with these stickers are created by Spring,
   not by `new`.

4. **Constructor injection** — if a class needs another class, it just asks for it
   in its constructor. Example: `TravelController` needs `SearchEngine`, so its
   constructor has a `SearchEngine` parameter, and Spring passes the object it
   created. Nobody writes `new SearchEngine(...)` in the app code. (Tests do —
   that's how tests stay independent.)

Settings live in `backend/src/main/resources/application.properties`
(port, where the frontend folder is, where the database file is).
API keys live in `backend/.env` (never in the code, never in git).

To run: open the project in IntelliJ, run the configuration
**"Yallah Nsafro (Spring Boot)"**, then open http://localhost:8000 —
or in a terminal: `cd backend && mvn spring-boot:run`.

---

## 3. Reading order (follow this and nothing will surprise you)

1. `YallahNsafroApplication` — the start (10 lines).
2. **model**: `TravelOption` → `FlightOption`, `HotelOption`, `RestaurantOption`,
   `ActivityOption` → `PriceInfo` → `TripPlan` → `TravelPreferences` →
   `Itinerary` → `ItineraryDay` → `ItineraryItem` → `BudgetEstimate` → `Traveler`.
3. **provider**: `FlightProvider`, `HotelProvider`, `PlacesProvider` (the contracts) →
   `SampleDataProvider` (the easy one — read it first) → `DuffelFlightProvider`,
   `LiteApiHotelProvider` (the adapters) → `TravelAPIProvider` → `ExternalAIService`.
4. **service**: `SearchEngine` → `ItineraryPlanner` → `BudgetCalculator` →
   `TravelerInterface` → then the accounts side: `JsonDatabase`, `AccountService`, `MyDataService`.
5. **controller**: `TravelController` (especially `plan()`), `AccountController`, `MyDataController`.
6. **repository**: `TripPlanRepository`, `InMemoryTripPlanRepository`.

---

## 4. Every class, package by package (56 classes)

### `com.yallahnsafro` (1)
- **YallahNsafroApplication** — the entry point. Starts Spring Boot.

### `controller` (3) — the doors
- **TravelController** — `/api/fares`, `/api/health`, `/api/flights`, `/api/hotels`,
  and `/api/plan` (the full planning flow, see §5).
- **AccountController** — `/api/account/signup`, `/login`, `/change-password`.
- **MyDataController** — `/api/my-data`: the user's journeys, saved destinations, preferences.

### `service` (13) — the brain
- **SearchEngine** — for each category: try the live provider; on any problem use
  the sample provider and add a warning. Also offers the diagram methods
  (`retrieveFlights`, `retrievePrices`, `useFallbackData`...).
- **SearchResult** — what a search found: the 4 lists + where each came from + warnings.
- **ItineraryPlanner** — builds the days with simple rules (day 1: flight, check-in,
  dinner; middle days: activity, lunch, activity, dinner; last day: return flight).
  Activities matching the traveler's interests come first. If an AI service were
  available it could propose the schedule instead — none is configured, so the
  rules always run.
- **BudgetCalculator** — walks every itinerary item, converts its price to the
  plan's currency, multiplies (per person × travelers, per night × nights,
  per group × 1) and adds it to the category subtotal.
- **CurrencyConverter** — the contract: convert an amount between currencies.
- **FixedRateCurrencyConverter** — the simple implementation: fixed demo rates
  for USD, EUR, GBP, MAD.
- **TravelerInterface** — the facade from the class diagram: one object the UI
  talks to (`enterTravelPreferences`, `getItinerary`, `saveTripPlan`...).
  It delegates everything to Traveler + SearchEngine + ItineraryPlanner + the repository.
- **AccountService** — sign up, log in, change password. Passwords are stored as
  PBKDF2 hashes with a random salt — never as plain text.
- **MyDataService** — the logged-in user's saved journeys/destinations/preferences.
- **JsonDatabase** — reads and writes `backend/data/db.json` (accounts + the fare
  table). One file, synchronized methods, Jackson for JSON.
- **DuffelService** — the raw Duffel client: builds the request, sends it with
  HttpHelper, parses the answer into `LiveFlight` objects.
- **LiteApiService** — the raw LiteAPI client: hotel list + rates → `LiveHotel` objects.
  It books the number of rooms the traveler chose (`rooms=` on `/api/hotels`), and its
  prices are for all those rooms together; `js/api.js` divides by the rooms to get one room.
- **HttpHelper** — two static methods (`get`, `postJson`) wrapping Java's HttpClient.

### `provider` (10) — the translators
- **FlightProvider / HotelProvider / PlacesProvider** — interfaces (contracts):
  "anyone who can search flights/hotels/places implements these two methods."
  This is the Strategy pattern: implementations are interchangeable.
- **DuffelFlightProvider** — adapter: calls DuffelService and translates
  `LiveFlight` → `FlightOption` with a LIVE-labeled price.
- **LiteApiHotelProvider** — adapter: LiteApiService's `LiveHotel` → `HotelOption`.
- **SampleDataProvider** — the demo provider. Flights come from the fare table in
  db.json; hotels/restaurants/activities are generated for the city. Every price
  is labeled SAMPLE. It implements all three provider interfaces.
- **TravelAPIProvider** — the facade from the diagram: one object grouping the
  three providers, with `fetchPrices` on top.
- **ExternalAIService** — the optional AI of the diagram. Not configured in this
  build: `isAvailable()` is false, `proposeSchedule` returns null, the planner
  uses its rules.
- **SearchCriteria** — the search input in provider shape (airports, city, dates,
  travelers, currency). `fromTrip` builds it from a TripPlan.
- **ProviderException** — the one exception type for provider problems.

### `model` (27) — the things
The trip domain (from the class diagram):
- **TravelOption** — abstract parent of every suggestion: id, name, location,
  provider link, price; each child answers its `ItemCategory`.
- **FlightOption / HotelOption / RestaurantOption / ActivityOption** — the four
  kinds, each with its own details (flight times, check-in/out, cuisine, activity type...).
- **PriceInfo** — an amount + currency + **provenance label** (LIVE / ESTIMATE /
  SAMPLE / USER_ENTERED) + unit (per person / per night / per group).
  `hasValidLabel()` enforces the FR9 rule: a LIVE price must have a provider and
  a retrieval time.
- **OpeningHours** — "09:00-18:00" parsed once; `isOpenAt(time)` answers open/closed.
- **TravelPreferences** — budget, currency, interests, activities, time slots.
- **TripPlan** — one trip: destination, dates, travelers, status, preferences,
  its itinerary and its budget. Changing the details drops the generated content.
- **Itinerary / ItineraryDay / ItineraryItem** — the generated plan: days contain
  items; an item has a time, a position, an optional TravelOption and an optional
  user-entered price (`effectivePrice()` = the user's price if he typed one).
  Days support add/remove/move/edit — the same operations as the website's drag & drop.
- **BudgetEstimate** — total + per-category subtotals; `validateTotal()` checks
  that the subtotals add up to the total.
- **Traveler** — a person and his trip plans (create / save / reopen / delete).
- **ItemCategory, TripStatus, PriceProvenance, PricingUnit** — the four small
  enums (fixed lists of values).

The website/accounts data (kept from the simple version):
- **User** — an account: name, email, salt + password hash, login token, saved
  journeys, saved destinations, preferences.
- **Database** — the whole content of db.json: a note, the users, the flight routes.
- **FlightRoute / FareOption** — one row of the fare table (Casablanca → Paris,
  the airlines and their sample prices).
- **LiveFlight / LiveHotel** — the shapes Duffel/LiteAPI answers are parsed into,
  also what `/api/flights` and `/api/hotels` return to the website as JSON.
- **Preferences** — the account preferences saved by My Data (budget, currency, interests).
- **AccountRequest / MyDataRequest** — the JSON bodies the account/my-data
  endpoints receive (DTO = data transfer object: a simple bag of fields).

### `repository` (2) — storage of plans
- **TripPlanRepository** — the contract: save / load / findAll / delete.
- **InMemoryTripPlanRepository** — the simple implementation: a HashMap.
  Plans are lost on restart; a database implementation can replace it later
  without changing any other class.

---

## 5. One full story: POST /api/plan (the diagram, alive)

1. The request arrives at **TravelController.plan()** with the trip in JSON.
2. It creates a **TravelerInterface** for a web traveler and calls
   `enterTravelPreferences(...)` → a **TripPlan** with **TravelPreferences** exists.
3. `getItinerary(planId)` builds a **SearchCriteria** from the plan and calls
   **SearchEngine.search()**.
4. SearchEngine asks the **DuffelFlightProvider** (→ DuffelService → Duffel API)
   and the **LiteApiHotelProvider**; without keys they fail, so it falls back to
   **SampleDataProvider** and records warnings. Restaurants/activities come from
   the sample provider.
5. **ItineraryPlanner.generateItinerary()** picks the cheapest flight/hotel,
   interest-matching activities first, and fills the days with **ItineraryItems**.
6. **TravelerInterface.saveTripPlan()** stores the plan in the
   **InMemoryTripPlanRepository**.
7. **BudgetCalculator.calculateBudget()** totals every item's **PriceInfo**
   (converting currencies with **FixedRateCurrencyConverter**) into a
   **BudgetEstimate**.
8. TravelController answers JSON: the days, the items with their price labels,
   and the budget with its per-category breakdown.

## 6. One full story: sign up

1. **AccountController** receives email + password.
2. **AccountService** checks the email is free, creates a salt, hashes the
   password (PBKDF2), builds a **User** with a login token.
3. **JsonDatabase** adds the user and rewrites `data/db.json`.
4. The token goes back to the browser; the website sends it with every
   `/api/my-data` request so the server knows whose data it is.

---

## 7. Honest limits (know these for questions)

- Restaurants/activities have no live provider yet — sample data (the diagram's
  PlacesProvider is implemented by SampleDataProvider; a Google Places class
  would slot into the same interface).
- Trip plans (repository) live in memory; **accounts** and journeys live in
  db.json. A real database is the documented next step.
- The ExternalAIService is a contract + an "unavailable" implementation —
  the planner's rules do the work, exactly as the diagram's note describes.
- `/api/plan` is the Java planning flow; the website's Plan page also has its
  own JavaScript planner for instant interaction. Both implement the same rules.

## How the website adds up the trip total (`frontend/js/plan.js`, `computeTotals`)
- **Flights** — the chosen fare per person × travelers.
- **Accommodation** — the chosen hotel's price per room per night × nights × rooms.
  A trip from 10 to 17 Feb is 8 days and 7 nights.
- **Food** and **Transportation** — daily estimates for the destination × days × travelers.
  Planned dinners and airport transfers in the itinerary are paid from these two lines
  (their price tag says "in Food" / "in Transport"), so they are not counted twice.
- **Activities** — the sum of the activities in the itinerary × travelers. Removing or
  adding an activity changes this line by exactly its price × travelers.
- **Other** — a 5% buffer on the five lines above.
- **Total** — the six lines added together.
