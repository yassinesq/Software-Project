/* Yallah Nsafro — shared chrome: helpers, prefs, preloader, toast, modal, auth, nav, reveal.
   Exposes window.YN synchronously at load; page scripts (loaded after this file) use it. */
(function () {
  "use strict";

  /* ---------- Helpers ---------- */
  const $ = (s, c) => (c || document).querySelector(s);
  const $$ = (s, c) => Array.from((c || document).querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");

  /* ---------- Prefs & user ---------- */
  const PREFS_KEY = "yn_prefs", USER_KEY = "yn_user";
  const PREFS_DEFAULTS = { currency: "USD", style: "standard", interests: [], home: "casablanca" };
  let prefs = Object.assign({}, PREFS_DEFAULTS);   // replaced by the user's saved preferences after login

  // Older versions kept trips, saved destinations and preferences in the browser.
  // Everything now lives in the database on the server, so remove those old copies.
  ["yn_journeys", "yn_saved_dests", PREFS_KEY, "yn_creds"].forEach((key) => {
    try { localStorage.removeItem(key); } catch (e) { /* storage unavailable */ }
  });

  function getPrefs() { return prefs; }
  function getUser() {
    try {
      const user = JSON.parse(localStorage.getItem(USER_KEY) || "null");
      return user && user.token ? user : null;   // a login without a token comes from an older version
    } catch (e) { return null; }
  }

  /* ---------- Currency formatting ---------- */
  function fmtUSD(usd) { return "$" + Math.round(usd).toLocaleString("en-US"); }
  function fmt(usd, cur) {
    const code = cur || (prefs && prefs.currency) || "USD";
    const c = (typeof CURRENCIES !== "undefined" && CURRENCIES[code]) || { rate: 1, symbol: "$" };
    const num = Math.round(usd * c.rate).toLocaleString("en-US");
    return c.suffix ? num + " " + String(c.symbol).trim() : c.symbol + num;
  }

  /* ---------- Preloader ---------- */
  window.addEventListener("load", () => setTimeout(() => document.body.classList.add("loaded"), 350));
  setTimeout(() => document.body.classList.add("loaded"), 2500); // safety

  /* ---------- Toast ---------- */
  function toast(msg) {
    const t = $("#toast"); if (!t) return;
    t.textContent = msg; t.classList.add("show");
    clearTimeout(t._h); t._h = setTimeout(() => t.classList.remove("show"), 2800);
  }

  /* ---------- Modal ---------- */
  function openModal(html) {
    const modal = $("#modal"), modalCard = $("#modalCard");
    if (!modal || !modalCard) return;
    modalCard.innerHTML = html; modal.classList.add("open"); document.body.style.overflow = "hidden";
  }
  function closeModal() {
    const modal = $("#modal"); if (!modal) return;
    modal.classList.remove("open"); document.body.style.overflow = "";
  }

  /* ---------- Reveal on scroll ---------- */
  let revealIO = null;
  function observeReveals() {
    const els = $$(".reveal").filter((el) => !el.dataset.revealObserved);
    if (!els.length) return;
    if (!("IntersectionObserver" in window)) { els.forEach((el) => el.classList.add("in")); return; }
    if (!revealIO) {
      revealIO = new IntersectionObserver((es) => es.forEach((en) => {
        if (en.isIntersecting) { en.target.classList.add("in"); revealIO.unobserve(en.target); }
      }), { threshold: 0.12 });
    }
    els.forEach((el) => { el.dataset.revealObserved = "1"; revealIO.observe(el); });
  }

  /* ---------- Talking to the Java server about accounts ----------
     The server saves accounts in data/db.json. Every answer looks like
     { ok: true, user: {id, name, email} }  or  { ok: false, error: "message" }. */
  async function accountRequest(action, body) {
    try {
      const response = await fetch("/api/account/" + action, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body)
      });
      return await response.json();
    } catch (e) {
      return { ok: false, error: "Can't reach the server. Start it with: mvn spring-boot:run" };
    }
  }

  /* ---------- What the logged-in user saved (trips, ♥ destinations, preferences) ----------
     All of it is stored in data/db.json on the server, inside the user's account.
     The server answers with the user's up-to-date data every time:
       { ok: true, journeys: [...], savedDestinations: [...], preferences: {...} }
     Pages listen to the "yn:mydata" event to redraw when this data changes. */
  let myData = { journeys: [], savedDestinations: [] };

  function useMyData(answer) {
    myData = { journeys: answer.journeys || [], savedDestinations: answer.savedDestinations || [] };
    prefs = Object.assign({}, PREFS_DEFAULTS, answer.preferences || {});
    document.dispatchEvent(new CustomEvent("yn:mydata"));
  }
  function forgetMyData() {
    useMyData({});
  }

  // path "" = load everything; otherwise POST the body (the token is added automatically).
  async function myDataRequest(path, body) {
    const user = getUser();
    if (!user) return { ok: false, error: "Please log in first." };
    try {
      let response;
      if (body) {
        response = await fetch("/api/my-data" + path, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(Object.assign({ token: user.token }, body))
        });
      } else {
        response = await fetch("/api/my-data?token=" + encodeURIComponent(user.token));
      }
      const answer = await response.json();
      if (answer.ok) {
        useMyData(answer);
      } else if (answer.error === "Please log in again.") {
        logOut(true);   // the token is not valid any more (for example the database was reset)
      }
      return answer;
    } catch (e) {
      return { ok: false, error: "Can't reach the server. Start it with: mvn spring-boot:run" };
    }
  }

  const myDataApi = {
    isLoggedIn: () => getUser() !== null,
    journeys: () => myData.journeys,
    savedDestinations: () => myData.savedDestinations,
    load: () => myDataRequest(""),
    addJourney: (journey) => myDataRequest("/journeys", { journey }),
    deleteJourney: (journeyId) => myDataRequest("/journeys/delete", { journeyId }),
    setSavedDestinations: (list) => myDataRequest("/destinations", { savedDestinations: list }),
    setPreferences: (preferences) => myDataRequest("/preferences", { preferences })
  };
  // Pages wait for this before drawing saved things.
  myDataApi.ready = getUser() ? myDataApi.load() : Promise.resolve(null);

  function savePrefs(p) {
    return myDataApi.setPreferences(Object.assign({}, prefs, p || {}));
  }

  /** Shown when a visitor who is not logged in tries to save something. */
  function requireLogin(message) {
    toast(message || "Log in to save.");
    openAuth("login");
  }

  /* ---------- Sign in / sign up ---------- */
  function openAuth(mode) {
    openModal(`<button class="modal-x" data-close aria-label="Close">×</button>
      <div class="modal-body auth">
        <span class="kicker">Yallah Nsafro</span><h3>${mode === "signup" ? "Create your account" : "Welcome back"}</h3>
        <div class="auth-tabs">
          <button class="${mode === "login" ? "active" : ""}" data-auth="login">Login</button>
          <button class="${mode === "signup" ? "active" : ""}" data-auth="signup">Sign Up</button></div>
        <form id="authForm" novalidate>
          ${mode === "signup" ? `<label>Full name<input id="authName" type="text" placeholder="e.g. Salma Benali" required></label>` : ""}
          <label>Email<input id="authEmail" type="email" placeholder="you@example.com" required></label>
          <label>Password<input id="authPass" type="password" placeholder="At least 6 characters" required></label>
          <p class="form-err" id="authErr"></p>
          <button class="btn btn-terra btn-wide" type="submit">${mode === "signup" ? "Sign up" : "Log in"}</button>
        </form>
        <p class="auth-note">Your password is stored encrypted on our server.</p>
      </div>`);
    const modalCard = $("#modalCard"); if (!modalCard) return;
    $$("[data-auth]", modalCard).forEach((b) => b.addEventListener("click", () => openAuth(b.dataset.auth)));
    const form = $("#authForm", modalCard); if (!form) return;
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const email = $("#authEmail").value.trim(), pass = $("#authPass").value;
      const name = mode === "signup" ? $("#authName").value.trim() : email.split("@")[0];
      const err = $("#authErr");
      if (mode === "signup" && name.length < 2) { err.textContent = "Please enter your name."; return; }
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { err.textContent = "Please enter a valid email address."; return; }
      if (pass.length < 6) { err.textContent = "Password must be at least 6 characters."; return; }
      const button = $("#authForm button[type=submit]");
      button.disabled = true;
      const answer = mode === "signup"
        ? await accountRequest("signup", { name, email, password: pass })
        : await accountRequest("login", { email, password: pass });
      button.disabled = false;
      if (!answer.ok) { err.textContent = answer.error; return; }
      const user = Object.assign({}, answer.user, { token: answer.token });
      try { localStorage.setItem(USER_KEY, JSON.stringify(user)); } catch (e2) { /* storage unavailable */ }
      await myDataApi.load();   // bring in the user's saved trips, destinations and preferences
      renderUser();
      openModal(`<button class="modal-x" data-close aria-label="Close">×</button><div class="modal-body auth center">
        <div class="success-ring">✓</div><h3>${mode === "signup" ? "Account created" : "Welcome back"}, ${esc(user.name.split(" ")[0])}!</h3>
        <p>You're signed in as ${esc(user.email)}.</p>
        <button class="btn btn-dark" data-close>Start exploring</button></div>`);
      toast(`Signed in as ${user.name.split(" ")[0]}`);
    });
  }
  function closeAccountMenu() {
    const m = $("#accountMenu"); if (m) m.remove();
    const btn = $("#authBtn"); if (btn) btn.setAttribute("aria-expanded", "false");
  }
  function logOut(silent) {
    closeAccountMenu();
    try { localStorage.removeItem(USER_KEY); } catch (e) { /* storage unavailable */ }
    renderUser();
    forgetMyData();
    if (silent !== true) toast("Logged out. Safe travels!");
  }
  function openAccountMenu() {
    const btn = $("#authBtn"), user = getUser();
    if (!btn || !user) return;
    if ($("#accountMenu")) { closeAccountMenu(); return; }
    const menu = document.createElement("div");
    menu.id = "accountMenu"; menu.className = "account-menu"; menu.setAttribute("role", "menu");
    const initials = user.name.split(/\s+/).map((w) => w[0] || "").join("").slice(0, 2).toUpperCase();
    menu.innerHTML = `<div class="account-head"><span class="account-avatar">${esc(initials)}</span>
        <div><strong>${esc(user.name)}</strong><span>${esc(user.email)}</span></div></div>
      <a role="menuitem" href="journeys.html"><span aria-hidden="true">🧳</span> My journeys</a>
      <button role="menuitem" type="button" data-act="password"><span aria-hidden="true">🔑</span> Change password</button>
      <button role="menuitem" type="button" data-act="logout" class="danger"><span aria-hidden="true">↪</span> Log out</button>`;
    btn.parentElement.appendChild(menu);
    btn.setAttribute("aria-expanded", "true");
    menu.querySelector('[data-act="password"]').addEventListener("click", () => { closeAccountMenu(); openChangePassword(); });
    menu.querySelector('[data-act="logout"]').addEventListener("click", () => logOut());
    const first = menu.querySelector("[role=menuitem]"); if (first) first.focus();
  }
  function openChangePassword() {
    const user = getUser(); if (!user) return;
    openModal(`<button class="modal-x" data-close aria-label="Close">×</button>
      <div class="modal-body auth">
        <span class="kicker">Account</span><h3>Change password</h3>
        <form id="pwForm" novalidate>
          <label>Current password<input id="pwCurrent" type="password" autocomplete="current-password" required></label>
          <label>New password<input id="pwNew" type="password" autocomplete="new-password" placeholder="At least 6 characters" required></label>
          <label>Confirm new password<input id="pwConfirm" type="password" autocomplete="new-password" required></label>
          <p class="form-err" id="pwErr"></p>
          <button class="btn btn-terra btn-wide" type="submit">Update password</button>
        </form>
      </div>`);
    const form = $("#pwForm"); if (!form) return;
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const cur = $("#pwCurrent").value, next = $("#pwNew").value, conf = $("#pwConfirm").value, err = $("#pwErr");
      if (next !== conf) { err.textContent = "The new passwords don't match."; return; }
      // The server checks the current password and saves the new one in data/db.json.
      const answer = await accountRequest("change-password", { email: user.email, password: cur, newPassword: next });
      if (!answer.ok) { err.textContent = answer.error; return; }
      openModal(`<button class="modal-x" data-close aria-label="Close">×</button><div class="modal-body auth center">
        <div class="success-ring">✓</div><h3>Password updated</h3>
        <p>Use your new password next time you log in as ${esc(user.email)}.</p>
        <button class="btn btn-dark" data-close>Done</button></div>`);
      toast("Password updated.");
    });
  }

  function renderUser() {
    const btn = $("#authBtn"); if (!btn) return;
    const user = getUser();
    if (user) {
      btn.innerHTML = `<span class="nav-avatar">${esc(user.name.trim()[0] || "?").toUpperCase()}</span> ${esc(user.name.split(" ")[0])} <span class="nav-caret" aria-hidden="true">▾</span>`;
      btn.title = "Account"; btn.setAttribute("aria-haspopup", "menu"); btn.setAttribute("aria-expanded", "false");
    } else { btn.textContent = "Sign In"; btn.title = ""; btn.removeAttribute("aria-haspopup"); btn.removeAttribute("aria-expanded"); }
  }

  /* ---------- Public namespace (defined synchronously, before DOMContentLoaded) ---------- */
  window.YN = { $, $$, toast, openModal, closeModal, fmt, getPrefs, savePrefs, getUser, esc, observeReveals,
    myData: myDataApi, requireLogin };

  /* ---------- Chrome wiring ---------- */
  document.addEventListener("DOMContentLoaded", () => {
    /* Modal: backdrop / [data-close] click + Escape */
    const modal = $("#modal");
    if (modal) modal.addEventListener("click", (e) => { if (e.target === modal || e.target.closest("[data-close]")) closeModal(); });
    document.addEventListener("keydown", (e) => { if (e.key === "Escape") closeModal(); });

    /* Auth button */
    const authBtn = $("#authBtn");
    if (authBtn) {
      renderUser();
      authBtn.addEventListener("click", () => {
        const user = getUser();
        if (user) openAccountMenu();
        else openAuth("login");
      });
      document.addEventListener("click", (e) => {
        if ($("#accountMenu") && !e.target.closest("#accountMenu") && !e.target.closest("#authBtn")) closeAccountMenu();
      });
      document.addEventListener("keydown", (e) => { if (e.key === "Escape") closeAccountMenu(); });
    }

    /* Mobile nav */
    const burger = $("#burger"), nav = $("#navLinks");
    if (burger && nav) {
      burger.addEventListener("click", () => { nav.classList.toggle("open"); burger.classList.toggle("x"); });
      $$("a", nav).forEach((a) => a.addEventListener("click", () => { nav.classList.remove("open"); burger.classList.remove("x"); }));
    }

    /* Active page link */
    if (nav) {
      const here = (location.pathname.split("/").pop() || "index.html").toLowerCase();
      $$("a", nav).forEach((a) => {
        const target = (a.getAttribute("href") || "").split(/[?#]/)[0].split("/").pop().toLowerCase();
        if (target && target === here) a.classList.add("active");
      });
    }

    /* Header shadow on scroll */
    const header = $("#siteNav");
    if (header) window.addEventListener("scroll", () => header.classList.toggle("scrolled", window.scrollY > 40), { passive: true });

    /* Reveal for static content; page scripts re-call YN.observeReveals() after dynamic renders */
    observeReveals();
  });
})();
