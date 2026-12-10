# Yallah Nsafro — travel planning website

Plan a trip (flights, hotel, day-by-day itinerary, budget) or explore destinations that fit your budget.
The website is plain HTML, CSS and JavaScript. A small **Java Spring Boot** server serves it, stores
user accounts and flight fares in a **JSON file**, and (optionally) fetches live prices.

## Run it

You need **Java 17+** and **Maven**.

```bash
cd backend && mvn spring-boot:run
```

Then open **http://localhost:8000**.

Run the tests with `mvn test`.

## Project structure

```
yallah-nsafro/
├── frontend/            the website (HTML, CSS, JavaScript) - served by the backend
│   ├── index.html, plan.html, explore.html, journeys.html
│   ├── css/styles.css
│   └── js/
├── backend/             the Spring Boot server (Java 17, Maven)
│   ├── pom.xml
│   ├── data/db.json     JSON database: user accounts + flight fares
│   ├── tools/           build_db.py - rebuilds data/db.json from frontend/js/data.js
│   └── src/
│       ├── main/java/com/yallahnsafro/
│       │   ├── YallahNsafroApplication.java   entry point (@SpringBootApplication)
│       │   ├── controller/   AccountController, MyDataController, TravelController
│       │   ├── service/      SearchEngine, ItineraryPlanner, BudgetCalculator,
│       │   │                 TravelerInterface, AccountService, MyDataService, ...
│       │   ├── provider/     FlightProvider, HotelProvider, PlacesProvider,
│       │   │                 Duffel/LiteAPI adapters, SampleDataProvider,
│       │   │                 TravelAPIProvider, ExternalAIService
│       │   ├── model/        TripPlan, Itinerary, TravelOption family, PriceInfo,
│       │   │                 User, Database, LiveFlight, LiveHotel, ...
│       │   └── repository/   TripPlanRepository + in-memory implementation
│       ├── main/resources/application.properties
│       └── test/         AccountServiceTest, LiveProvidersTest, MyDataServiceTest,
│                         DomainLayerTest
├── docs/                class-diagram.puml / class-diagram.png
└── CODE_GUIDE.md        read this: every class explained in simple English
```

6 packages, 56 classes (+ 4 test classes, 22 tests).

New: `POST /api/plan` runs the full Java planning flow of the class diagram
(TravelerInterface → SearchEngine → ItineraryPlanner → BudgetCalculator) and
answers the itinerary + budget as JSON.

## How it works

1. The browser opens a page. Spring Boot sends the files from `src/main/resources/static/`.
2. `js/engine.js` asks `GET /api/fares` for the flight fares. `TravelController` reads them from `data/db.json`.
3. **Sign up**: `js/main.js` sends `POST /api/account/signup`. `AccountService` checks the details, hashes the
   password and `JsonDatabase` adds the new account to `data/db.json`.
4. **Log in / change password** work the same way (`/api/account/login`, `/api/account/change-password`).
   Login returns a secret **token**; the browser remembers the user and the token (`localStorage`).
5. **Everything the user saves** (trips from the Plan page, ♥ destinations, travel preferences) is sent to
   `/api/my-data/...` with the token. `MyDataService` finds the user by the token and saves it **inside their
   account in `data/db.json`**. Every page loads it back with `GET /api/my-data`, so it is there on any device.
   Visitors who are not logged in are asked to log in when they try to save.
6. With API keys in `.env`, the plan page also asks `/api/flights` (Duffel) and `/api/hotels` (LiteAPI) for live prices.
   Without keys, those answer `{ "live": false }` and the website keeps its own prices.

## The database: data/db.json

```json
{
  "note": "where the fares come from",
  "users": [
    { "id": "…", "name": "Salma Benali", "email": "salma@example.com",
      "salt": "…", "passwordHash": "…", "createdAt": "2026-12-10", "token": "…",
      "journeys": [ { "id": "j1765…", "destId": "lisbon", "city": "Lisbon", "days": 7, "totalsUSD": {…}, "itinerary": […] } ],
      "savedDestinations": [ "tokyo" ],
      "preferences": { "home": "casablanca", "currency": "EUR", "style": "luxury", "interests": [ "food" ] } }
  ],
  "flights": [
    { "id": "CMN-CDG", "fromId": "casablanca", "toId": "paris", "typicalFareUSD": 255,
      "options": [ { "tag": "Best value", "stops": 2, "airline": "Iberia", "via": "MAD", "priceUSD": 217, … } ] }
  ]
}
```

- It starts with **no users**. Every sign-up adds one.
- Passwords are **never saved**: only a salted PBKDF2 hash.
- The file is inside the project, not inside `static/`, so the browser can never download it.
- Fares: 391 routes (20 departure airports × 20 destinations), 3 fare options each. They are **modeled estimates**
  (distance and route type, calibrated to typical November 2026 round-trip economy fares), not live prices.
  To rebuild them: `python3 tools/build_db.py src/main/resources/static/js/data.js data/db.json` (accounts are kept).

## Live prices (optional)

Copy `.env.example` to `.env` and paste your keys:

- `DUFFEL_ACCESS_TOKEN` — free test token from https://duffel.com
- `LITEAPI_API_KEY` — free sandbox key from https://liteapi.travel

Restart with `mvn spring-boot:run`. Never commit `.env`.

## API

| Method | URL | Body / parameters | Answer |
|---|---|---|---|
| POST | `/api/account/signup` | `{name, email, password}` | `{ok, user, token}` or `{ok:false, error}` |
| POST | `/api/account/login` | `{email, password}` | `{ok, user, token}` or `{ok:false, error}` |
| POST | `/api/account/change-password` | `{email, password, newPassword}` | `{ok}` or `{ok:false, error}` |
| GET | `/api/my-data?token=…` | — | `{ok, journeys, savedDestinations, preferences}` |
| POST | `/api/my-data/journeys` | `{token, journey}` | same as above |
| POST | `/api/my-data/journeys/delete` | `{token, journeyId}` | same as above |
| POST | `/api/my-data/destinations` | `{token, savedDestinations}` | same as above |
| POST | `/api/my-data/preferences` | `{token, preferences}` | same as above |
| GET | `/api/fares` | — | `{note, flights}` |
| GET | `/api/health` | — | `{live, flightsLive, hotelsLive, …}` |
| GET | `/api/flights` | `origin, destination, departureDate, returnDate, adults` | `{live, flights}` or `{live:false, error}` |
| GET | `/api/hotels` | `city, countryCode, checkIn, checkOut, adults, currency` | `{live, hotels}` or `{live:false, error}` |
