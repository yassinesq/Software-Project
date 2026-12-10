/* ═══ Yallah Nsafro — live data client (Java backend) ═══
   Talks ONLY to our own Java server (TravelController): /api/health,
   /api/flights, /api/hotels. The server calls Duffel (flights) and
   LiteAPI (hotels) with keys that live ONLY in the .env file — no API
   keys exist in the frontend.

   Contract: fetchFlights / fetchHotels never throw. They resolve to
   { items: [...], error: "" } on success, or { items: [], error: "why" }
   on ANY problem (server down, no keys, provider error, nothing found,
   timeout) so the Plan page can show a "Try again" message. Items are
   already in the shapes the Plan page draws, with money in USD (the
   engine's internal unit).                                           */
(function () {
  "use strict";
  const TIMEOUT_MS = 25000; // live provider calls (Duffel/LiteAPI) can take ~10s

  /* Country name (as used in js/data.js) → ISO-3166 alpha-2 code the backend needs */
  const COUNTRY_CODES = {
    "Morocco": "MA", "France": "FR", "Portugal": "PT", "Spain": "ES", "Italy": "IT",
    "Greece": "GR", "Iceland": "IS", "Japan": "JP", "Indonesia": "ID", "Thailand": "TH",
    "United Arab Emirates": "AE", "UAE": "AE", "Maldives": "MV", "Egypt": "EG",
    "South Africa": "ZA", "United States": "US", "United Kingdom": "GB", "Germany": "DE",
    "Canada": "CA", "Mexico": "MX", "Brazil": "BR", "Argentina": "AR", "Australia": "AU",
    "New Zealand": "NZ", "Nigeria": "NG", "India": "IN", "Singapore": "SG", "Türkiye": "TR", "Turkey": "TR"
  };
  function countryCode(dest) {
    return (dest && COUNTRY_CODES[dest.country]) || "";
  }

  function withTimeout(ms) {
    const c = new AbortController();
    const t = setTimeout(() => c.abort(), ms);
    return { signal: c.signal, done: () => clearTimeout(t) };
  }
  async function getJSON(url) {
    const t = withTimeout(TIMEOUT_MS);
    try {
      const r = await fetch(url, { signal: t.signal });
      if (!r.ok) return null;
      return await r.json();
    } catch { return null; }
    finally { t.done(); }
  }
  function rate(cur) {
    return (typeof CURRENCIES !== "undefined" && CURRENCIES[cur] && CURRENCIES[cur].rate) || 1;
  }
  function durationTextToHours(text) { // "3h 35m" → 3.58
    if (!text) return 0;
    const h = /(\d+(?:\.\d+)?)h/.exec(text), m = /(\d+)m/.exec(text);
    return Math.round(((h ? +h[1] : 0) + (m ? +m[1] / 60 : 0)) * 100) / 100;
  }

  const YNLive = {
    available: null, // null = unknown, true/false after health check

    async checkHealth() {
      const h = await getJSON("/api/health");
      YNLive.available = Boolean(h && h.live);
      return YNLive.available;
    },

    /* → { items: [{id, airline, fromCode, toCode, depart, arrive, durationHrs,
          stops, priceUSD (per person), tag, live:true}], error }          */
    async fetchFlights({ originCode, destCode, outDate, backDate, adults, currency, dest }) {
      const qs = new URLSearchParams({
        origin: originCode, destination: destCode, departureDate: outDate,
        adults: String(adults || 1), currency: currency || "USD",
        destCity: dest ? dest.city : "", destCountry: countryCode(dest)
      });
      if (backDate) qs.set("returnDate", backDate);
      const data = await getJSON("/api/flights?" + qs.toString());
      if (!data) return { items: [], error: "We couldn't reach the server." };
      if (!data.live || !Array.isArray(data.flights) || !data.flights.length) {
        return { items: [], error: data.error || "No flights were returned." };
      }
      const cur = (data.flights[0].currency || currency || "USD").toUpperCase();
      const r = rate(cur), n = Math.max(1, adults || 1);
      const sorted = data.flights.slice().sort((a, b) => a.price - b.price);   // cheapest first
      const items = sorted.map((f, i) => ({
        id: "live-f" + (i + 1),
        airline: f.airline,
        fromCode: f.from, toCode: f.to,
        depart: f.departTime, arrive: f.arriveTime,
        durationHrs: durationTextToHours(f.duration),
        stops: f.stops,
        priceUSD: Math.round((f.price / r / n) * 100) / 100,
        tag: i === 0 ? "Best price" : "",
        live: true
      }));
      return { items, error: "" };
    },

    /* → { items: [{name, area, rating, pricePerNightUSD (one room), img, amenities, live:true}], error } */
    async fetchHotels({ checkIn, checkOut, adults, rooms, currency, dest, originCode }) {
      if (!dest) return { items: [], error: "No destination chosen." };
      const qs = new URLSearchParams({
        city: dest.city, countryCode: countryCode(dest),
        origin: originCode || "", destination: dest.iata || "",
        destCity: dest.city, destCountry: countryCode(dest),
        checkIn, checkOut,
        adults: String(adults || 1), rooms: String(rooms || 1), currency: currency || "USD"
      });
      const data = await getJSON("/api/hotels?" + qs.toString());
      if (!data) return { items: [], error: "We couldn't reach the server." };
      if (!data.live || !Array.isArray(data.hotels) || !data.hotels.length) {
        return { items: [], error: data.error || "No hotels were returned." };
      }
      const roomCount = Math.max(1, Math.min(rooms || 1, adults || 1));   // same rule as the server
      const items = data.hotels.map((h) => ({
        name: h.name,
        area: h.area || (dest ? dest.city : ""),
        rating: h.rating || null,                       // hotel stars from LiteAPI, if it sent them
        // The server's price is for all rooms together; the page wants one room, in USD.
        pricePerNightUSD: Math.round((h.pricePerNight / rate((h.currency || currency || "USD").toUpperCase()) / roomCount) * 100) / 100,
        img: h.img || (dest ? dest.img : ""),           // LiteAPI sends no photo: the city photo is used
        amenities: Array.isArray(h.amenities) ? h.amenities : [],
        live: true
      }));
      return { items, error: "" };
    }
  };

  window.YNLive = YNLive;
})();
