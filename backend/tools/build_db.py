"""Builds data/db.json for Yallah Nsafro: a fare table for every
origin -> destination route the site offers (round trip, economy, per person, USD).

Fares are MODELED from great-circle distance and route type, calibrated to typical
Nov 2026 economy round-trip levels. They are not scraped/observed fares.
Usage (from the project root):
    python3 tools/build_db.py frontend/js/data.js data/db.json
Existing user accounts in data/db.json are kept.
"""
import json, math, os, re, sys, zlib

DATA_JS, OUT = sys.argv[1], sys.argv[2]
src = open(DATA_JS, encoding="utf-8").read()

origins = re.findall(r'\{id:"(\w+)",city:"([^"]+)",country:"[^"]+",code:"(\w{3})"', src)
dests = re.findall(r'id:"(\w+)", city:"([^"]+)", country:"[^"]+", continent:"[^"]+", airportCode:"(\w{3})"', src)
assert len(origins) == 20 and len(dests) == 20, (len(origins), len(dests))

COORDS = {
    "CMN": (33.37, -7.59), "RAK": (31.61, -8.04), "CDG": (49.01, 2.55), "LHR": (51.47, -0.45),
    "BCN": (41.30, 2.08), "BER": (52.37, 13.50), "JFK": (40.64, -73.78), "LAX": (33.94, -118.41),
    "YYZ": (43.68, -79.63), "DXB": (25.25, 55.36), "IST": (41.26, 28.74), "CAI": (30.12, 31.41),
    "LOS": (6.58, 3.32), "JNB": (-26.14, 28.25), "GRU": (-23.43, -46.47), "EZE": (-34.82, -58.54),
    "SYD": (-33.94, 151.18), "HND": (35.55, 139.78), "SIN": (1.36, 103.99), "BOM": (19.09, 72.87),
    "LIS": (38.77, -9.13), "FCO": (41.80, 12.25), "JTR": (36.40, 25.48), "KEF": (63.99, -22.62),
    "DPS": (-8.75, 115.17), "BKK": (13.69, 100.75), "MLE": (4.19, 73.53), "CPT": (-33.97, 18.60),
    "MEX": (19.44, -99.07), "GIG": (-22.81, -43.25), "ZQN": (-45.02, 168.74),
}
HOME_CARRIER = {
    "CMN": "Royal Air Maroc", "RAK": "Royal Air Maroc", "CDG": "Air France", "LHR": "British Airways",
    "BCN": "Iberia", "BER": "Lufthansa", "JFK": "Delta", "LAX": "American Airlines", "YYZ": "Air Canada",
    "DXB": "Emirates", "IST": "Turkish Airlines", "CAI": "EgyptAir", "LOS": "Air Peace",
    "JNB": "South African Airways", "GRU": "LATAM", "EZE": "Aerolíneas Argentinas", "SYD": "Qantas",
    "HND": "ANA", "SIN": "Singapore Airlines", "BOM": "Air India", "LIS": "TAP Air Portugal",
    "FCO": "ITA Airways", "JTR": "Aegean Airlines", "KEF": "Icelandair", "DPS": "Garuda Indonesia",
    "BKK": "Thai Airways", "MLE": "Emirates", "CPT": "South African Airways", "MEX": "Aeroméxico",
    "GIG": "LATAM", "ZQN": "Air New Zealand",
}
# Connecting carriers and their hub, used for 1- and 2-stop itineraries.
CONNECTORS = [("Emirates", "DXB"), ("Qatar Airways", "DOH"), ("Turkish Airlines", "IST"),
              ("KLM", "AMS"), ("Lufthansa", "FRA"), ("Air France", "CDG"), ("Iberia", "MAD"),
              ("Singapore Airlines", "SIN"), ("Delta", "ATL"), ("LATAM", "GRU"),
              ("Air New Zealand", "AKL"), ("Copa Airlines", "PTY"), ("TAP Air Portugal", "LIS"),
              ("Ethiopian Airlines", "ADD"), ("Cathay Pacific", "HKG"), ("Qantas", "SYD"),
              ("Royal Air Maroc", "CMN"), ("Air Canada", "YYZ"), ("Thai Airways", "BKK")]
HUB_COORDS = {"DOH": (25.27, 51.61), "AMS": (52.31, 4.76), "FRA": (50.03, 8.57), "MAD": (40.47, -3.56),
              "ATL": (33.64, -84.43),
              "AKL": (-37.01, 174.79), "PTY": (9.07, -79.38), "ADD": (8.98, 38.80), "HKG": (22.31, 113.91)}
HUB_COORDS.update({k: v for k, v in COORDS.items()})
LONGHAUL_HUBS = {"CDG", "LHR", "JFK", "LAX", "YYZ", "DXB", "IST", "HND", "SIN", "SYD", "GRU", "JNB",
                 "BOM", "CMN", "CAI", "FCO", "BKK", "MEX", "EZE", "LIS", "GIG"}
REGIONAL = {"ZQN", "JTR", "MLE", "DPS", "CPT", "KEF"}
SUB_SAHARAN = {"LOS", "JNB", "CPT"}
# Real nonstops over 9,000 km between the site's airports.
KNOWN_ULTRA_LONG = {frozenset(x) for x in [("JFK", "HND"), ("LAX", "SYD"), ("DXB", "SYD"), ("LHR", "HND"),
                    ("CDG", "HND"), ("YYZ", "HND"), ("GRU", "DXB"), ("JNB", "SYD"), ("SIN", "JFK"),
                    ("LHR", "SIN"), ("CDG", "SIN"), ("HND", "SYD"), ("JFK", "GIG"), ("JFK", "EZE"),
                    ("LAX", "HND"), ("JFK", "BOM"), ("JFK", "DXB"), ("LAX", "DXB"), ("YYZ", "BOM")]}


