/* Yallah Nsafro — plan.js: the 5-step journey-planning wizard (plan.html).
   Dependency-free vanilla JS. Relies on the shared contract:
   data.js (IMG, CURRENCIES, INTERESTS, AIRPORTS, DESTINATIONS, ARTICLES),
   engine.js (Engine), main.js (window.YN), api.js (YNLive).
   Flights and hotels are live (Duffel, LiteAPI); food, transport and activities are estimates. */
(function () {
  "use strict";

  var YN = window.YN || {};
  var $ = YN.$ || function (s, c) { return (c || document).querySelector(s); };
  var $$ = YN.$$ || function (s, c) { return Array.from((c || document).querySelectorAll(s)); };
  var esc = YN.esc || function (s) {
    return String(s == null ? "" : s).replace(/[&<>"']/g, function (ch) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch];
    });
  };
  var toast = YN.toast || function () {};
  var fmt = function (usd, cur) {
    if (YN.fmt) return YN.fmt(usd, cur || state.currency);
    return "$" + Math.round(usd || 0).toLocaleString("en-US");
  };

  var PALETTE = ["#183D32", "#C66B48", "#DCCBB1", "#7A9B8E", "#8A6D4F", "#242424"];
  /* ---------------- State ---------------- */
  var prefs = (YN.getPrefs ? YN.getPrefs() : null) || { currency: "USD", style: "standard", interests: [], home: null };
  var state = {
    step: 1,
    from: null,            // airport id
    dest: null,            // destination id (string). Free text that matches no
                           // dataset destination is blocked at validation —
                           // see validateStep(1). Engine functions look the
                           // destId up in the global DESTINATIONS, so a
                           // synthetic "custom" entry would break them.
    adults: 2,
    children: 0,
    rooms: 1,
    budget: 0,
    currency: prefs.currency || "USD",
    flex: 0,
    style: prefs.style || "standard",
    interests: new Set(prefs.interests || []),
    outDate: "",
    backDate: "",
    // results state
    flights: [],
    selectedFlightId: null,
    hotels: [],
    selectedHotelName: null,
    itinerary: [],
    flightStatus: "idle",  // "loading" | "ok" | "error" — live search from Duffel
    hotelStatus: "idle",   // "loading" | "ok" | "error" — live search from LiteAPI
    flightError: "",
    hotelError: "",
    loadToken: 0,          // newer searches win over older ones still running
    est: null,
    totals: null,
    days: 7
  };

  function travelers() { return state.adults + state.children; }
  function findDest(id) { return (window.DESTINATIONS || []).find(function (d) { return d.id === id; }) || null; }
  function findAirport(id) { return (window.AIRPORTS || []).find(function (a) { return a.id === id; }) || null; }
  function destCity(d) { return d ? (d.city || d.name || "") : ""; }
  function budgetUSD() {
    var cur = (window.CURRENCIES || {})[state.currency];
    var rate = cur && cur.rate ? cur.rate : 1;
    return (Number(state.budget) || 0) / rate;
  }

  /* ---------------- Dates ---------------- */
  function toISO(d) {
    var m = String(d.getMonth() + 1).padStart(2, "0");
    var day = String(d.getDate()).padStart(2, "0");
    return d.getFullYear() + "-" + m + "-" + day;
  }
  function parseISO(s) { var p = String(s || "").split("-"); return new Date(+p[0], (+p[1] || 1) - 1, +p[2] || 1); }
  function addDaysISO(s, n) { var d = parseISO(s); d.setDate(d.getDate() + n); return toISO(d); }
  function diffDays(a, b) { return Math.round((parseISO(b) - parseISO(a)) / 86400000); }
  function prettyDate(s) {
    return parseISO(s).toLocaleDateString("en-GB", { weekday: "short", day: "numeric", month: "short", year: "numeric" });
  }
  function syncDatesFromInputs() {
    var out = $("#pDateOut"), back = $("#pDateBack");
    if (out && out.value) state.outDate = out.value;
    if (back && back.value) state.backDate = back.value;
  }
  /* Ensures back > out and 2 <= days <= 30; auto-fixes and returns a note or "".
     days counts calendar days, both ends included: 10 → 17 Feb = 8 days, 7 hotel nights. */
  function fixDates() {
    syncDatesFromInputs();
    if (!state.outDate) state.outDate = toISO(new Date(Date.now() + 30 * 86400000));
    var note = "";
    var nights = diffDays(state.outDate, state.backDate);
    if (!state.backDate || nights < 1) {
      state.backDate = addDaysISO(state.outDate, 7);
      note = "Return date adjusted — trips run at least 2 days.";
      nights = 7;
    }
    if (nights > 29) {
      state.backDate = addDaysISO(state.outDate, 29);
      note = "Trip length is capped at 30 days — return date adjusted.";
      nights = 29;
    }
    state.days = nights + 1;
    var out = $("#pDateOut"), back = $("#pDateBack");
    if (out) out.value = state.outDate;
    if (back) back.value = state.backDate;
    return note;
  }

  /* ---------------- Autocomplete ---------------- */
  function makeAutocomplete(input, list, items, labelFn, onSelect) {
    if (!input || !list) return { resolve: function () { return null; } };
    var selected = null;
    function render() {
      var q = input.value.trim().toLowerCase();
      var matches = items().filter(function (it) {
        return !q || labelFn(it).toLowerCase().indexOf(q) !== -1;
      }).slice(0, 8);
      if (!matches.length) { list.innerHTML = ""; list.hidden = true; return; }
      list.innerHTML = matches.map(function (it, i) {
        return '<button type="button" class="ac-item" data-ac="' + i + '">' + esc(labelFn(it)) + "</button>";
      }).join("");
      list.hidden = false;
      $$(".ac-item", list).forEach(function (btn, i) {
        btn.addEventListener("click", function () {
          selected = matches[i];
          input.value = labelFn(selected);
          list.innerHTML = ""; list.hidden = true;
          onSelect(selected);
        });
      });
    }
    input.addEventListener("input", function () { selected = null; onSelect(null); render(); });
    input.addEventListener("focus", render);
    input.addEventListener("blur", function () { setTimeout(function () { list.hidden = true; }, 150); });
    return {
      getSelected: function () { return selected; },
      setSelected: function (it) { selected = it; if (it) input.value = labelFn(it); }
    };
  }
  function airportLabel(a) { return a.city + ", " + a.country + " (" + a.code + ")"; }
  function destLabel(d) { return destCity(d) + ", " + d.country + " — " + d.continent; }

  /* Free text that names a dataset city counts as selected. */
  function resolveDestFromText(text) {
    var t = String(text || "").trim().toLowerCase();
    if (!t) return null;
    var all = window.DESTINATIONS || [];
    return all.find(function (d) { return destLabel(d).toLowerCase() === t; })
      || all.find(function (d) { return destCity(d).toLowerCase() === t; })
      || all.find(function (d) { return destCity(d).toLowerCase().indexOf(t) === 0; })
      || all.find(function (d) { return t.indexOf(destCity(d).toLowerCase()) !== -1; })
      || null;
  }
  function resolveAirportFromText(text) {
    var t = String(text || "").trim().toLowerCase();
    if (!t) return null;
    var all = window.AIRPORTS || [];
    return all.find(function (a) { return airportLabel(a).toLowerCase() === t; })
      || all.find(function (a) { return a.code.toLowerCase() === t; })
      || all.find(function (a) { return a.city.toLowerCase() === t; })
      || all.find(function (a) { return a.city.toLowerCase().indexOf(t) === 0; })
      || null;
  }

  var fromAC = null, destAC = null;

  /* ---------------- Wizard navigation ---------------- */
  function setErr(msg) { var e = $("#stepErr"); if (e) e.textContent = msg || ""; }
  function showStep(n) {
    state.step = n;
    $$(".step-panel").forEach(function (p) { p.hidden = ("step" + n) !== p.id; });
    $$("#stepDots li[data-step]").forEach(function (li) {
      var s = +li.dataset.step;
      li.classList.toggle("active", s === n);
      li.classList.toggle("done", s < n);
    });
    var prev = $("#btnPrev"), next = $("#btnNext");
    if (prev) prev.hidden = n === 1;
    if (next) next.textContent = n === 5 ? "Generate my journey ✦" : (n === 4 ? "Review →" : "Next →");
    setErr("");
    if (n === 5) renderReview();
    var wiz = $("#wizard");
    if (wiz) wiz.scrollIntoView({ behavior: "smooth", block: "start" });
  }
  function validateStep(n) {
    if (n === 1) {
      var fromInput = $("#pFrom"), destInput = $("#pDest");
      if (!state.from && fromInput) {
        var a = resolveAirportFromText(fromInput.value);
        if (a) { state.from = a.id; if (fromAC) fromAC.setSelected(a); }
      }
      if (!state.dest && destInput) {
        var typed = destInput.value.trim();
        var d = resolveDestFromText(typed);
        if (d) state.dest = d.id;
        else if (typed) {
          setErr("We couldn't find '" + typed + "' in our destinations yet — pick one of the suggested destinations.");
          return false;
        }
      }
      if (!state.from) { setErr("Choose where you're flying from — pick an airport from the suggestions."); return false; }
      if (!state.dest) { setErr("Choose a destination — pick one from the suggestions."); return false; }
      if (state.from && state.dest) {
        var dest = findDest(state.dest);
        if (dest && dest.airportCode) {
          var fromA = findAirport(state.from);
          if (fromA && fromA.code === dest.airportCode) {
            setErr("You're already there — pick a different starting point or destination.");
            return false;
          }
        }
      }
    }
    if (n === 2) {
      var note = fixDates();
      if (note) setErr(note); // note shown, but the fix lets them proceed next click
      if (note) return false;
    }
    if (n === 3) {
      var b = $("#pBudget");
      if (b) state.budget = Number(b.value) || 0;
      var c = $("#pCurrency");
      if (c && c.value) state.currency = c.value;
      var f = $("#pFlex");
      if (f) state.flex = parseFloat(f.value) || 0;
      if (!(state.budget > 0)) { setErr("Add a budget so we can shape the journey around it."); return false; }
    }
    if (n === 4) {
      if (state.interests.size === 0) {
        setErr("No interests picked — we'll mix a bit of everything.");
        // zero interests is allowed ("mix everything"); note only, don't block.
      }
    }
    return true;
  }
  function renderReview() {
    var box = $("#reviewBox");
    if (!box) return;
    fixDates();
    var fromA = findAirport(state.from), dest = findDest(state.dest);
    var b = $("#pBudget"); if (b) state.budget = Number(b.value) || state.budget || 0;
    var interestLabels = (window.INTERESTS || []).filter(function (i) { return state.interests.has(i.id); })
      .map(function (i) { return i.label; });
    var rows = [
      ["Route", (fromA ? airportLabel(fromA) : "—") + "  →  " + (dest ? destLabel(dest) : "—")],
      ["Dates", prettyDate(state.outDate) + " → " + prettyDate(state.backDate) + " (" + state.days + " days)"],
      ["Travelers", state.adults + " adult" + (state.adults > 1 ? "s" : "") +
        (state.children ? " + " + state.children + " child" + (state.children > 1 ? "ren" : "") : "") +
        " · " + state.rooms + " room" + (state.rooms > 1 ? "s" : "") +
        " (children priced at the adult rate)"],
      ["Budget", fmt(budgetUSD()) + (state.flex ? " · ±" + Math.round(state.flex * 100) + "% flexibility" : "")],
      ["Travel style", state.style.charAt(0).toUpperCase() + state.style.slice(1)],
      ["Interests", interestLabels.length ? interestLabels.join(", ") : "A mix of everything"]
    ];
    box.innerHTML = rows.map(function (r) {
      return '<div class="review-row"><strong>' + esc(r[0]) + "</strong><span>" + esc(r[1]) + "</span></div>";
    }).join("");
  }

  /* ---------------- Results ---------------- */
  function selectedFlight() { return state.flights.find(function (f) { return f.id === state.selectedFlightId; }) || state.flights[0] || null; }
  function selectedHotel() { return state.hotels.find(function (h) { return h.name === state.selectedHotelName; }) || state.hotels[0] || null; }

  function computeTotals() {
    var dest = findDest(state.dest);
    var flight = selectedFlight(), hotel = selectedHotel();
    var est = Engine.estimate({
      fromId: state.from,
      destId: dest.id,
      days: state.days,
      travelers: travelers(),
      rooms: state.rooms,
      style: state.style,
      // Only real prices: if a live search found nothing, that line is 0 and shown as "not included".
      flightPerPersonUSD: flight ? flight.priceUSD : 0,
      hotelPerNightUSD: hotel ? hotel.pricePerNightUSD : 0
    });
    state.est = est;
    // Activities = the activities actually in the itinerary (not a per-day guess),
    // so the total always matches what the traveler sees on the itinerary.
    var act = round2(itineraryActivitiesUSD() * travelers());
    // "Other" (5% buffer) is worked out from the real lines above it.
    var subtotal = est.flightTotalUSD + est.hotelTotalUSD + est.foodTotalUSD + act + est.transTotalUSD;
    var other = round2(subtotal * 0.05);
    var totals = {
      flights: est.flightTotalUSD,
      hotel: est.hotelTotalUSD,
      food: est.foodTotalUSD,
      activities: act,
      transport: est.transTotalUSD,
      other: other,
      total: round2(subtotal + other)
    };
    state.totals = totals;
    return totals;
  }

  function renderOverview() {
    var dest = findDest(state.dest);
    var totals = state.totals, bUSD = budgetUSD();
    var remaining = bUSD - totals.total;
    var title = $("#rTitle"); if (title) title.textContent = destCity(dest) + ", " + dest.country;
    var meta = $("#rMeta");
    if (meta) meta.textContent = prettyDate(state.outDate) + " → " + prettyDate(state.backDate) + " · " +
      travelers() + " traveler" + (travelers() > 1 ? "s" : "") + " · " + state.style + " style";
    var days = $("#rDays"); if (days) days.textContent = state.days + " days · " + (state.days - 1) + " nights";
    var tot = $("#rTotal"); if (tot) tot.textContent = fmt(totals.total);
    var missing = missingLines();
    var totLabel = $("#rTotalLabel");
    if (totLabel) totLabel.textContent = missing.length ? "Total estimate · without " + missing.join(" & ") : "Total estimate";
    var bud = $("#rBudget"); if (bud) bud.textContent = fmt(bUSD);
    var rem = $("#rRemaining");
    if (rem) {
      rem.textContent = fmt(remaining);
      rem.classList.toggle("over", remaining < 0);
      rem.classList.toggle("ok", remaining >= 0);
    }
  }

  /* Lines the total leaves out because the live search found nothing. */
  function missingLines() {
    var out = [];
    if (state.flightStatus === "error") out.push("flights");
    if (state.hotelStatus === "error") out.push("hotel");
    return out;
  }

  /* ---- Skeletons: grey placeholder shapes shown while the real results load ---- */
  function skel(cls) { return '<span class="skel ' + (cls || "") + '"></span>'; }
  function repeat(n, html) { var out = ""; for (var i = 0; i < n; i++) out += html; return out; }
  var SKELETON = {
    flights: repeat(3,
      '<div class="flight-card skel-card" aria-hidden="true">' +
        '<div class="flight-main">' + skel("skel-line w30") + skel("skel-line big w50") + skel("skel-line w70") + "</div>" +
        '<div class="flight-side">' + skel("skel-line big w100") + skel("skel-line w70") + "</div>" +
      "</div>"),
    hotels: repeat(3,
      '<div class="hotel-card skel-card" aria-hidden="true">' + skel("skel-img") +
        '<div class="hotel-body">' + skel("skel-line big w70") + skel("skel-line w50") + skel("skel-line w90") + skel("skel-line w40") + "</div>" +
      "</div>"),
    itinerary: repeat(2,
      '<section class="itin-day skel-card" aria-hidden="true">' +
        '<header class="itin-day-head skel-head">' + skel("skel-badge") + '<div class="itin-day-title">' + skel("skel-line big w40") + skel("skel-line w30") + "</div></header>" +
        '<div class="itin-timeline">' + repeat(3, '<div class="skel-row">' + skel("skel-line w20") + '<div class="skel-box">' + skel("skel-line w30") + skel("skel-line big w60") + skel("skel-line w90") + "</div></div>") + "</div>" +
      "</section>"),
    breakdown: skel("skel-bar") + repeat(6, '<div class="break-row skel-break" aria-hidden="true">' + skel("skel-dot") + skel("skel-line w40") + skel("skel-line w20") + "</div>")
  };

  function emptyState(what, reason) {
    var title = what === "flights" ? "No flights found for these dates." : "No hotels found for these dates.";
    var hint = what === "flights" ? "Try other dates, or try again in a moment." : "Try other dates, another destination, or try again in a moment.";
    return '<div class="r-empty" role="status">' +
      '<p><strong>' + title + "</strong> " + hint + "</p>" +
      (reason ? '<p class="r-empty-why">' + esc(reason) + "</p>" : "") +
      '<p class="r-empty-note">' + (what === "flights" ? "Flights are" : "The hotel is") + " not included in the total below.</p>" +
      '<button type="button" class="btn btn-ghost r-retry" data-retry="' + what + '">Try again</button></div>';
  }

  function renderFlights() {
    var wrap = $("#flightList");
    if (!wrap) return;
    if (state.flightStatus === "loading") { wrap.innerHTML = SKELETON.flights; return; }
    if (state.flightStatus === "error" || !state.flights.length) { wrap.innerHTML = emptyState("flights", state.flightError); return; }
    var t = travelers();
    wrap.innerHTML = state.flights.map(function (f) {
      var sel = selectedFlight() && f.id === selectedFlight().id;
      return '<article class="flight-card' + (sel ? " selected" : "") + '" data-flight="' + esc(f.id) + '" tabindex="0" role="button">' +
        '<div class="flight-main"><strong>' + esc(f.airline) + "</strong>" +
        '<span class="flight-route">' + esc(f.fromCode) + " → " + esc(f.toCode) + "</span>" +
        '<span class="flight-times">' + esc(f.depart) + " – " + esc(f.arrive) + " · " + f.durationHrs + "h · " +
        (f.stops === 0 ? "Non-stop" : f.stops + " stop" + (f.stops > 1 ? "s" : "") + (f.via ? " via " + esc(f.via) : "")) + "</span></div>" +
        '<div class="flight-side">' + (f.tag ? '<span class="flight-tag">' + esc(f.tag) + "</span>" : "") +
        '<span class="flight-price">' + fmt(f.priceUSD) + " <small>/ person</small></span>" +
        '<span class="flight-total">' + fmt(f.priceUSD * t) + " total</span></div>" +
        "</article>";
    }).join("");
    $$(".flight-card", wrap).forEach(function (card) {
      var pick = function () {
        state.selectedFlightId = card.dataset.flight;
        computeTotals(); renderFlights(); renderOverview(); renderBreakdown();
      };
      card.addEventListener("click", pick);
      card.addEventListener("keydown", function (e) { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); pick(); } });
    });
  }

  function renderHotels() {
    var wrap = $("#hotelList");
    if (!wrap) return;
    wrap.classList.toggle("is-empty", state.hotelStatus === "error");
    if (state.hotelStatus === "loading") { wrap.innerHTML = SKELETON.hotels; return; }
    if (state.hotelStatus === "error" || !state.hotels.length) { wrap.innerHTML = emptyState("hotels", state.hotelError); return; }
    var nights = state.days - 1;
    wrap.innerHTML = state.hotels.map(function (h) {
      var sel = selectedHotel() && h.name === selectedHotel().name;
      return '<article class="hotel-card' + (sel ? " selected" : "") + '" data-hotel="' + esc(h.name) + '" tabindex="0" role="button">' +
        (h.img ? '<img src="' + esc(h.img) + '" alt="' + esc(h.name) + '" loading="lazy">' : "") +
        '<div class="hotel-body"><strong>' + esc(h.name) + "</strong>" +
        '<span class="hotel-area">' + esc(h.area) + (h.rating ? " · ★ " + h.rating : "") + "</span>" +
        ((h.amenities || []).length ? '<span class="hotel-amen">' + esc(h.amenities.join(" · ")) + "</span>" : "") +
        '<span class="hotel-price">' + fmt(h.pricePerNightUSD) + " / night" + (state.rooms > 1 ? " per room" : "") + " · " +
        fmt(h.pricePerNightUSD * nights * state.rooms) + " total</span></div>" +
        "</article>";
    }).join("");
    $$(".hotel-card", wrap).forEach(function (card) {
      var pick = function () {
        state.selectedHotelName = card.dataset.hotel;
        computeTotals(); renderHotels(); renderOverview(); renderBreakdown();
      };
      card.addEventListener("click", pick);
      card.addEventListener("keydown", function (e) { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); pick(); } });
    });
  }

  function round2(n) { return Math.round(n * 100) / 100; }

  /* Planned meals are paid from the Food line and airport transfers from the
     Transportation line, so they are not added to Activities a second time. */
  function budgetLineOf(it) {
    if (it.cat === "arrival") return "transport";
    if (it.cat === "food" && /^(Dinner|Meal) at /.test(it.name || "")) return "food";
    return "activities";
  }

  /* Cost of one person's activities in the itinerary, in USD. */
  function itineraryActivitiesUSD(day) {
    var sum = 0;
    (day ? [day] : state.itinerary).forEach(function (d) {
      d.items.forEach(function (it) {
        if (budgetLineOf(it) === "activities") sum += Number(it.costUSD) || 0;
      });
    });
    return sum;
  }

  var CAT_META = {
    arrival: { label: "Transfer", icon: "✈" }, culture: { label: "Culture", icon: "🏛" },
    food: { label: "Food", icon: "🍽" }, architecture: { label: "Architecture", icon: "🏰" },
    shopping: { label: "Shopping", icon: "🛍" }, nature: { label: "Nature", icon: "🌿" },
    adventure: { label: "Adventure", icon: "🧭" }, nightlife: { label: "Nightlife", icon: "🌙" },
    relaxation: { label: "Relaxation", icon: "🌴" }, beaches: { label: "Beach", icon: "🏖" }
  };
  function catMeta(cat) { return CAT_META[cat] || { label: "Experience", icon: "✦" }; }
  function costPill(usd, it) {
    var line = it ? budgetLineOf(it) : "activities";
    if (!(usd > 0)) return '<span class="itin-cost free">Included</span>';
    var note = line === "food" ? " · in Food" : line === "transport" ? " · in Transport" : "";
    return '<span class="itin-cost">' + fmt(usd) + "<small> / person" + note + "</small></span>";
  }

  function renderItinerary() {
    var wrap = $("#itinWrap");
    if (!wrap) return;
    wrap.innerHTML = state.itinerary.map(function (day) {
      var dateStr = prettyDate(addDaysISO(state.outDate, (day.day || 1) - 1));
      var dayCost = itineraryActivitiesUSD(day);
      var items = day.items.map(function (it) {
        var c = catMeta(it.cat);
        var slot = String(it.slot || "").toLowerCase();
        return '<article class="itin-item slot-' + esc(slot) + '">' +
          '<div class="itin-rail"><span class="itin-slot">' + esc(it.slot || "") + '</span><span class="itin-dot" aria-hidden="true"></span></div>' +
          '<div class="itin-card">' +
            '<div class="itin-card-top">' +
              '<span class="itin-cat cat-' + esc(it.cat || "other") + '"><span aria-hidden="true">' + c.icon + "</span> " + esc(c.label) + "</span>" +
              costPill(it.costUSD || 0, it) +
            "</div>" +
            "<h5>" + esc(it.name) + "</h5>" +
            '<div class="itin-meta">' +
              (it.dur ? '<span>⏱ ' + it.dur + " h</span>" : "") +
              (it.loc ? '<span>📍 ' + esc(it.loc) + "</span>" : "") +
            "</div>" +
            (it.desc ? "<p>" + esc(it.desc) + "</p>" : "") +
          "</div>" +
          '<button type="button" class="itin-x" data-day="' + day.day + '" data-item="' + esc(it.id) +
          '" aria-label="Remove ' + esc(it.name) + '" title="Remove">×</button></article>';
      }).join("");
      return '<section class="itin-day">' +
        '<header class="itin-day-head">' +
          '<span class="itin-day-num"><small>Day</small>' + String(day.day).padStart(2, "0") + "</span>" +
          '<div class="itin-day-title"><h4>' + esc(day.theme || "") + "</h4><span>" + esc(dateStr) + " · " +
            day.items.length + " plan" + (day.items.length === 1 ? "" : "s") + "</span></div>" +
          '<span class="itin-day-cost">' + fmt(dayCost) + "<small>activities / person</small></span>" +
        "</header>" +
        '<div class="itin-timeline">' + (items || '<p class="itin-free">Free day — wander at your own pace.</p>') + "</div></section>";
    }).join("");
    $$(".itin-x", wrap).forEach(function (btn) {
      btn.addEventListener("click", function () {
        var day = state.itinerary.find(function (d) { return String(d.day) === String(btn.dataset.day); });
        if (!day) return;
        day.items = day.items.filter(function (it) { return String(it.id) !== String(btn.dataset.item); });
        computeTotals(); renderItinerary(); renderSuggestions(); renderOverview(); renderBreakdown();
        toast("Removed — activities total updated.");
      });
    });
  }

  function renderSuggestions() {
    var wrap = $("#suggestList");
    if (!wrap) return;
    var dest = findDest(state.dest);
    if (!dest || !dest.activities) { wrap.innerHTML = ""; return; }
    var inItin = {};
    state.itinerary.forEach(function (day) { day.items.forEach(function (it) { inItin[it.name] = true; }); });
    var pool = dest.activities.filter(function (a) { return !inItin[a.name]; }).slice(0, 6);
    wrap.innerHTML = pool.length ? pool.map(function (a, i) {
      var c = catMeta(a.cat);
      return '<article class="suggest-item">' +
        '<div class="itin-card-top"><span class="itin-cat cat-' + esc(a.cat || "other") + '"><span aria-hidden="true">' + c.icon + "</span> " + esc(c.label) + "</span>" +
        costPill(a.costUSD || 0) + "</div>" +
        "<h5>" + esc(a.name) + "</h5>" +
        '<div class="itin-meta">' + (a.dur ? "<span>⏱ " + a.dur + " h</span>" : "") + (a.loc ? "<span>📍 " + esc(a.loc) + "</span>" : "") + "</div>" +
        (a.desc ? "<p>" + esc(a.desc) + "</p>" : "") +
        '<button type="button" class="suggest-add" data-add="' + i + '">+ Add to my trip</button></article>';
    }).join("") : '<p class="empty">Everything is already in your itinerary.</p>';
    $$("[data-add]", wrap).forEach(function (btn) {
      btn.addEventListener("click", function () {
        var a = pool[+btn.dataset.add];
        if (!a || !state.itinerary.length) return;
        var target = state.itinerary[Math.min(1, state.itinerary.length - 1)]; // day 2, or last day
        target.items.push({
          id: "add" + Date.now(), slot: "Afternoon", name: a.name, dur: a.dur,
          loc: a.loc, costUSD: a.costUSD || 0, desc: a.desc || "", cat: a.cat || ""
        });
        computeTotals(); renderItinerary(); renderSuggestions(); renderOverview(); renderBreakdown();
        toast("Added to Day " + target.day + ".");
      });
    });
  }

  function renderBreakdown() {
    var totals = state.totals;
    if (!totals) return;
    var rows = [
      ["Flights", totals.flights], ["Accommodation", totals.hotel], ["Food", totals.food],
      ["Activities", totals.activities], ["Transportation", totals.transport], ["Other", totals.other]
    ];
    var bar = $("#breakBar");
    if (bar) {
      bar.innerHTML = rows.map(function (r, i) {
        var pct = totals.total > 0 ? (r[1] / totals.total) * 100 : 0;
        return '<div class="break-seg" style="width:' + pct.toFixed(2) + "%;background:" + PALETTE[i % PALETTE.length] +
          '" title="' + esc(r[0]) + " " + pct.toFixed(0) + '%"></div>';
      }).join("");
    }
    var bUSD = budgetUSD();
    var remaining = bUSD - totals.total;
    var flexNote = "";
    if (remaining < 0 && state.flex > 0 && totals.total <= bUSD * (1 + state.flex)) {
      flexNote = '<p class="flex-note">Within your ±' + Math.round(state.flex * 100) + "% flexibility.</p>";
    } else if (remaining < 0) {
      flexNote = '<p class="flex-note over-note">Over budget by ' + fmt(-remaining) + " — try removing an activity or a cheaper flight.</p>";
    }
    var rowsEl = $("#breakRows");
    if (rowsEl) {
      rowsEl.innerHTML = rows.map(function (r, i) {
        var pct = totals.total > 0 ? Math.round((r[1] / totals.total) * 100) : 0;
        var notIncluded = (r[0] === "Flights" && state.flightStatus === "error") ||
                          (r[0] === "Accommodation" && state.hotelStatus === "error");
        if (notIncluded) {
          return '<div class="break-row not-included"><span class="break-dot"></span>' +
            "<span>" + esc(r[0]) + "</span><strong>Not included</strong><em>—</em></div>";
        }
        return '<div class="break-row"><span class="break-dot" style="background:' + PALETTE[i % PALETTE.length] + '"></span>' +
          "<span>" + esc(r[0]) + "</span><strong>" + fmt(r[1]) + "</strong><em>" + pct + "%</em></div>";
      }).join("") + flexNote;
    }
    var bB = $("#bBudget"); if (bB) bB.textContent = fmt(bUSD);
    var bT = $("#bTotal"); if (bT) bT.textContent = fmt(totals.total);
    var bR = $("#bRemaining");
    if (bR) {
      bR.textContent = fmt(remaining);
      bR.classList.toggle("over", remaining < 0);
      bR.classList.toggle("ok", remaining >= 0);
    }
  }

  /* -------- Results: skeleton first, then only real data --------
     Flights come from Duffel and hotels from LiteAPI, through our Java server
     (js/api.js). While they load, the page shows grey skeleton cards. Nothing
     is drawn from sample data first; if a search finds nothing, that section
     shows a message with "Try again" and is left out of the total.          */
  function loadFlights(dest, token) {
    var origin = findAirport(state.from);
    state.flightStatus = "loading"; state.flightError = ""; state.flights = []; state.selectedFlightId = null;
    if (!origin || !dest.iata) {
      state.flightStatus = "error";
      state.flightError = "Live flight search isn't available for this airport yet.";
      return Promise.resolve();
    }
    return YNLive.fetchFlights({
      originCode: origin.code, destCode: dest.iata, outDate: state.outDate,
      backDate: state.backDate, adults: travelers(), currency: state.currency, dest: dest
    }).then(function (answer) {
      if (token !== state.loadToken) return;        // an older search: ignore it
      state.flights = answer.items;
      state.selectedFlightId = answer.items.length ? answer.items[0].id : null;
      state.flightStatus = answer.items.length ? "ok" : "error";
      state.flightError = answer.error;
    });
  }

  function loadHotels(dest, token) {
    var origin = findAirport(state.from);
    state.hotelStatus = "loading"; state.hotelError = ""; state.hotels = []; state.selectedHotelName = null;
    return YNLive.fetchHotels({
      checkIn: state.outDate, checkOut: state.backDate,
      adults: state.adults, rooms: state.rooms, currency: state.currency, dest: dest,
      originCode: origin ? origin.code : ""
    }).then(function (answer) {
      if (token !== state.loadToken) return;
      state.hotels = answer.items;
      if (answer.items.length) {
        // Pre-select a mid-priced hotel rather than the cheapest or the most expensive.
        var sorted = answer.items.slice().sort(function (a, b) { return a.pricePerNightUSD - b.pricePerNightUSD; });
        state.selectedHotelName = sorted[Math.floor(sorted.length / 2)].name;
      }
      state.hotelStatus = answer.items.length ? "ok" : "error";
      state.hotelError = answer.error;
    });
  }

  function setLoading(on) {
    var res = $("#results");
    if (res) { res.classList.toggle("is-loading", on); res.setAttribute("aria-busy", on ? "true" : "false"); }
    var save = $("#saveJourneyBtn"); if (save) save.disabled = on;
  }

  /* What the page shows while flights and hotels are on their way. */
  function renderSkeleton(dest) {
    var title = $("#rTitle"); if (title) title.textContent = destCity(dest) + ", " + dest.country;
    var meta = $("#rMeta");
    if (meta) meta.textContent = prettyDate(state.outDate) + " → " + prettyDate(state.backDate) + " · " +
      travelers() + " traveler" + (travelers() > 1 ? "s" : "") + " · " + state.style + " style";
    var days = $("#rDays"); if (days) days.textContent = state.days + " days · " + (state.days - 1) + " nights";
    var bud = $("#rBudget"); if (bud) bud.textContent = fmt(budgetUSD());
    ["#rTotal", "#rRemaining", "#bTotal", "#bRemaining"].forEach(function (id) {
      var el = $(id); if (el) { el.innerHTML = skel("skel-line big w60"); el.classList.remove("ok", "over"); }
    });
    var bB = $("#bBudget"); if (bB) bB.textContent = fmt(budgetUSD());
    var totLabel = $("#rTotalLabel"); if (totLabel) totLabel.textContent = "Total estimate";
    renderFlights(); renderHotels();               // both show skeletons while "loading"
    var itin = $("#itinWrap"); if (itin) itin.innerHTML = SKELETON.itinerary;
    var sug = $("#suggestList"); if (sug) sug.innerHTML = "";
    var bar = $("#breakBar"); if (bar) bar.innerHTML = "";
    var rows = $("#breakRows"); if (rows) rows.innerHTML = SKELETON.breakdown;
  }

  function renderAll() {
    computeTotals();
    renderOverview(); renderFlights(); renderHotels(); renderItinerary(); renderSuggestions(); renderBreakdown();
  }

  function buildResults() {
    var dest = findDest(state.dest);
    fixDates();
    var token = ++state.loadToken;
    state.flightStatus = "loading"; state.hotelStatus = "loading";
    state.flights = []; state.hotels = [];
    state.itinerary = Engine.itinerary(dest.id, state.days, Array.from(state.interests));

    setLoading(true);
    renderSkeleton(dest);
    var res = $("#results"), wiz = $("#wizard");
    if (wiz) wiz.hidden = true;
    if (res) { res.hidden = false; res.scrollIntoView({ behavior: "smooth", block: "start" }); }

    Promise.all([loadFlights(dest, token), loadHotels(dest, token)]).then(function () {
      if (token !== state.loadToken) return;       // the traveler started a new search meanwhile
      setLoading(false);
      renderAll();
    });
  }

  /* "Try again" on the flights or hotels message: reload only that section. */
  function retry(what) {
    var dest = findDest(state.dest);
    if (!dest) return;
    var token = state.loadToken;
    var job;
    if (what === "flights") { job = loadFlights(dest, token); renderFlights(); }
    else { job = loadHotels(dest, token); renderHotels(); }
    job.then(function () {
      if (token !== state.loadToken) return;
      renderAll();
      if (what === "flights" && state.flightStatus === "ok") toast("Flights loaded.");
      if (what === "hotels" && state.hotelStatus === "ok") toast("Hotels loaded.");
    });
  }

  function generate() {
    if (!validateStep(1)) { showStep(1); return; }
    fixDates();
    var b = $("#pBudget"); if (b) state.budget = Number(b.value) || state.budget || 0;
    if (!(state.budget > 0)) { showStep(3); setErr("Add a budget so we can shape the journey around it."); return; }
    try { buildResults(); }
    catch (err) { setLoading(false); toast("Something went wrong building your journey — please try again."); }
  }

  /* ---------------- Save ---------------- */
  function saveJourney() {
    var dest = findDest(state.dest);
    if (!dest || !state.totals) return;
    var flight = selectedFlight(), hotel = selectedHotel();
    var journey = {
      id: "j" + Date.now(),
      savedAt: new Date().toISOString(),
      destId: dest.id,
      city: destCity(dest),
      country: dest.country,
      fromId: state.from,
      outDate: state.outDate,
      backDate: state.backDate,
      days: state.days,
      travelers: travelers(),
      rooms: state.rooms,
      style: state.style,
      currency: state.currency,
      budget: Number(state.budget) || 0,
      budgetUSD: budgetUSD(),
      flightId: flight ? flight.id : null,
      hotelName: hotel ? hotel.name : null,
      itinerary: JSON.parse(JSON.stringify(state.itinerary)),
      totalsUSD: {
        flights: state.totals.flights, hotel: state.totals.hotel, food: state.totals.food,
        activities: state.totals.activities, transport: state.totals.transport,
        other: state.totals.other, total: state.totals.total
      },
      remainingUSD: budgetUSD() - state.totals.total
    };
    // Trips are saved in the user's account on the server (data/db.json).
    if (!YN.myData.isLoggedIn()) {
      YN.requireLogin("Log in or create an account to save this trip.");
      return;
    }
    var btn = $("#saveJourneyBtn");
    if (btn) btn.disabled = true;
    YN.myData.addJourney(journey).then(function (answer) {
      if (!answer.ok) {
        if (btn) btn.disabled = false;
        toast(answer.error);
        return;
      }
      toast("Saved to My Journeys");
      if (btn) {
        var old = btn.textContent;
        btn.textContent = "Saved ✓";
        setTimeout(function () { btn.textContent = old; btn.disabled = false; }, 2000);
      }
    });
  }

  /* ---------------- Prefill (prefs, handoff, URL) ---------------- */
  function applyPrefill(src) {
    if (!src) return;
    if (src.dest) {
      var d = findDest(src.dest) || resolveDestFromText(src.dest);
      if (d) { state.dest = d.id; if (destAC) destAC.setSelected(d); }
    }
    if (src.from) {
      var a = findAirport(src.from) || resolveAirportFromText(src.from);
      if (a) { state.from = a.id; if (fromAC) fromAC.setSelected(a); }
    }
    if (src.budget) {
      state.budget = Number(src.budget) || state.budget;
      var b = $("#pBudget"); if (b) b.value = state.budget;
    }
    if (src.currency && (window.CURRENCIES || {})[src.currency]) {
      state.currency = src.currency;
      var c = $("#pCurrency"); if (c) c.value = state.currency;
    }
    if (src.style) {
      state.style = src.style;
      $$("#styleCards .style-card").forEach(function (card) {
        card.classList.toggle("selected", card.dataset.style === state.style);
        card.classList.toggle("active", card.dataset.style === state.style);
      });
    }
    if (src.travelers) {
      state.adults = Math.min(9, Math.max(1, Number(src.travelers) || state.adults));
      var av = $("#adultsVal"); if (av) av.textContent = state.adults;
    }
    if (src.days) {
      var days = Math.min(30, Math.max(2, Number(src.days) || 7));
      state.outDate = toISO(new Date(Date.now() + 30 * 86400000));
      state.backDate = addDaysISO(state.outDate, days - 1);   // 7 days = 6 nights
      state.days = days;
      var out = $("#pDateOut"), back = $("#pDateBack");
      if (out) out.value = state.outDate;
      if (back) back.value = state.backDate;
    }
    if (src.interests && src.interests.length) {
      state.interests = new Set(src.interests);
      syncInterestChips();
    }
  }
  function syncInterestChips() {
    $$("#interestChips .interest-chip, #interestChips [data-interest]").forEach(function (chip) {
      chip.classList.toggle("active", state.interests.has(chip.dataset.id || chip.dataset.interest));
    });
  }

  /* ---------------- Init ---------------- */
  function init() {
    // Currency options
    var curSel = $("#pCurrency");
    if (curSel) {
      if (!curSel.options.length) {
        curSel.innerHTML = Object.keys(window.CURRENCIES || { USD: 1 }).map(function (k) {
          return '<option value="' + k + '">' + k + "</option>";
        }).join("");
      }
      curSel.value = state.currency;
      curSel.addEventListener("change", function () { state.currency = curSel.value; });
    }
    var flexSel = $("#pFlex");
    if (flexSel) flexSel.addEventListener("change", function () { state.flex = parseFloat(flexSel.value) || 0; });
    var budgetInput = $("#pBudget");
    if (budgetInput) budgetInput.addEventListener("input", function () { state.budget = Number(budgetInput.value) || 0; });

    // Autocompletes
    fromAC = makeAutocomplete($("#pFrom"), $("#pFromList"),
      function () { return window.AIRPORTS || []; }, airportLabel,
      function (a) { state.from = a ? a.id : null; });
    destAC = makeAutocomplete($("#pDest"), $("#pDestList"),
      function () { return window.DESTINATIONS || []; }, destLabel,
      function (d) { state.dest = d ? d.id : null; });

    // Home airport prefill from prefs
    if (prefs.home) {
      var home = findAirport(prefs.home);
      if (home && fromAC) { state.from = home.id; fromAC.setSelected(home); }
    }

    // Dates default: out today+30, back today+37
    state.outDate = toISO(new Date(Date.now() + 30 * 86400000));
    state.backDate = toISO(new Date(Date.now() + 37 * 86400000));
    state.days = 8;   // 7 nights
    var outEl = $("#pDateOut"), backEl = $("#pDateBack");
    if (outEl) { outEl.value = state.outDate; outEl.addEventListener("change", fixDates); }
    if (backEl) { backEl.value = state.backDate; backEl.addEventListener("change", fixDates); }
    var flexChk = $("#pFlexible");
    if (flexChk) flexChk.addEventListener("change", function () { /* flexible dates are noted only — no pricing change */ });

    // Steppers
    var limits = { adults: [1, 9, "adultsVal"], children: [0, 6, "childrenVal"], rooms: [1, 5, "roomsVal"] };
    $$("[data-step-btn]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var target = String(btn.dataset.target || "").replace(/Val$/, "");
        var conf = limits[target];
        if (!conf) return;
        var next = (state[target] || 0) + (Number(btn.dataset.delta) || 0);
        state[target] = Math.min(conf[1], Math.max(conf[0], next));
        var span = document.getElementById(conf[2]);
        if (span) span.textContent = state[target];
      });
    });

    // Style cards
    $$("#styleCards .style-card").forEach(function (card) {
      var on = card.dataset.style === state.style;
      card.classList.toggle("selected", on);
      card.classList.toggle("active", on);
      card.addEventListener("click", function () {
        state.style = card.dataset.style;
        $$("#styleCards .style-card").forEach(function (c) {
          c.classList.toggle("selected", c === card);
          c.classList.toggle("active", c === card);
        });
      });
    });

    // Interest chips
    var chipWrap = $("#interestChips");
    if (chipWrap) {
      chipWrap.innerHTML = (window.INTERESTS || []).map(function (i) {
        return '<button type="button" class="chip interest-chip' + (state.interests.has(i.id) ? " active" : "") +
          '" data-id="' + esc(i.id) + '">' + esc(i.label) + "</button>";
      }).join("");
      $$(".interest-chip", chipWrap).forEach(function (chip) {
        chip.addEventListener("click", function () {
          var id = chip.dataset.id;
          if (state.interests.has(id)) state.interests.delete(id); else state.interests.add(id);
          chip.classList.toggle("active", state.interests.has(id));
        });
      });
    }

    // Nav buttons
    var prev = $("#btnPrev"), next = $("#btnNext");
    if (prev) prev.addEventListener("click", function () { if (state.step > 1) showStep(state.step - 1); });
    if (next) next.addEventListener("click", function () {
      if (state.step === 5) { generate(); return; }
      if (!validateStep(state.step)) return;
      showStep(state.step + 1);
    });
    $$("#stepDots li[data-step]").forEach(function (li) {
      li.addEventListener("click", function () {
        var target = +li.dataset.step;
        if (target < state.step) showStep(target);
      });
    });

    var resultsEl = $("#results");
    if (resultsEl) resultsEl.addEventListener("click", function (e) {
      var btn = e.target.closest ? e.target.closest("[data-retry]") : null;
      if (btn) retry(btn.dataset.retry);
    });

    var saveBtn = $("#saveJourneyBtn");
    if (saveBtn) saveBtn.addEventListener("click", saveJourney);
    var editBtn = $("#editBtn");
    if (editBtn) editBtn.addEventListener("click", function () {
      var res = $("#results"), wiz = $("#wizard");
      if (res) res.hidden = true;
      if (wiz) wiz.hidden = false;
      showStep(5);
    });

    // Prefill: handoff (from Explore) first, then URL params win.
    var autogen = false;
    try {
      var raw = localStorage.getItem("yn_handoff");
      if (raw) {
        var handoff = JSON.parse(raw);
        localStorage.removeItem("yn_handoff");
        applyPrefill(handoff);
        if (handoff.autogen) autogen = true;
      }
    } catch (e) { /* ignore malformed handoff */ }
    var params = {};
    new URLSearchParams(window.location.search).forEach(function (v, k) { params[k] = v; });
    if (Object.keys(params).length) {
      applyPrefill(params);
      if (params.autogen === "1" || params.autogen === "true") autogen = true;
    }
    if (flexSel && params.flex != null) { flexSel.value = params.flex; state.flex = parseFloat(params.flex) || 0; }

    showStep(1);
    if (autogen) {
      showStep(5);
      setTimeout(generate, 400);
    }
  }

  // Start once the page is ready AND the user's saved preferences have loaded.
  function start() {
    YN.myData.ready.then(function () {
      prefs = YN.getPrefs();
      state.currency = prefs.currency || "USD";
      state.style = prefs.style || "standard";
      state.interests = new Set(prefs.interests || []);
      init();
    });
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", start);
  else start();
})();