def km(a, b):
    (la1, lo1), (la2, lo2) = a, b
    p1, p2 = math.radians(la1), math.radians(la2)
    dp, dl = p2 - p1, math.radians(lo2 - lo1)
    h = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * 6371 * math.asin(math.sqrt(h))


def jitter(key, spread):
    return 1 + ((zlib.crc32(key.encode()) % 2001) / 1000 - 1) * spread


def hours(d, stops, detour=1.0):
    return round(((d * detour) / 820 + 0.6 + stops * 2.2) * 2) / 2


def has_nonstop(o, t, d):
    if o in REGIONAL or t in REGIONAL:
        other = t if o in REGIONAL else o
        return d <= 3500 and other in LONGHAUL_HUBS | {"BER", "BCN", "RAK"}
    if d <= 4200:
        return True
    if {o, t} <= LONGHAUL_HUBS and d <= 9000:
        return True
    return frozenset((o, t)) in KNOWN_ULTRA_LONG


def best_connector(o, t, key):
    a, b = COORDS[o], COORDS[t]
    direct = km(a, b)
    scored = []
    for name, hub in CONNECTORS:
        if hub in (o, t):
            continue
        detour = (km(a, HUB_COORDS[hub]) + km(HUB_COORDS[hub], b)) / max(direct, 1)
        scored.append((detour, name, hub))
    scored.sort()
    if len(scored) > 1 and scored[1][0] - scored[0][0] < 0.12 and zlib.crc32(key.encode()) % 2:
        return scored[1]
    return scored[0]


def base_fare(d):
    return 95 + 0.105 * d if d <= 8000 else 95 + 840 + 0.07 * (d - 8000)


routes = []
for oid, ocity, ocode in origins:
    for did, dcity, dcode in dests:
        if ocode == dcode:
            continue  # the site blocks flying to the airport you're already at
        key = ocode + dcode
        d = km(COORDS[ocode], COORDS[dcode])
        fare = base_fare(d)
        if ocode in SUB_SAHARAN or dcode in SUB_SAHARAN:
            fare *= 1.18
        if dcode in REGIONAL:
            fare *= 1.12
        if ocode in LONGHAUL_HUBS and dcode in LONGHAUL_HUBS:
            fare *= 0.95
        fare *= 0.96 * jitter(key, 0.07)  # November shoulder season + route noise
        typical = int(round(fare))
        nonstop = has_nonstop(ocode, dcode, d)
        c_detour, c_name, c_hub = best_connector(ocode, dcode, key)
        home = HOME_CARRIER[ocode]
        options = []
        if d < 1500:
            options.append({"tag": "Best value", "stops": 0, "airline": home,
                            "durationHrs": hours(d, 0), "departure": "06:15",
                            "priceUSD": int(round(typical * 0.88 * jitter(key + "a", 0.03)))})
            options.append({"tag": "Most flexible", "stops": 0, "airline": HOME_CARRIER[dcode] if HOME_CARRIER[dcode] != home else home,
                            "durationHrs": hours(d, 0), "departure": "08:35", "priceUSD": typical})
            options.append({"tag": "Fastest", "stops": 0, "airline": home,
                            "durationHrs": hours(d, 0), "departure": "11:45",
                            "priceUSD": int(round(typical * 1.14 * jitter(key + "c", 0.03)))})
        else:
            options.append({"tag": "Best value", "stops": 2, "airline": c_name, "via": c_hub,
                            "durationHrs": hours(d, 2, min(c_detour, 1.35) + 0.08), "departure": "06:15",
                            "priceUSD": int(round(typical * 0.86 * jitter(key + "a", 0.03)))})
            options.append({"tag": "Most flexible", "stops": 1, "airline": c_name, "via": c_hub,
                            "durationHrs": hours(d, 1, min(c_detour, 1.35)), "departure": "08:35",
                            "priceUSD": typical})
            if nonstop:
                options.append({"tag": "Fastest", "stops": 0, "airline": home if ocode in LONGHAUL_HUBS or d <= 4200 else HOME_CARRIER[dcode],
                                "durationHrs": hours(d, 0), "departure": "11:45",
                                "priceUSD": int(round(typical * 1.24 * jitter(key + "c", 0.03)))})
            else:
                options.append({"tag": "Fastest", "stops": 1, "airline": c_name, "via": c_hub,
                                "durationHrs": max(hours(d, 0) + 1.5, hours(d, 1, min(c_detour, 1.35)) - 1.5),
                                "departure": "11:45",
                                "priceUSD": int(round(typical * 1.13 * jitter(key + "c", 0.03)))})
        routes.append({
            "id": f"{ocode}-{dcode}", "fromId": oid, "toId": did, "fromCode": ocode, "toCode": dcode,
            "fromCity": ocity, "toCity": dcity, "distanceKm": int(round(d)),
            "typicalFareUSD": typical, "options": options,
        })

# Keep the accounts that are already in the database file (only the fares are rebuilt).
users = []
if os.path.exists(OUT):
    with open(OUT, encoding="utf-8") as f:
        users = json.load(f).get("users", [])

db = {
    "note": "Modeled from route distance and type, calibrated to typical November 2026 fares. "
            "Not live or booked prices. Round trip, economy, per person, USD.",
    "users": users,
    "flights": routes,
}
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(db, f, ensure_ascii=False, indent=1)
print(len(routes), "routes")
