import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  deleteUser,
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  reauthenticateWithPopup,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDocs,
  getFirestore,
  onSnapshot,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

import {
  allocateQuantityDelta,
  binForWarehouse,
  buildBackupPayload,
  buildDemoSeed,
  buildExecutiveSummaryReport,
  buildSimulatedDemoAiAnswer,
  buildTeamInviteEmailPayload,
  classifyIndianSkuWithAi,
  CLIENT_ROLE_META,
  computeAiCommandCenter,
  computeCategoryZoneHealth,
  computeClearanceSellingPrice,
  computeClientSmartBasket,
  computeHourlyArrivals,
  computeMarginPercent,
  computeOfflineForecastSummary,
  computeSuggestedReorderQty,
  computeTotalGstCredit,
  dateInputToExpiryDays,
  DAY_MS,
  daysOfCover,
  daysUntilExpiry,
  DEMO_ORG_NAME,
  DEMO_USER_EMAIL,
  DEMO_USER_NAME,
  escapeHtml,
  expiryDaysToDateInput,
  exportInventoryCsv,
  exportMovementsCsv,
  formatDateTime,
  formatDayMonth,
  formatInr,
  formatInrCompact,
  formatInrWhole,
  INDIAN_FLEET_TYPES,
  INDIAN_HUB_PRESETS,
  itemHealth,
  normalizeEmail,
  normalizeRole,
  parsedBins,
  parsedCargo,
  parseInvoiceOrManifestText,
  QUICK_SAMPLE_BARCODES,
  requiresEWayBill,
  resolveAiCopilotIntent,
  rolePermissions,
  TERMS_SECTIONS,
  validateAiPrompt,
  validateBackupJson,
} from "./stockchest-core.js";

// Fixed StockChest Firebase Project Configuration (preserve verbatim)
const firebaseConfig = {
  apiKey: "AIzaSyBjoDyMX6eKHmBRSiigV96tjvFVuXMWeAQ",
  authDomain: "gen-lang-client-0628677415.firebaseapp.com",
  projectId: "gen-lang-client-0628677415",
  storageBucket: "gen-lang-client-0628677415.firebasestorage.app",
};
const FIRESTORE_DB_ID = "ai-studio-android-stockpul-eecf6bc7-73ee-442c-9378-b23e705faac9";

const DEMO_ACTIVE_KEY = "stockchest_demo_active_v1";
const DEMO_STATE_KEY = "stockchest_demo_state_v2";
const THEME_KEY = "stockchest_theme";
const AI_MODE_KEY = "stockchest_ai_mode_v1";
const GEMINI_SESSION_KEY = "stockchest_gemini_session_key_v1";
const GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models";
const GEMINI_WEB_MODEL = "gemini-2.5-flash";

let app, auth, db;
let firebaseReady = false;
try {
  app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  db = getFirestore(app, FIRESTORE_DB_ID);
  firebaseReady = true;
} catch (err) {
  console.warn("Firebase Web init note:", err);
}

// Application State
let currentUser = null;
let demoActive = localStorage.getItem(DEMO_ACTIVE_KEY) === "1";
let demoRole = "OWNER";
let demoOrgName = DEMO_ORG_NAME;
let activeWorkspaceUid = null;
let actualRole = "OWNER";
let previewRole = null;
let workspaceProfile = { organizationName: "", displayName: "" };
let sharedWorkspaces = [];
let teamMembers = [];

let activeTab = "home";
let lastRenderedTabKey = null;
let activeOpsSubTab = "pos";
let selectedWarehouseFilter = "All";
let statusFilter = "All";
let categoryFilter = "All";
let sortBy = "priority";
let sortAsc = true;
let stockSearch = "";
let quickEntryOpen = false;
let quickEntryType = "Sale";
let csvPreviewOpen = false;

let expandedHubSection = "";
let expandedHubIds = new Set();

let aiMode = localStorage.getItem(AI_MODE_KEY) || "both_optional";
let aiForecastSummary = null;
let aiLoading = false;
let aiMessages = [];
let aiQuestionDraft = "";
let whatIfDemandPct = 0;
let whatIfLeadShift = 0;
let aiParsedManifestRows = [];
let aiInvoiceTextDraft = "";

let liveItems = [];
let liveOrders = [];
let liveHubs = [];
let liveBatches = [];
let liveMovements = [];
let liveBackups = [];
let liveVehicles = [];
let clientOrders = [];
let clientCart = [];
let clientSearch = "";
let clientCategoryFilter = "All";
let clientBuyerName = "Retail Partner Buyer";

let sidebarCollapsed = localStorage.getItem("stockchest_sidebar_collapsed") === "1";
let prevNonClientRole = "OWNER";
let aiMiniOpen = false;
let miniAiMessages = [];
let notifPopoverOpen = false;
let lastInviteUrl = "";
let lastSimEmailText = "";
let pendingJoinHint = null;

try {
  const qp = new URLSearchParams(window.location.search);
  const joinUid = qp.get("join_org");
  const joinOrg = qp.get("org");
  if (joinUid) pendingJoinHint = { ownerUid: joinUid, orgName: joinOrg || "Shared Organization" };
} catch {}

let directoryUnsub = null;
let membersListUnsub = null;
let workspaceUnsubs = [];

// Modal state
let editingSkuDocId = null;
let adjustingSkuDocId = null;
let adjustSelectedType = "Sale";
let adjustSelectedWh = "";
let dispatchingPoDocId = null;
let scannerTargetMode = "lookup";
let scannerStream = null;
let scannerTimer = null;
let execSummaryText = "";

function isDemoSession() {
  return !currentUser && demoActive;
}

function isWelcomeSession() {
  return !currentUser && !demoActive;
}

function getEffectiveRole() {
  if (isDemoSession()) return normalizeRole(demoRole, true);
  if (!currentUser) return "OWNER";
  if (actualRole === "OWNER" && previewRole) return normalizeRole(previewRole, true);
  return actualRole;
}

function isClientPreview() {
  return getEffectiveRole() === "CLIENT";
}

function getEffectivePerms() {
  const r = getEffectiveRole();
  return r === "CLIENT" ? CLIENT_ROLE_META : rolePermissions(r, true);
}

function getActorName() {
  if (isDemoSession()) return `Demo (${getEffectiveRole()})`;
  return currentUser?.displayName || currentUser?.email || "Web User";
}

function getWorkspaceTitle() {
  if (isDemoSession()) return demoOrgName || DEMO_ORG_NAME;
  if (!currentUser) return "Welcome";
  if (workspaceProfile.organizationName) return workspaceProfile.organizationName;
  if (activeWorkspaceUid === currentUser.uid) {
    return `${currentUser.displayName || "My"} Organization`;
  }
  const shared = sharedWorkspaces.find((w) => w.ownerUid === activeWorkspaceUid);
  if (shared) return shared.organizationName || `${shared.ownerName || "Partner"}'s Organization`;
  return "Shared Organization";
}

function getSessionGeminiKey() {
  try {
    return (sessionStorage.getItem(GEMINI_SESSION_KEY) || "").trim();
  } catch {
    return "";
  }
}

function maskKey(raw) {
  const s = String(raw || "").trim();
  if (!s) return "";
  if (s.length <= 8) return `••••${s.slice(-2)}`;
  return `${s.slice(0, 4)}••••${s.slice(-4)}`;
}

function jsAttr(val) {
  return escapeHtml(JSON.stringify(String(val ?? "")));
}

// Theme
function applyTheme(theme) {
  const clean = theme === "dark" ? "dark" : "light";
  document.documentElement.setAttribute("data-theme", clean);
  localStorage.setItem(THEME_KEY, clean);
  const btn = document.getElementById("theme-toggle-btn");
  if (btn) btn.textContent = clean === "dark" ? "Light Mode" : "Dark Mode";
  const sideBtn = document.getElementById("sidebar-theme-btn");
  if (sideBtn) {
    const span = sideBtn.querySelector("span");
    if (span) span.textContent = clean === "dark" ? "Light Mode" : "Dark Mode";
  }
}
window.toggleTheme = () => {
  const cur = document.documentElement.getAttribute("data-theme") || "light";
  applyTheme(cur === "dark" ? "light" : "dark");
};
applyTheme(localStorage.getItem(THEME_KEY) || "light");
if (sidebarCollapsed) document.body.classList.add("sidebar-collapsed");

// Toast & Error Helpers
function showToast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => el.classList.remove("show"), 3400);
}

function showAuthError(msg) {
  const box = document.getElementById("auth-error-box");
  if (!box) return;
  if (!msg) {
    box.style.display = "none";
    box.textContent = "";
    return;
  }
  box.style.display = "block";
  box.textContent = msg;
}

window.openModal = (id) => {
  const el = document.getElementById(id);
  if (el) el.classList.add("open");
};
window.closeModal = (id) => {
  const el = document.getElementById(id);
  if (el) el.classList.remove("open");
};
document.querySelectorAll(".modal-backdrop").forEach((backdrop) => {
  backdrop.addEventListener("click", (e) => {
    if (e.target === backdrop) backdrop.classList.remove("open");
  });
});

function clientOrdersStorageKey() {
  return `stockchest_client_orders_${activeWorkspaceUid || "live"}`;
}

function hydrateLiveClientOrders() {
  try {
    const raw = localStorage.getItem(clientOrdersStorageKey());
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) {
        clientOrders = parsed;
        return;
      }
    }
  } catch {}
  clientOrders = buildDemoSeed().clientOrders || [];
}

function persistLiveClientOrders() {
  if (isDemoSession()) return;
  try {
    localStorage.setItem(clientOrdersStorageKey(), JSON.stringify(clientOrders));
  } catch {}
}

// Demo Persistence
function hydrateDemo(forceReset = false) {
  let saved = null;
  if (!forceReset) {
    try {
      const raw = localStorage.getItem(DEMO_STATE_KEY);
      if (raw) saved = JSON.parse(raw);
    } catch {
      saved = null;
    }
  }
  const freshSeed = buildDemoSeed();
  const seed = saved && Array.isArray(saved.items) ? saved : freshSeed;
  demoOrgName = seed.organizationName || DEMO_ORG_NAME;
  demoRole = normalizeRole(saved?.demoRole || "OWNER", true);
  if (demoRole !== "CLIENT") prevNonClientRole = demoRole;
  liveItems = seed.items || [];
  liveHubs = seed.warehouses || [];
  liveOrders = seed.orders || [];
  liveBatches = seed.batches || [];
  liveMovements = seed.movements || [];
  liveBackups = seed.backupSuppliers || [];
  liveVehicles = seed.vehicles || [];
  teamMembers = seed.members || [];
  clientOrders = Array.isArray(seed.clientOrders) ? seed.clientOrders : (freshSeed.clientOrders || []);
  if (forceReset) clientCart = [];
  aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), true);
  persistDemo();
}

function persistDemo() {
  if (!isDemoSession()) return;
  try {
    localStorage.setItem(
      DEMO_STATE_KEY,
      JSON.stringify({
        organizationName: demoOrgName,
        demoRole,
        items: liveItems,
        warehouses: liveHubs,
        orders: liveOrders,
        batches: liveBatches,
        movements: liveMovements,
        backupSuppliers: liveBackups,
        vehicles: liveVehicles,
        members: teamMembers,
        clientOrders,
      })
    );
  } catch (e) {
    console.warn("Demo persist skipped:", e);
  }
}

// Chrome & Workspace Switcher Sync
function updateChrome() {
  const navAuth = document.getElementById("nav-auth-btn");
  const navDemo = document.getElementById("nav-demo-btn");
  const heroAuth = document.getElementById("hero-auth-btn");
  const heroDemo = document.getElementById("hero-demo-btn");
  const cardAuth = document.getElementById("card-auth-btn");
  const badge = document.getElementById("session-badge");
  const roleBadge = document.getElementById("role-badge");
  const previewBadge = document.getElementById("preview-badge");
  const title = document.getElementById("console-title");
  const subtitle = document.getElementById("console-subtitle");
  const nameEl = document.getElementById("user-name");
  const emailEl = document.getElementById("user-email");
  const avatar = document.getElementById("user-avatar");
  const demoStrip = document.getElementById("demo-control-strip");
  const wsBar = document.getElementById("workspace-bar");
  const tabBar = document.getElementById("console-tabs");
  const teamBtn = document.getElementById("open-team-btn");
  const noticeBox = document.getElementById("role-notice-box");
  const ownerPrevWrap = document.getElementById("owner-preview-wrap");

  document.body.classList.toggle("session-active", Boolean(currentUser || demoActive));

  if (currentUser) {
    const eff = getEffectiveRole();
    const effMeta = rolePermissions(eff, true);
    navAuth.textContent = "Sign Out";
    navDemo.classList.add("hidden");
    heroAuth.textContent = "Open Workspace";
    heroDemo.classList.add("hidden");
    cardAuth.textContent = "Sign Out";

    badge.className = "live-tag";
    badge.textContent = "LIVE SYNC";
    roleBadge.classList.remove("hidden");
    roleBadge.textContent = effMeta.label;
    if (actualRole === "OWNER" && previewRole && previewRole !== "OWNER") {
      previewBadge.classList.remove("hidden");
      previewBadge.textContent = `Viewing as ${effMeta.label}`;
    } else {
      previewBadge.classList.add("hidden");
    }

    title.textContent = getWorkspaceTitle();
    subtitle.textContent = "Real-time cloud workspace · Automated sync enabled";
    nameEl.textContent = currentUser.displayName || "Signed-in User";
    emailEl.textContent = currentUser.email || currentUser.uid;
    if (currentUser.photoURL) {
      avatar.innerHTML = `<img src="${escapeHtml(currentUser.photoURL)}" alt="User avatar" />`;
    } else {
      avatar.textContent = (currentUser.displayName || currentUser.email || "U").charAt(0).toUpperCase();
    }
    demoStrip.classList.remove("visible");
    wsBar.classList.add("visible");
    tabBar.classList.remove("hidden");
    teamBtn.classList.remove("hidden");
    if (actualRole === "OWNER") {
      ownerPrevWrap.classList.remove("hidden");
      ["OWNER", "MANAGER", "EMPLOYEE", "CLIENT"].forEach((r) => {
        const el = document.getElementById(`prev-role-${r}`);
        if (el) el.classList.toggle("active", (previewRole || "OWNER") === r);
      });
    } else {
      ownerPrevWrap.classList.add("hidden");
    }
    if (eff === "CLIENT") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Client Storefront Preview: Showing public MRP catalog and order delivery status only. Internal costs, suppliers, POs, and hub admin controls are hidden.";
    } else if (eff === "EMPLOYEE") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Floor Staff View: Scan SKUs, adjust stock counts, and submit purchase requests. Catalog pricing, hub setup, approvals, and deletions are restricted.";
    } else if (eff === "MANAGER") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Manager View: Full inventory, hub transfers, batch expiry, dock scheduling, and PO approvals. Team access and deletions remain Owner-only.";
    } else {
      noticeBox.classList.add("hidden");
    }
  } else if (demoActive) {
    const effMeta = getEffectivePerms();
    navAuth.textContent = "Sign in with Google";
    navDemo.classList.add("hidden");
    heroAuth.textContent = "Sign in with Google";
    heroDemo.classList.remove("hidden");
    heroDemo.textContent = "Resume Interactive Demo";
    cardAuth.textContent = "Sign in with Google";

    badge.className = "demo-tag";
    badge.textContent = "DEMO WORKSPACE";
    roleBadge.classList.remove("hidden");
    roleBadge.textContent = `Role: ${effMeta.label}`;
    previewBadge.classList.add("hidden");

    title.textContent = demoOrgName;
    subtitle.textContent = "Interactive evaluation workspace · Switch roles or reset data anytime";
    nameEl.textContent = DEMO_USER_NAME;
    emailEl.textContent = "Sample Indian retail catalog · Sign in with Google to save to the cloud";
    avatar.textContent = "DM";

    demoStrip.classList.add("visible");
    wsBar.classList.remove("visible");
    tabBar.classList.remove("hidden");
    teamBtn.classList.remove("hidden");
    ["OWNER", "MANAGER", "EMPLOYEE", "CLIENT"].forEach((r) => {
      const btn = document.getElementById(`demo-role-${r}`);
      if (btn) btn.classList.toggle("active", demoRole === r);
    });
    if (demoRole === "CLIENT") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Client Preview Active: Browse customer MRP catalog, fill basket, place live demo orders, and inspect 4-step delivery progress.";
    } else if (demoRole === "EMPLOYEE") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Previewing Employee role: Stock counts, barcode lookups, movements, and purchase order requests enabled.";
    } else if (demoRole === "MANAGER") {
      noticeBox.classList.remove("hidden");
      noticeBox.textContent = "Previewing Manager role: Manage SKUs, warehouses, batches, inbound fleet, and purchase order approvals.";
    } else {
      noticeBox.classList.add("hidden");
    }
  } else {
    navAuth.textContent = "Continue with Google";
    navDemo.classList.remove("hidden");
    heroAuth.textContent = "Continue with Google";
    heroDemo.classList.remove("hidden");
    heroDemo.textContent = "Launch Interactive Demo";
    cardAuth.textContent = "Continue with Google";

    badge.className = "demo-tag";
    badge.textContent = "Interactive Preview";
    roleBadge.classList.add("hidden");
    previewBadge.classList.add("hidden");

    title.textContent = "StockChest — Workspace";
    subtitle.textContent = "Explore the live Indian retail demo or sign in with Google";
    nameEl.textContent = "Guest Session";
    emailEl.textContent = "Try every warehouse, GST & RBAC workflow right away";
    avatar.textContent = "SC";

    demoStrip.classList.remove("visible");
    wsBar.classList.remove("visible");
    tabBar.classList.add("hidden");
    teamBtn.classList.add("hidden");
    noticeBox.classList.add("hidden");
  }
  renderWorkspaceSelect();
  renderAppShellChrome();
}

function getShellNavItems() {
  if (isClientPreview()) {
    const cartUnits = clientCart.reduce((s, c) => s + Number(c.qty || 0), 0);
    const activeOrders = clientOrders.filter((o) => Number(o.statusStep || 0) < 3).length;
    return [
      { section: "Client Storefront" },
      { id: "client_catalog", label: "Client Catalog", badge: cartUnits ? `${cartUnits} in cart` : "", tone: cartUnits ? "warn" : "" },
      { id: "client_orders", label: "My Orders & Tracking", badge: activeOrders ? String(activeOrders) : "", tone: activeOrders ? "warn" : "" },
    ];
  }
  const lowCount = liveItems.filter((i) => itemHealth(i) !== "HEALTHY").length;
  const openPos = liveOrders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status)).length;
  const openClient = clientOrders.filter((o) => Number(o.statusStep || 0) < 3).length;
  const totalOrdBadge = openPos + openClient;
  const aiSummary = getLiveAiCommandCenter();
  return [
    { section: "AI & Overview" },
    { id: "home", label: "Home & AI Autopilot", badge: "", tone: "" },
    { id: "ai", label: "AI Command Center", badge: aiSummary.priorityActions.length ? `${aiSummary.priorityActions.length} AI` : `${aiSummary.healthScore}`, tone: aiSummary.healthScore < 70 ? "crit" : "warn" },
    { id: "stock", label: "Inventory & Scan", badge: lowCount ? String(lowCount) : "", tone: lowCount ? "crit" : "" },
    { id: "hubs", label: "Hubs & AI Rebalance", badge: aiSummary.crossHubTransfers.length ? `${aiSummary.crossHubTransfers.length} xfer` : String(liveHubs.length || ""), tone: aiSummary.crossHubTransfers.length ? "warn" : "" },
    { section: "Supply & Fulfillment" },
    { id: "orders:pos", label: "Orders & Client Dispatch", badge: totalOrdBadge ? String(totalOrdBadge) : "", tone: totalOrdBadge ? "warn" : "" },
    { id: "orders:inbound", label: "Inbound & 14d Flow", badge: liveVehicles.length ? String(liveVehicles.length) : "", tone: "" },
    { id: "orders:reserve", label: "Reserve & Backup", badge: "", tone: "" },
    { section: "Analytics & Admin" },
    { id: "orders:reports", label: "Reports & Print PDF", badge: "", tone: "" },
    { id: "orders:stocktake", label: "Stocktake & JSON", badge: "", tone: "" },
    { id: "gst", label: "GST & e-Way Calc", badge: "", tone: "" },
    { id: "team", label: "Team, Invite & Roles", badge: teamMembers.length ? String(teamMembers.length) : "", tone: "" },
  ];
}

function navIconSvg(id) {
  if (id === "home") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>`;
  if (id === "stock" || id === "client_catalog") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/></svg>`;
  if (id === "hubs") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"/></svg>`;
  if (id === "ai") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M12 2v4"/><path d="M12 18v4"/><path d="M2 12h4"/><path d="M18 12h4"/><circle cx="12" cy="12" r="4"/></svg>`;
  if (id === "gst") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="8" y1="12" x2="16" y2="12"/></svg>`;
  if (id === "team") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/></svg>`;
  if (id === "orders:inbound") return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="1" y="3" width="15" height="13" rx="2"/><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"/><circle cx="5.5" cy="18.5" r="2.5"/><circle cx="18.5" cy="18.5" r="2.5"/></svg>`;
  return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>`;
}

function renderAppShellChrome() {
  if (isWelcomeSession()) return;
  const effMeta = getEffectivePerms();
  const orgTitle = getWorkspaceTitle();
  const isClient = isClientPreview();
  const canSwitchClient = isDemoSession() || (currentUser && actualRole === "OWNER");

  const sideOrg = document.getElementById("sidebar-org-name");
  const sideRole = document.getElementById("sidebar-role-line");
  if (sideOrg) sideOrg.textContent = orgTitle;
  if (sideRole) sideRole.textContent = isDemoSession() ? `Demo · ${effMeta.label}` : `Live · ${effMeta.label}`;

  const sideClientBtn = document.getElementById("sidebar-client-btn");
  const topClientBtn = document.getElementById("topbar-client-btn");
  const backLbl = `Back to ${rolePermissions(prevNonClientRole || "OWNER").label}`;
  [sideClientBtn, topClientBtn].forEach((b) => {
    if (!b) return;
    b.classList.toggle("hidden", !canSwitchClient);
    b.classList.toggle("btn-primary", isClient);
    b.classList.toggle("btn-secondary", !isClient);
  });
  if (sideClientBtn) {
    const sp = sideClientBtn.querySelector("span");
    if (sp) sp.textContent = isClient ? backLbl : "See Client View";
  }
  if (topClientBtn) topClientBtn.textContent = isClient ? backLbl : "See Client View";

  const sideExit = document.getElementById("sidebar-exit-btn");
  if (sideExit) {
    const sp = sideExit.querySelector("span");
    if (sp) sp.textContent = isDemoSession() ? "Exit Demo" : "Sign Out";
  }

  const navList = document.getElementById("sidebar-nav-list");
  if (navList) {
    const currentKey = activeTab === "orders" ? `orders:${activeOpsSubTab}` : activeTab;
    navList.innerHTML = getShellNavItems()
      .map((item) => {
        if (item.section) {
          return `<div class="sidebar-section-label sidebar-hide-collapsed">${escapeHtml(item.section)}</div>`;
        }
        const active = currentKey === item.id;
        return `
          <button type="button" class="sidebar-nav-item ${active ? "active" : ""}" onclick="window.navigateShell(${jsAttr(item.id)})">
            <span class="sidebar-nav-left">
              <span class="sidebar-icon-badge">${navIconSvg(item.id)}</span>
              <span class="sidebar-hide-collapsed">${escapeHtml(item.label)}</span>
            </span>
            ${item.badge ? `<span class="sidebar-count-pill ${item.tone} sidebar-hide-collapsed">${escapeHtml(item.badge)}</span>` : ""}
          </button>`;
      })
      .join("");
  }

  // Topbar sync
  const titleMap = {
    home: "Workspace Overview",
    stock: "Inventory & Barcode Scan",
    hubs: "Warehouses, Transfers & Batches",
    ai: "AI Demand & Operations Center",
    orders: activeOpsSubTab === "inbound" ? "Inbound Fleet & 14d Flow"
      : activeOpsSubTab === "reserve" ? "Safety Reserve & Backup Suppliers"
      : activeOpsSubTab === "reports" ? "Valuation Reports & Print"
      : activeOpsSubTab === "stocktake" ? "Cycle Count & JSON Backup"
      : "Purchase & Client Orders",
    gst: "India GST, ITC & e-Way Calculator",
    team: "Team Access, Email Invites & RBAC",
    client_catalog: "Client Catalog & Storefront",
    client_orders: "My Orders & Delivery Tracker",
  };
  const topTitle = document.getElementById("topbar-title");
  const topSub = document.getElementById("topbar-subtitle");
  if (topTitle) topTitle.textContent = titleMap[activeTab] || "StockChest Workspace";
  if (topSub) topSub.textContent = orgTitle;

  const sessPill = document.getElementById("topbar-session-pill");
  const rolePill = document.getElementById("topbar-role-pill");
  if (sessPill) {
    sessPill.className = isDemoSession() ? "demo-tag" : "live-tag";
    sessPill.textContent = isDemoSession() ? "DEMO" : "LIVE";
  }
  if (rolePill) rolePill.textContent = effMeta.label;

  const topAiPill = document.getElementById("topbar-ai-pill");
  const topAiTxt = document.getElementById("topbar-ai-text");
  if (topAiPill && topAiTxt) {
    topAiPill.classList.toggle("hidden", isClient);
    const aiCmdTop = getLiveAiCommandCenter();
    topAiTxt.textContent = `AI ${aiCmdTop.healthScore}/100 · ${aiCmdTop.priorityActions.length} Actions`;
  }

  const topTeam = document.getElementById("topbar-team-btn");
  if (topTeam) topTeam.classList.toggle("hidden", isClient);
  const topAuth = document.getElementById("topbar-auth-btn");
  if (topAuth) topAuth.textContent = currentUser ? "Sign Out" : "Sign in Google";

  // Notification Bell Count
  const pendingPoCount = liveOrders.filter((o) => o.status === "PENDING").length;
  const expAlertCount = liveBatches.filter((b) => {
    const d = daysUntilExpiry(b.expiryDateMillis);
    return d !== null && d <= 10;
  }).length;
  const openClientCount = clientOrders.filter((o) => Number(o.statusStep || 0) < 3).length;
  const alertTotal = isClient ? openClientCount : (pendingPoCount + expAlertCount + openClientCount);
  const bellBadge = document.getElementById("notif-bell-badge");
  if (bellBadge) {
    bellBadge.textContent = String(alertTotal);
    bellBadge.classList.toggle("hidden", alertTotal === 0);
  }

  // Floating FABs hidden in Client View or on full AI page
  const fabGroup = document.getElementById("app-fab-group");
  if (fabGroup) fabGroup.classList.toggle("hidden", isClient || activeTab === "ai");

  // Sync mobile bottom nav bar visibility for client preview vs staff
  const consoleTabs = document.getElementById("console-tabs");
  if (consoleTabs) {
    consoleTabs.querySelectorAll(".tab-btn").forEach((btn) => {
      const t = btn.dataset.tab;
      if (isClient) {
        if (t === "home") {
          btn.style.display = "inline-flex";
          btn.querySelector("span").textContent = "Catalog";
          btn.onclick = () => window.switchTab("client_catalog");
          btn.classList.toggle("active", activeTab === "client_catalog");
        } else if (t === "orders") {
          btn.style.display = "inline-flex";
          btn.querySelector("span").textContent = "My Orders";
          btn.onclick = () => window.switchTab("client_orders");
          btn.classList.toggle("active", activeTab === "client_orders");
        } else if (t === "stock") {
          btn.style.display = "inline-flex";
          btn.querySelector("span").textContent = "Staff View";
          btn.onclick = () => window.toggleClientPreview();
          btn.classList.remove("active");
        } else {
          btn.style.display = "none";
        }
      } else {
        btn.style.display = "inline-flex";
        const origNames = { home: "Home", hubs: "Hubs", stock: "Stock", ai: "AI", orders: "Orders" };
        btn.querySelector("span").textContent = origNames[t] || t;
        btn.onclick = () => window.switchTab(t);
        btn.classList.toggle("active", activeTab === t);
      }
    });
  }
}

function renderWorkspaceSelect() {
  const sel = document.getElementById("workspace-select");
  if (!sel || !currentUser) return;
  const activeShared = sharedWorkspaces.filter((w) => w.status === "ACTIVE" && w.ownerUid !== currentUser.uid);
  const opts = [
    `<option value="${escapeHtml(currentUser.uid)}" ${activeWorkspaceUid === currentUser.uid ? "selected" : ""}>My Organization (Owner)</option>`,
    ...activeShared.map((w) => {
      const lbl = `${w.organizationName || w.ownerName || "Partner"} (${w.role})`;
      return `<option value="${escapeHtml(w.ownerUid)}" ${activeWorkspaceUid === w.ownerUid ? "selected" : ""}>${escapeHtml(lbl)}</option>`;
    }),
  ];
  sel.innerHTML = opts.join("");
}

// Firestore Subscription Lifecycle
function clearMembersListListener() {
  if (membersListUnsub) {
    try { membersListUnsub(); } catch {}
    membersListUnsub = null;
  }
}

function clearWorkspaceListeners() {
  clearMembersListListener();
  while (workspaceUnsubs.length) {
    const u = workspaceUnsubs.pop();
    try { u(); } catch {}
  }
}

function clearDirectoryListener() {
  if (directoryUnsub) {
    try { directoryUnsub(); } catch {}
    directoryUnsub = null;
  }
}

function sortMovementsDesc(list) {
  return [...list].sort((a, b) => (b.timestampMillis || 0) - (a.timestampMillis || 0));
}

function handleRevokedFallback() {
  if (!currentUser || activeWorkspaceUid === currentUser.uid) return;
  showToast("Workspace access revoked or removed. Returning to My Organization.");
  window.switchWorkspace(currentUser.uid);
}

function subscribeWorkspace(workspaceUid) {
  if (!db || !currentUser || !workspaceUid) return;
  clearWorkspaceListeners();
  activeWorkspaceUid = workspaceUid;
  localStorage.setItem(`stockchest_workspace_${currentUser.uid}`, workspaceUid);

  const isOwn = workspaceUid === currentUser.uid;
  const emailLower = normalizeEmail(currentUser.email);
  actualRole = isOwn ? "OWNER" : "EMPLOYEE";
  if (!isOwn) previewRole = null;

  workspaceProfile = { organizationName: "", displayName: "" };
  teamMembers = [];
  liveItems = [];
  liveOrders = [];
  liveHubs = [];
  liveBatches = [];
  liveMovements = [];
  liveBackups = [];
  liveVehicles = [];
  hydrateLiveClientOrders();
  selectedWarehouseFilter = "All";
  updateChrome();
  renderCurrentTab();

  const onSnapErr = (err) => {
    console.error("Firestore sync error:", err);
    if (err?.code === "permission-denied" && !isOwn) {
      handleRevokedFallback();
      return;
    }
    showAuthError(`Cloud sync error: ${err?.message || err}`);
  };

  workspaceUnsubs.push(
    onSnapshot(
      doc(db, "users", workspaceUid),
      (snap) => {
        const d = snap.data() || {};
        workspaceProfile = { organizationName: d.organizationName || "", displayName: d.displayName || "" };
        updateChrome();
        if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
      },
      (err) => { if (err?.code === "permission-denied" && !isOwn) handleRevokedFallback(); }
    )
  );

  const syncMembersRosterListener = (allowList) => {
    if (!allowList) {
      clearMembersListListener();
      teamMembers = [];
      return;
    }
    if (membersListUnsub) return;
    membersListUnsub = onSnapshot(
      collection(db, "users", workspaceUid, "members"),
      (snap) => {
        teamMembers = snap.docs.map((ds) => {
          const d = ds.data();
          return {
            email: ds.id,
            displayName: d.displayName || ds.id,
            role: normalizeRole(d.role),
            status: String(d.status || "ACTIVE").toUpperCase(),
            ownerUid: d.ownerUid || workspaceUid,
            ownerName: d.ownerName || "",
            organizationName: d.organizationName || "",
            createdAt: d.createdAt || null,
          };
        });
        if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
      },
      () => {
        teamMembers = [];
      }
    );
  };

  if (!isOwn && emailLower) {
    workspaceUnsubs.push(
      onSnapshot(
        doc(db, "users", workspaceUid, "members", emailLower),
        (snap) => {
          const d = snap.data();
          if (!snap.exists() || !d || String(d.status || "").toUpperCase() !== "ACTIVE") {
            handleRevokedFallback();
            return;
          }
          actualRole = normalizeRole(d.role);
          syncMembersRosterListener(actualRole === "MANAGER" || actualRole === "OWNER");
          updateChrome();
          renderCurrentTab();
          if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
        },
        (err) => { if (err?.code === "permission-denied") handleRevokedFallback(); }
      )
    );
  } else {
    syncMembersRosterListener(true);
  }

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "items"),
      (snap) => {
        liveItems = snap.docs.map((ds) => {
          const d = ds.data();
          return {
            docId: ds.id,
            sku: d.sku || ds.id,
            name: d.name || "Unnamed SKU",
            category: d.category || "General",
            supplier: d.supplier || "Supplier",
            quantity: Number(d.quantity || 0),
            reorderPoint: Math.max(1, Number(d.reorderPoint || 10)),
            reorderQuantity: Math.max(1, Number(d.reorderQuantity || 25)),
            dailyUsageRate: Math.max(0.1, Number(d.dailyUsageRate || 1)),
            leadTimeDays: Math.max(1, Number(d.leadTimeDays || 3)),
            unitCost: Number(d.unitCost || 0),
            sellingPrice: Number(d.sellingPrice || 0),
            reserveQuantity: Number(d.reserveQuantity || 0),
            batchCode: d.batchCode || "",
            expiryDateMillis: d.expiryDateMillis ?? null,
            binLocation: d.binLocation || "",
            warehouseQuantities: d.warehouseQuantities || {},
            warehouseBins: d.warehouseBins || {},
            autoReorderEnabled: d.autoReorderEnabled !== false,
            hsnCode: d.hsnCode || "",
            gstRatePercent: Number(d.gstRatePercent ?? 18),
            updatedAtMillis: d.updatedAt?.toMillis?.() ?? d.createdAt?.toMillis?.() ?? Date.now(),
          };
        });
        aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), false);
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "warehouses"),
      (snap) => {
        liveHubs = snap.docs.map((ds) => {
          const d = ds.data();
          return {
            docId: ds.id,
            name: d.name || ds.id,
            code: d.code || "",
            binsCsv: d.binsCsv || "A1",
            primaryLocation: Boolean(d.primaryLocation),
          };
        });
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "orders"),
      (snap) => {
        liveOrders = snap.docs
          .map((ds) => {
            const d = ds.data();
            return {
              docId: ds.id,
              itemDocId: d.itemDocId || "",
              itemName: d.itemName || "",
              sku: d.sku || "",
              supplier: d.supplier || "",
              orderQuantity: Number(d.orderQuantity || 1),
              estimatedCost: Number(d.estimatedCost || 0),
              status: d.status || "PENDING",
              autoGenerated: Boolean(d.autoGenerated),
              rationale: d.rationale || "",
              createdAtMillis: d.createdAt?.toMillis?.() ?? Date.now(),
            };
          })
          .sort((a, b) => (b.createdAtMillis || 0) - (a.createdAtMillis || 0));
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "movements"),
      (snap) => {
        liveMovements = sortMovementsDesc(
          snap.docs.map((ds) => {
            const d = ds.data();
            return {
              docId: ds.id,
              itemDocId: d.itemDocId || "",
              itemName: d.itemName || "",
              sku: d.sku || "",
              type: d.type || "Adjustment",
              delta: Number(d.delta || 0),
              resultingQuantity: Number(d.resultingQuantity || 0),
              reason: d.reason || "",
              actor: d.actor || "",
              warehouseName: d.warehouseName || "",
              timestampMillis: d.createdAt?.toMillis?.() ?? Date.now(),
            };
          })
        );
        aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), false);
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "batches"),
      (snap) => {
        liveBatches = snap.docs
          .map((ds) => {
            const d = ds.data();
            return {
              docId: ds.id,
              itemDocId: d.itemDocId || "",
              sku: d.sku || "",
              itemName: d.itemName || "",
              code: d.code || "",
              quantity: Number(d.quantity || 0),
              expiryDateMillis: d.expiryDateMillis ?? null,
            };
          })
          .sort((a, b) => (a.expiryDateMillis ?? 9e15) - (b.expiryDateMillis ?? 9e15));
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "vehicles"),
      (snap) => {
        liveVehicles = snap.docs.map((ds) => {
          const d = ds.data();
          return {
            docId: ds.id,
            plate: d.plate || "",
            vehicleType: d.vehicleType || "",
            supplier: d.supplier || "",
            dayOffset: Number(d.dayOffset || 0),
            hour: Number(d.hour ?? 9),
            minute: Number(d.minute ?? 0),
            dock: d.dock || "D1",
            cargoSummary: d.cargoSummary || "",
            cargoPairs: d.cargoPairs || "",
          };
        });
        aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), false);
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  workspaceUnsubs.push(
    onSnapshot(
      collection(db, "users", workspaceUid, "backupSuppliers"),
      (snap) => {
        liveBackups = snap.docs.map((ds) => {
          const d = ds.data();
          return {
            docId: ds.id,
            mainSupplier: d.mainSupplier || "",
            backupName: d.backupName || "",
            leadTimeDays: Number(d.leadTimeDays || 2),
            priceDeltaLabel: d.priceDeltaLabel || "+0%",
          };
        });
        renderCurrentTab();
      },
      onSnapErr
    )
  );

  // Roster subscription is dynamically managed by syncMembersRosterListener above
}

async function ensureOwnProfileDoc(user) {
  if (!db || !user) return;
  const userRef = doc(db, "users", user.uid);
  await setDoc(
    userRef,
    {
      uid: user.uid,
      displayName: (user.displayName || "").slice(0, 120),
      email: (user.email || "").slice(0, 160),
      updatedAt: serverTimestamp(),
    },
    { merge: true }
  );
}

if (firebaseReady && auth) {
  onAuthStateChanged(auth, async (user) => {
    currentUser = user;
    clearDirectoryListener();
    clearWorkspaceListeners();
    showAuthError("");
    if (user) {
      demoActive = false;
      localStorage.removeItem(DEMO_ACTIVE_KEY);
      try {
        await ensureOwnProfileDoc(user);
      } catch (e) {
        console.warn("Profile merge note:", e);
      }
      const emailLower = normalizeEmail(user.email);
      if (emailLower) {
        directoryUnsub = onSnapshot(
          collection(db, "directory", emailLower, "workspaces"),
          (snap) => {
            sharedWorkspaces = snap.docs.map((ds) => {
              const d = ds.data();
              return {
                ownerUid: d.ownerUid || ds.id,
                ownerName: d.ownerName || "",
                organizationName: d.organizationName || "",
                role: normalizeRole(d.role),
                status: String(d.status || "ACTIVE").toUpperCase(),
              };
            });
            if (pendingJoinHint) {
              const invited = sharedWorkspaces.find((w) => w.ownerUid === pendingJoinHint.ownerUid && w.status === "ACTIVE");
              if (invited && activeWorkspaceUid !== invited.ownerUid) {
                const hint = pendingJoinHint;
                pendingJoinHint = null;
                showToast(`Opened invited workspace: ${hint.orgName}`);
                subscribeWorkspace(invited.ownerUid);
                return;
              }
            }
            updateChrome();
            if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
            if (activeTab === "team") renderCurrentTab();
          },
          () => {
            sharedWorkspaces = [];
          }
        );
      }
      const savedWs = (pendingJoinHint && pendingJoinHint.ownerUid) || localStorage.getItem(`stockchest_workspace_${user.uid}`) || user.uid;
      subscribeWorkspace(savedWs);
    } else {
      activeWorkspaceUid = null;
      previewRole = null;
      sharedWorkspaces = [];
      teamMembers = [];
      if (demoActive) {
        hydrateDemo(false);
      } else {
        liveItems = [];
        liveOrders = [];
        liveHubs = [];
        liveBatches = [];
        liveMovements = [];
        liveBackups = [];
        liveVehicles = [];
      }
      updateChrome();
      renderCurrentTab();
    }
  });
} else {
  if (demoActive) hydrateDemo(false);
  updateChrome();
  renderCurrentTab();
}

// Auth & Demo Session Actions
window.handleAuthAction = async () => {
  showAuthError("");
  if (currentUser) {
    try {
      await signOut(auth);
      try { sessionStorage.removeItem(GEMINI_SESSION_KEY); } catch {}
      showToast("Signed out of StockChest.");
    } catch (e) {
      showAuthError(e?.message || "Failed to sign out.");
    }
    return;
  }
  if (!firebaseReady || !auth) {
    showAuthError("Firebase Authentication is not initialized.");
    return;
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  try {
    await signInWithPopup(auth, provider);
    showToast("Signed in with Google.");
  } catch (e) {
    if (e?.code === "auth/unauthorized-domain") {
      showAuthError(
        `Domain (${window.location.hostname || "localhost"}) is not authorized in Firebase Auth. See Firebase Console -> Authentication -> Settings -> Authorized domains.`
      );
    } else if (e?.code !== "auth/popup-closed-by-user") {
      showAuthError(e?.message || "Google Sign-In failed.");
    }
  }
};

window.enterDemoMode = () => {
  if (currentUser) {
    document.getElementById("console")?.scrollIntoView({ behavior: "smooth" });
    return;
  }
  demoActive = true;
  localStorage.setItem(DEMO_ACTIVE_KEY, "1");
  hydrateDemo(false);
  updateChrome();
  renderCurrentTab();
  showToast("Entered interactive Demo Mode (India sample data).");
  document.getElementById("console")?.scrollIntoView({ behavior: "smooth" });
};

window.exitDemoMode = () => {
  demoActive = false;
  localStorage.removeItem(DEMO_ACTIVE_KEY);
  liveItems = [];
  liveOrders = [];
  liveHubs = [];
  liveBatches = [];
  liveMovements = [];
  liveBackups = [];
  liveVehicles = [];
  teamMembers = [];
  updateChrome();
  renderCurrentTab();
  showToast("Exited Demo Mode.");
};

window.confirmResetDemoData = () => {
  if (!isDemoSession()) return;
  hydrateDemo(true);
  window.closeModal("demo-reset-modal");
  updateChrome();
  renderCurrentTab();
  showToast("Demo workspace restored to initial Indian dataset.");
};

window.setDemoRole = (role) => {
  if (!isDemoSession()) return;
  const next = normalizeRole(role, true);
  if (next !== "CLIENT") prevNonClientRole = next;
  demoRole = next;
  if (demoRole === "CLIENT") activeTab = "client_catalog";
  else if (activeTab.startsWith("client_")) activeTab = "home";
  persistDemo();
  updateChrome();
  renderCurrentTab();
  showToast(`Switched Demo perspective to ${rolePermissions(demoRole, true).label}.`);
};

window.switchWorkspace = (uid) => {
  if (!currentUser || !uid || uid === activeWorkspaceUid) return;
  subscribeWorkspace(uid);
  window.closeModal("team-modal");
  showToast("Workspace switched.");
};

window.setOwnerPreviewRole = (role) => {
  if (!currentUser || actualRole !== "OWNER") return;
  const next = role && role !== "OWNER" ? normalizeRole(role, true) : null;
  if (next && next !== "CLIENT") prevNonClientRole = next;
  else if (!next) prevNonClientRole = "OWNER";
  previewRole = next;
  if (previewRole === "CLIENT") activeTab = "client_catalog";
  else if (activeTab.startsWith("client_")) activeTab = "home";
  updateChrome();
  renderCurrentTab();
  showToast(previewRole ? `Previewing ${rolePermissions(previewRole, true).label} mode` : "Returned to Owner view");
};

window.toggleClientPreview = () => {
  if (isWelcomeSession()) return;
  const enteringClient = !isClientPreview();
  if (isDemoSession()) {
    if (enteringClient) {
      if (demoRole !== "CLIENT") prevNonClientRole = demoRole;
      window.setDemoRole("CLIENT");
    } else {
      window.setDemoRole(prevNonClientRole || "OWNER");
    }
    return;
  }
  if (actualRole !== "OWNER") {
    showToast("Client Preview is available for Workspace Owners or inside Demo Mode.");
    return;
  }
  if (enteringClient) {
    if (previewRole && previewRole !== "CLIENT") prevNonClientRole = previewRole;
    else if (!previewRole) prevNonClientRole = "OWNER";
    window.setOwnerPreviewRole("CLIENT");
  } else {
    window.setOwnerPreviewRole(prevNonClientRole === "OWNER" ? null : prevNonClientRole);
  }
};

window.toggleSidebarCollapse = () => {
  sidebarCollapsed = !sidebarCollapsed;
  document.body.classList.toggle("sidebar-collapsed", sidebarCollapsed);
  localStorage.setItem("stockchest_sidebar_collapsed", sidebarCollapsed ? "1" : "0");
};

window.toggleAppDrawer = () => {
  document.body.classList.toggle("drawer-open");
};

window.closeAppDrawer = () => {
  document.body.classList.remove("drawer-open");
};

window.handleSessionExitAction = () => {
  window.closeAppDrawer();
  if (isDemoSession()) window.exitDemoMode();
  else window.handleAuthAction();
};

window.handleGlobalSearch = (val) => {
  if (isClientPreview()) {
    clientSearch = val;
    if (activeTab !== "client_catalog") window.switchTab("client_catalog");
    else renderCurrentTab();
  } else {
    stockSearch = val;
    if (activeTab !== "stock") window.switchTab("stock");
    else window.setStockSearch(val);
  }
};

window.toggleNotifPopover = (force = null) => {
  const pop = document.getElementById("notif-popover");
  if (!pop) return;
  notifPopoverOpen = force !== null ? Boolean(force) : !notifPopoverOpen;
  if (!notifPopoverOpen) {
    pop.classList.remove("open");
    return;
  }
  const rows = [];
  if (isClientPreview()) {
    clientOrders.filter((o) => Number(o.statusStep || 0) < 3).forEach((o) => {
      rows.push(`<div class="row-card" style="padding:9px 11px;cursor:pointer;" onclick="window.toggleNotifPopover(false);window.switchTab('client_orders')"><strong>Order #${escapeHtml(o.docId.slice(-4).toUpperCase())}</strong><div class="small muted">${["Placed", "Packed", "Out for delivery", "Delivered"][o.statusStep || 0]} &middot; ${escapeHtml(formatInr(o.totalAmount))}</div></div>`);
    });
  } else {
    liveOrders.filter((o) => o.status === "PENDING").slice(0, 4).forEach((o) => {
      rows.push(`<div class="row-card" style="padding:9px 11px;cursor:pointer;" onclick="window.toggleNotifPopover(false);window.navigateShell('orders:pos')"><strong>Pending PO: ${escapeHtml(o.sku)}</strong><div class="small muted">${o.orderQuantity}u &middot; ${escapeHtml(formatInr(o.estimatedCost))}</div></div>`);
    });
    liveBatches.filter((b) => {
      const d = daysUntilExpiry(b.expiryDateMillis);
      return d !== null && d <= 10;
    }).slice(0, 3).forEach((b) => {
      rows.push(`<div class="row-card" style="padding:9px 11px;cursor:pointer;" onclick="window.toggleNotifPopover(false);window.navigateShell('hubs')"><strong>Expiring Batch: ${escapeHtml(b.code)}</strong><div class="small muted">${escapeHtml(b.sku)} &middot; ${daysUntilExpiry(b.expiryDateMillis)}d left</div></div>`);
    });
    clientOrders.filter((o) => Number(o.statusStep || 0) < 3).slice(0, 3).forEach((o) => {
      rows.push(`<div class="row-card" style="padding:9px 11px;cursor:pointer;" onclick="window.toggleNotifPopover(false);window.navigateShell('orders:pos')"><strong>Client Order #${escapeHtml(o.docId.slice(-4).toUpperCase())}</strong><div class="small muted">${escapeHtml(o.customerName)} &middot; ${escapeHtml(formatInr(o.totalAmount))}</div></div>`);
    });
  }
  pop.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <strong style="font-size:0.86rem;">Action Alerts</strong>
      <button class="btn btn-secondary btn-xs" type="button" onclick="window.toggleNotifPopover(false)">Close</button>
    </div>
    ${rows.join("") || `<div class="small muted">All caught up — no urgent pending alerts.</div>`}`;
  pop.classList.add("open");
};

window.navigateShell = (target) => {
  window.closeAppDrawer();
  window.toggleNotifPopover(false);
  if (target.startsWith("orders:")) {
    activeTab = "orders";
    activeOpsSubTab = target.split(":")[1] || "pos";
  } else {
    activeTab = target;
  }
  renderAppShellChrome();
  renderCurrentTab();
};

window.switchTab = (tab) => {
  window.closeAppDrawer();
  activeTab = tab;
  renderAppShellChrome();
  renderCurrentTab();
};

window.switchOpsSubTab = (sub) => {
  activeOpsSubTab = sub;
  renderAppShellChrome();
  renderCurrentTab();
};

// Permission Guard Helpers
function requirePerm(permKey, actionName) {
  if (isWelcomeSession()) {
    showToast("Enter Demo Mode or sign in with Google first.");
    return false;
  }
  const perms = getEffectivePerms();
  if (!perms[permKey]) {
    showToast(`Permission denied: ${actionName} requires ${permKey === "canDeleteRecords" || permKey === "canManageTeam" || permKey === "canRestoreBackup" ? "Owner" : "Manager or Owner"} role.`);
    return false;
  }
  return true;
}

function liveDocTarget(subcol, id) {
  return doc(db, "users", activeWorkspaceUid, subcol, id);
}

// =====================================================================
// INVENTORY & STOCK OPERATIONS (1:1 PARITY WITH InventoryRepository.kt)
// =====================================================================

window.openAddSkuModal = (prefillSku = "") => {
  if (!requirePerm("canManageCatalog", "adding SKUs")) return;
  editingSkuDocId = null;
  document.getElementById("sku-modal-title").textContent = "Add Inventory SKU";
  document.getElementById("sku-delete-btn").classList.add("hidden");
  document.getElementById("sku-code").value = prefillSku || "";
  document.getElementById("sku-name").value = "";
  document.getElementById("sku-category").value = "General";
  document.getElementById("sku-supplier").value = "";
  const defaultWh = selectedWarehouseFilter !== "All"
    ? selectedWarehouseFilter
    : (liveHubs[0]?.name || "Mumbai Central Warehouse");
  document.getElementById("sku-warehouse").value = defaultWh;
  document.getElementById("sku-bin").value = "A1";
  document.getElementById("sku-qty").value = "25";
  document.getElementById("sku-min").value = "10";
  document.getElementById("sku-order-qty").value = "25";
  document.getElementById("sku-rate").value = "2.0";
  document.getElementById("sku-lead").value = "3";
  document.getElementById("sku-reserve").value = "0";
  document.getElementById("sku-cost").value = "250";
  document.getElementById("sku-price").value = "399";
  document.getElementById("sku-hsn").value = "";
  document.getElementById("sku-gst").value = "18";
  document.getElementById("sku-batch").value = "";
  document.getElementById("sku-exp-days").value = "";
  const expDateEl = document.getElementById("sku-exp-date");
  if (expDateEl) expDateEl.value = "";
  const aiNoteEl = document.getElementById("sku-ai-note");
  if (aiNoteEl) { aiNoteEl.classList.add("hidden"); aiNoteEl.textContent = ""; }
  document.getElementById("sku-auto-reorder").checked = true;
  renderSkuModalHelperChips(null);
  window.openModal("sku-modal");
};

window.aiAutoFillSkuFields = () => {
  const name = (document.getElementById("sku-name")?.value || "").trim();
  const category = (document.getElementById("sku-category")?.value || "").trim();
  const cost = Number(document.getElementById("sku-cost")?.value || 0);
  const rate = Number(document.getElementById("sku-rate")?.value || 2);
  const lead = Number(document.getElementById("sku-lead")?.value || 3);
  if (!name && !category) {
    showToast("Enter an item name first so AI can classify HSN, GST & reorder buffer.");
    return;
  }
  const pred = classifyIndianSkuWithAi({ name, category, unitCost: cost, dailyUsageRate: rate, leadTimeDays: lead });
  document.getElementById("sku-category").value = pred.category;
  document.getElementById("sku-hsn").value = pred.hsnCode;
  document.getElementById("sku-gst").value = String(pred.gstRatePercent);
  if (cost > 0) document.getElementById("sku-price").value = String(pred.suggestedSellingPrice);
  document.getElementById("sku-min").value = String(pred.suggestedReorderPoint);
  document.getElementById("sku-order-qty").value = String(pred.suggestedReorderQty);
  const noteEl = document.getElementById("sku-ai-note");
  if (noteEl) {
    noteEl.textContent = `${pred.confidenceNote} Suggested MRP ${formatInr(pred.suggestedSellingPrice)} (${pred.suggestedMarginPct}% margin) · Reorder @ ${pred.suggestedReorderPoint}u (+${pred.suggestedReorderQty}u).`;
    noteEl.classList.remove("hidden");
  }
  showToast(`AI classified HSN ${pred.hsnCode} (${pred.gstRatePercent}% GST).`);
};

window.syncSkuExpiryFromDays = () => {
  const daysEl = document.getElementById("sku-exp-days");
  const dateEl = document.getElementById("sku-exp-date");
  if (!daysEl || !dateEl) return;
  dateEl.value = expiryDaysToDateInput(daysEl.value.trim());
};

window.syncSkuExpiryFromDate = () => {
  const daysEl = document.getElementById("sku-exp-days");
  const dateEl = document.getElementById("sku-exp-date");
  if (!daysEl || !dateEl) return;
  const d = dateInputToExpiryDays(dateEl.value);
  daysEl.value = d === "" ? "" : String(Math.max(0, d));
};

window.openEditSkuModal = (docId) => {
  if (!requirePerm("canManageCatalog", "editing SKUs")) return;
  const item = liveItems.find((i) => i.docId === docId);
  if (!item) return;
  editingSkuDocId = docId;
  document.getElementById("sku-modal-title").textContent = `Edit ${item.sku}`;
  const delBtn = document.getElementById("sku-delete-btn");
  delBtn.classList.toggle("hidden", !getEffectivePerms().canDeleteRecords);
  const aiNoteEl = document.getElementById("sku-ai-note");
  if (aiNoteEl) { aiNoteEl.classList.add("hidden"); aiNoteEl.textContent = ""; }

  document.getElementById("sku-code").value = item.sku;
  document.getElementById("sku-name").value = item.name;
  document.getElementById("sku-category").value = item.category;
  document.getElementById("sku-supplier").value = item.supplier;
  const wh = Object.keys(item.warehouseQuantities || {})[0] || liveHubs[0]?.name || "Mumbai Central Warehouse";
  document.getElementById("sku-warehouse").value = wh;
  document.getElementById("sku-bin").value = binForWarehouse(item, wh);
  document.getElementById("sku-qty").value = String(item.quantity);
  document.getElementById("sku-min").value = String(item.reorderPoint);
  document.getElementById("sku-order-qty").value = String(item.reorderQuantity);
  document.getElementById("sku-rate").value = String(item.dailyUsageRate);
  document.getElementById("sku-lead").value = String(item.leadTimeDays);
  document.getElementById("sku-reserve").value = String(item.reserveQuantity || 0);
  document.getElementById("sku-cost").value = String(item.unitCost);
  document.getElementById("sku-price").value = String(item.sellingPrice);
  document.getElementById("sku-hsn").value = item.hsnCode || "";
  document.getElementById("sku-gst").value = String(item.gstRatePercent ?? 18);
  document.getElementById("sku-batch").value = item.batchCode || "";
  const exp = daysUntilExpiry(item.expiryDateMillis);
  document.getElementById("sku-exp-days").value = exp !== null && exp >= 0 ? String(exp) : "";
  const expDateEl = document.getElementById("sku-exp-date");
  if (expDateEl) expDateEl.value = exp !== null && exp >= 0 ? expiryDaysToDateInput(exp) : "";
  document.getElementById("sku-auto-reorder").checked = item.autoReorderEnabled !== false;
  renderSkuModalHelperChips(item);
  window.openModal("sku-modal");
};

function renderSkuModalHelperChips(existing) {
  const hubBox = document.getElementById("sku-hub-chips");
  if (hubBox) {
    hubBox.innerHTML = liveHubs
      .map((h) => {
        const defaultBin = (existing && existing.warehouseBins?.[h.name]) || parsedBins(h.binsCsv)[0] || "A1";
        return `<button type="button" class="chip" onclick="window.selectSkuModalHub(${jsAttr(h.name)},${jsAttr(defaultBin)})">${escapeHtml(h.name)}</button>`;
      })
      .join("");
  }
  window.refreshSkuBinChips();
}

window.selectSkuModalHub = (whName, defaultBin) => {
  const whIn = document.getElementById("sku-warehouse");
  const binIn = document.getElementById("sku-bin");
  if (whIn) whIn.value = whName;
  if (binIn) binIn.value = defaultBin || "A1";
  window.refreshSkuBinChips();
};

window.refreshSkuBinChips = () => {
  const binBox = document.getElementById("sku-bin-chips");
  if (!binBox) return;
  const activeWhName = (document.getElementById("sku-warehouse")?.value || "").trim().toLowerCase();
  const matchedHub = liveHubs.find((h) => h.name.toLowerCase() === activeWhName);
  const bins = parsedBins(matchedHub?.binsCsv || "A1, A2, B1, C1");
  binBox.innerHTML = bins
    .map((b) => `<button type="button" class="chip" onclick="document.getElementById('sku-bin').value=${jsAttr(b)}">Bin ${escapeHtml(b)}</button>`)
    .join("");
};

window.saveSkuFromModal = async () => {
  if (!requirePerm("canManageCatalog", "saving SKUs")) return;
  const sku = (document.getElementById("sku-code").value || "").trim().toUpperCase().slice(0, 64);
  const name = (document.getElementById("sku-name").value || "").trim().slice(0, 140);
  const category = (document.getElementById("sku-category").value || "General").trim().slice(0, 64) || "General";
  const supplier = (document.getElementById("sku-supplier").value || "").trim().slice(0, 100);
  const warehouseName = (document.getElementById("sku-warehouse").value || "Mumbai Central Warehouse").trim().slice(0, 100);
  const bin = (document.getElementById("sku-bin").value || "A1").trim().toUpperCase().slice(0, 64);
  const quantity = Math.max(0, Math.trunc(Number(document.getElementById("sku-qty").value || 0)));
  const reorderPoint = Math.max(1, Math.trunc(Number(document.getElementById("sku-min").value || 10)));
  const reorderQuantity = Math.max(1, Math.trunc(Number(document.getElementById("sku-order-qty").value || 25)));
  const dailyUsageRate = Math.max(0.1, Number(document.getElementById("sku-rate").value || 1));
  const leadTimeDays = Math.max(1, Math.trunc(Number(document.getElementById("sku-lead").value || 3)));
  const reserveQuantity = Math.max(0, Math.trunc(Number(document.getElementById("sku-reserve").value || 0)));
  const unitCost = Math.max(0, Number(document.getElementById("sku-cost").value || 0));
  const sellingPrice = Math.max(unitCost, Number(document.getElementById("sku-price").value || unitCost * 1.35));
  const hsnCode = (document.getElementById("sku-hsn").value || "").trim().toUpperCase().slice(0, 24);
  const gstRaw = Math.trunc(Number(document.getElementById("sku-gst").value ?? 18));
  const gstRatePercent = [0, 5, 12, 18, 28].includes(gstRaw) ? gstRaw : 18;
  const batchCode = (document.getElementById("sku-batch").value || "").trim().slice(0, 64);
  const expRaw = document.getElementById("sku-exp-days").value.trim();
  const expiryDateMillis = expRaw !== "" ? Date.now() + Math.max(0, Math.trunc(Number(expRaw))) * DAY_MS : null;
  const autoReorderEnabled = document.getElementById("sku-auto-reorder").checked;

  if (!sku || !name || !supplier) {
    showToast("SKU, Name, and Supplier are required.");
    return;
  }

  const existing = editingSkuDocId ? liveItems.find((i) => i.docId === editingSkuDocId) : null;
  const whMap = { ...(existing?.warehouseQuantities || {}) };
  if (warehouseName) {
    if (!existing) {
      whMap[warehouseName] = quantity;
    } else {
      const otherSum = Object.entries(whMap)
        .filter(([k]) => k !== warehouseName)
        .reduce((s, [, v]) => s + Number(v || 0), 0);
      whMap[warehouseName] = Math.max(0, quantity - otherSum);
    }
  }
  const binMap = { ...(existing?.warehouseBins || {}) };
  if (warehouseName && bin) binMap[warehouseName] = bin;

  const docId = existing ? existing.docId : `item_${sku.toLowerCase().replace(/[^a-z0-9]/g, "_")}_${Date.now().toString(36)}`;

  if (isDemoSession()) {
    const newItem = {
      docId,
      sku,
      name,
      category,
      supplier,
      quantity,
      reorderPoint,
      reorderQuantity,
      dailyUsageRate,
      leadTimeDays,
      unitCost,
      sellingPrice,
      reserveQuantity,
      batchCode: batchCode || `B-${sku.slice(0, 4)}`,
      expiryDateMillis,
      binLocation: bin,
      warehouseQuantities: whMap,
      warehouseBins: binMap,
      autoReorderEnabled,
      hsnCode,
      gstRatePercent,
      updatedAtMillis: Date.now(),
    };
    if (existing) {
      liveItems = liveItems.map((i) => (i.docId === existing.docId ? newItem : i));
    } else {
      liveItems = [newItem, ...liveItems];
      liveMovements = sortMovementsDesc([
        {
          docId: `mov_${Date.now()}`,
          itemDocId: docId,
          itemName: name,
          sku,
          type: "Receive",
          delta: quantity,
          resultingQuantity: quantity,
          reason: "Initial SKU registration",
          actor: getActorName(),
          warehouseName,
          timestampMillis: Date.now(),
        },
        ...liveMovements,
      ]);
      if (batchCode || expiryDateMillis != null) {
        liveBatches = [
          {
            docId: `bat_${Date.now()}`,
            itemDocId: docId,
            sku,
            itemName: name,
            code: batchCode || `LOT-${sku.slice(0, 4)}`,
            quantity,
            expiryDateMillis,
          },
          ...liveBatches,
        ];
      }
    }
    persistDemo();
    window.closeModal("sku-modal");
    renderCurrentTab();
    showToast(`${existing ? "Updated" : "Added"} ${sku} (Demo).`);
    return;
  }

  try {
    const payload = {
      sku,
      name,
      category,
      supplier,
      quantity,
      reorderPoint,
      reorderQuantity,
      dailyUsageRate,
      leadTimeDays,
      unitCost,
      sellingPrice,
      reserveQuantity,
      batchCode: batchCode || "",
      expiryDateMillis,
      binLocation: bin,
      warehouseQuantities: whMap,
      warehouseBins: binMap,
      autoReorderEnabled,
      hsnCode,
      gstRatePercent,
      updatedAt: serverTimestamp(),
    };
    if (existing) {
      await updateDoc(liveDocTarget("items", existing.docId), payload);
    } else {
      const ref = await addDoc(collection(db, "users", activeWorkspaceUid, "items"), {
        ...payload,
        createdAt: serverTimestamp(),
      });
      await addDoc(collection(db, "users", activeWorkspaceUid, "movements"), {
        itemDocId: ref.id,
        itemName: name,
        sku,
        type: "Receive",
        delta: quantity,
        resultingQuantity: quantity,
        reason: "Initial SKU registration",
        actor: getActorName(),
        warehouseName,
        createdAt: serverTimestamp(),
      });
      if (batchCode || expiryDateMillis != null) {
        await addDoc(collection(db, "users", activeWorkspaceUid, "batches"), {
          itemDocId: ref.id,
          sku,
          itemName: name,
          code: (batchCode || `LOT-${sku.slice(0, 4)}`).slice(0, 64),
          quantity,
          expiryDateMillis,
          createdAt: serverTimestamp(),
        });
      }
    }
    window.closeModal("sku-modal");
    showToast(`${existing ? "Updated" : "Created"} ${sku}.`);
  } catch (e) {
    showToast(`Save failed: ${e?.message || e}`);
  }
};

window.deleteSkuFromModal = async () => {
  if (!requirePerm("canDeleteRecords", "deleting SKUs") || !editingSkuDocId) return;
  const item = liveItems.find((i) => i.docId === editingSkuDocId);
  if (!item) return;
  if (isDemoSession()) {
    liveItems = liveItems.filter((i) => i.docId !== item.docId);
    persistDemo();
    window.closeModal("sku-modal");
    renderCurrentTab();
    showToast(`Deleted ${item.sku} (Demo).`);
    return;
  }
  try {
    await deleteDoc(liveDocTarget("items", item.docId));
    window.closeModal("sku-modal");
    showToast(`Deleted ${item.sku}.`);
  } catch (e) {
    showToast(`Delete failed: ${e?.message || e}`);
  }
};

// Adjust Modal & Stock Transactions (Employee-safe keys!)
window.openAdjustModal = (docId) => {
  if (!requirePerm("canAdjustStock", "adjusting stock")) return;
  const item = liveItems.find((i) => i.docId === docId);
  if (!item) return;
  adjustingSkuDocId = docId;
  adjustSelectedType = "Sale";
  const whKeys = Object.keys(item.warehouseQuantities || {});
  adjustSelectedWh =
    (selectedWarehouseFilter !== "All" && whKeys.includes(selectedWarehouseFilter)
      ? selectedWarehouseFilter
      : whKeys[0]) || "";
  document.getElementById("adjust-modal-title").textContent = item.name;
  document.getElementById("adjust-modal-sub").textContent =
    `${item.sku} · Floor: ${item.quantity} · Reserve: ${item.reserveQuantity || 0} · HSN ${item.hsnCode || "-"}`;
  document.getElementById("adjust-units").value = "5";
  document.getElementById("adjust-reason").value = "Retail / warehouse dispatch";
  renderAdjustModalControls(item);
  window.openModal("adjust-modal");
};

function renderAdjustModalControls(item) {
  const perms = getEffectivePerms();
  const whKeys = Object.keys(item.warehouseQuantities || {});
  const whBox = document.getElementById("adjust-wh-chips");
  whBox.innerHTML = whKeys.length
    ? whKeys
        .map((w) => {
          const qty = item.warehouseQuantities[w] || 0;
          const b = binForWarehouse(item, w);
          const lbl = b ? `${w} (${b}): ${qty}` : `${w}: ${qty}`;
          return `<button type="button" class="chip ${adjustSelectedWh === w ? "active" : ""}" onclick="window.selectAdjustWh(${jsAttr(w)})">${escapeHtml(lbl)}</button>`;
        })
        .join("")
    : `<span class="small muted">Default floor stock</span>`;

  const types = ["Sale", "Receive", "Return", "Damaged", "Lost", "Discrepancy"];
  document.getElementById("adjust-type-chips").innerHTML = types
    .map((t) => `<button type="button" class="chip ${adjustSelectedType === t ? "active" : ""}" onclick="window.selectAdjustType(${jsAttr(t)})">${escapeHtml(t)}</button>`)
    .join("");

  document.getElementById("adjust-units-label").textContent =
    adjustSelectedType === "Discrepancy" ? "Counted Physical Units" : "Units";

  const extra = document.getElementById("adjust-extra-actions");
  const extraBtns = [];
  if (perms.canManageWarehousesAndOps && (item.reserveQuantity || 0) > 0) {
    extraBtns.push(`<button type="button" class="btn btn-secondary btn-xs" onclick="window.releaseReserve(${jsAttr(item.docId)});window.closeModal('adjust-modal')">Release ${item.reserveQuantity} Reserve</button>`);
  }
  if (perms.canManageWarehousesAndOps && item.quantity >= 10) {
    extraBtns.push(`<button type="button" class="btn btn-secondary btn-xs" onclick="window.holdTenReserve(${jsAttr(item.docId)});window.closeModal('adjust-modal')">Hold 10 Reserve</button>`);
  }
  if (perms.canManageCatalog) {
    extraBtns.push(`<button type="button" class="btn btn-secondary btn-xs" onclick="window.closeModal('adjust-modal');window.openEditSkuModal(${jsAttr(item.docId)})">Edit SKU</button>`);
  }
  extraBtns.push(`<button type="button" class="btn btn-primary btn-xs" onclick="window.createManualPo(${jsAttr(item.docId)});window.closeModal('adjust-modal')">${perms.canApproveOrders ? `Order +${item.reorderQuantity}` : `Request PO +${item.reorderQuantity}`}</button>`);
  extra.innerHTML = extraBtns.join("");
  window.updateAdjustPreview();
}

window.selectAdjustWh = (w) => {
  adjustSelectedWh = w;
  const item = liveItems.find((i) => i.docId === adjustingSkuDocId);
  if (item) renderAdjustModalControls(item);
};

window.selectAdjustType = (t) => {
  adjustSelectedType = t;
  const item = liveItems.find((i) => i.docId === adjustingSkuDocId);
  const reasons = {
    Sale: "Retail / warehouse dispatch",
    Receive: "Supplier delivery intake",
    Return: "Customer return",
    Damaged: "Damaged during handling",
    Lost: "Missing during bin check",
    Discrepancy: "Physical stocktake count",
  };
  document.getElementById("adjust-reason").value = reasons[t] || "Stock adjustment";
  if (t === "Discrepancy" && item) document.getElementById("adjust-units").value = String(item.quantity);
  if (item) renderAdjustModalControls(item);
};

window.updateAdjustPreview = () => {
  const item = liveItems.find((i) => i.docId === adjustingSkuDocId);
  if (!item) return;
  const rawAmt = Math.max(0, Math.trunc(Number(document.getElementById("adjust-units").value || 0)));
  const outbound = ["Sale", "Damaged", "Lost"].includes(adjustSelectedType);
  const projected =
    adjustSelectedType === "Discrepancy"
      ? rawAmt
      : outbound
        ? item.quantity - rawAmt
        : item.quantity + rawAmt;

  const line = document.getElementById("adjust-preview-line");
  const btn = document.getElementById("adjust-confirm-btn");
  const valid = (adjustSelectedType === "Discrepancy" || rawAmt > 0) && projected >= 0;
  btn.disabled = !valid;

  if (projected < 0) {
    line.style.color = "var(--danger)";
    line.textContent = `Blocked: cannot go below 0 (available: ${item.quantity})`;
  } else if (item.autoReorderEnabled && projected <= item.reorderPoint) {
    line.style.color = "var(--amber)";
    line.textContent = `New Stock: ${projected} units (triggers auto-reorder)`;
  } else {
    line.style.color = "var(--mint)";
    line.textContent = `New Stock: ${projected} units`;
  }
};

window.confirmAdjustModal = async () => {
  if (!adjustingSkuDocId) return;
  const units = Math.max(0, Math.trunc(Number(document.getElementById("adjust-units").value || 0)));
  const reason = (document.getElementById("adjust-reason").value || "").trim().slice(0, 240);
  const ok = await executeTransaction(adjustingSkuDocId, adjustSelectedType, units, reason, adjustSelectedWh);
  if (ok) window.closeModal("adjust-modal");
};

window.quickAdjust = async (docId, delta) => {
  const item = liveItems.find((i) => i.docId === docId);
  if (!item) return;
  const wh =
    selectedWarehouseFilter !== "All" && item.warehouseQuantities?.[selectedWarehouseFilter] != null
      ? selectedWarehouseFilter
      : Object.keys(item.warehouseQuantities || {})[0] || "";
  const type = delta >= 0 ? "Receive" : "Sale";
  await executeTransaction(docId, type, Math.abs(delta), `Quick ${delta >= 0 ? "+1 intake" : "-1 sale"}`, wh);
};

async function executeTransaction(docId, type, units, reason, warehouseName = "") {
  if (!requirePerm("canAdjustStock", "recording stock movements")) return false;
  const item = liveItems.find((i) => i.docId === docId);
  if (!item) return false;

  const outbound = ["Sale", "Damaged", "Lost"].includes(type);
  const delta =
    type === "Discrepancy"
      ? units - item.quantity
      : outbound
        ? -units
        : units;

  if (delta === 0 && type !== "Discrepancy") {
    showToast("Enter a positive quantity.");
    return false;
  }

  const nextQty = item.quantity + delta;
  if (nextQty < 0) {
    showToast(`Blocked: cannot go below 0 (${item.quantity} available).`);
    return false;
  }

  const updatedWhMap = allocateQuantityDelta(item.warehouseQuantities, warehouseName, delta);
  const whUsed = warehouseName || Object.keys(updatedWhMap)[0] || "";

  // Auto-reorder check if stock dropped <= reorderPoint
  const hasOpenPo = liveOrders.some(
    (o) => o.itemDocId === item.docId && ["PENDING", "APPROVED", "SENT"].includes(o.status)
  );
  const triggerAutoPo = item.autoReorderEnabled && nextQty <= item.reorderPoint && !hasOpenPo;
  const poQty = Math.max(1, item.reorderQuantity || 25);
  const poCost = poQty * Number(item.unitCost || 0);

  if (isDemoSession()) {
    liveItems = liveItems.map((i) =>
      i.docId === item.docId
        ? { ...i, quantity: nextQty, warehouseQuantities: updatedWhMap, updatedAtMillis: Date.now() }
        : i
    );
    liveMovements = sortMovementsDesc([
      {
        docId: `mov_${Date.now()}_${Math.random().toString(36).slice(2, 5)}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        type,
        delta,
        resultingQuantity: nextQty,
        reason: reason || type,
        actor: getActorName(),
        warehouseName: whUsed,
        timestampMillis: Date.now(),
      },
      ...liveMovements,
    ]);
    if (triggerAutoPo) {
      liveOrders = [
        {
          docId: `po_auto_${Date.now()}`,
          itemDocId: item.docId,
          itemName: item.name,
          sku: item.sku,
          supplier: item.supplier,
          orderQuantity: poQty,
          estimatedCost: poCost,
          status: "PENDING",
          autoGenerated: true,
          rationale: `Auto-triggered: ${item.sku} hit ${nextQty} (reorder point ${item.reorderPoint}).`,
          createdAtMillis: Date.now(),
        },
        ...liveOrders,
      ];
    }
    persistDemo();
    renderCurrentTab();
    showToast(`${item.sku}: ${delta >= 0 ? `+${delta}` : delta} -> ${nextQty}u${triggerAutoPo ? " (+ Auto PO queued)" : ""}`);
    return true;
  }

  try {
    // CRITICAL RULE COMPLIANCE: Employees update ONLY quantity, warehouseQuantities, updatedAt
    const batch = writeBatch(db);
    batch.update(liveDocTarget("items", item.docId), {
      quantity: nextQty,
      warehouseQuantities: updatedWhMap,
      updatedAt: serverTimestamp(),
    });
    const movRef = doc(collection(db, "users", activeWorkspaceUid, "movements"));
    batch.set(movRef, {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      type,
      delta,
      resultingQuantity: nextQty,
      reason: (reason || type).slice(0, 240),
      actor: getActorName().slice(0, 100),
      warehouseName: whUsed.slice(0, 100),
      createdAt: serverTimestamp(),
    });
    if (triggerAutoPo) {
      const poRef = doc(collection(db, "users", activeWorkspaceUid, "orders"));
      batch.set(poRef, {
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        supplier: item.supplier,
        orderQuantity: poQty,
        estimatedCost: poCost,
        status: "PENDING",
        autoGenerated: true,
        rationale: `Auto-triggered: ${item.sku} hit ${nextQty} (reorder point ${item.reorderPoint}).`,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
    showToast(`${item.sku}: ${nextQty} units synced.${triggerAutoPo ? " Auto PO queued!" : ""}`);
    return true;
  } catch (e) {
    showToast(`Sync failed: ${e?.message || e}`);
    return false;
  }
}

window.releaseReserve = async (docId) => {
  if (!requirePerm("canManageWarehousesAndOps", "releasing safety reserve")) return;
  const item = liveItems.find((i) => i.docId === docId);
  if (!item || (item.reserveQuantity || 0) <= 0) return;
  const released = item.reserveQuantity;
  const nextQty = item.quantity + released;
  const wh = Object.keys(item.warehouseQuantities || {})[0] || "";
  const whMap = allocateQuantityDelta(item.warehouseQuantities, wh, released);

  if (isDemoSession()) {
    liveItems = liveItems.map((i) =>
      i.docId === item.docId ? { ...i, quantity: nextQty, reserveQuantity: 0, warehouseQuantities: whMap, updatedAtMillis: Date.now() } : i
    );
    liveMovements = sortMovementsDesc([
      {
        docId: `mov_${Date.now()}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        type: "Receive",
        delta: released,
        resultingQuantity: nextQty,
        reason: "Released safety reserve to floor stock",
        actor: getActorName(),
        warehouseName: wh,
        timestampMillis: Date.now(),
      },
      ...liveMovements,
    ]);
    persistDemo();
    renderCurrentTab();
    showToast(`Released ${released} reserve units for ${item.sku}.`);
    return;
  }

  try {
    const batch = writeBatch(db);
    batch.update(liveDocTarget("items", item.docId), {
      quantity: nextQty,
      reserveQuantity: 0,
      warehouseQuantities: whMap,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(db, "users", activeWorkspaceUid, "movements")), {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      type: "Receive",
      delta: released,
      resultingQuantity: nextQty,
      reason: "Released safety reserve to floor stock",
      actor: getActorName().slice(0, 100),
      warehouseName: wh.slice(0, 100),
      createdAt: serverTimestamp(),
    });
    await batch.commit();
    showToast(`Released ${released} reserve units.`);
  } catch (e) {
    showToast(`Failed: ${e?.message || e}`);
  }
};

window.holdTenReserve = async (docId) => {
  if (!requirePerm("canManageWarehousesAndOps", "holding safety reserve")) return;
  const item = liveItems.find((i) => i.docId === docId);
  if (!item || item.quantity < 10) {
    showToast("Need at least 10 floor units to hold in reserve.");
    return;
  }
  const nextQty = item.quantity - 10;
  const nextRsv = (item.reserveQuantity || 0) + 10;
  const wh = Object.keys(item.warehouseQuantities || {})[0] || "";
  const whMap = allocateQuantityDelta(item.warehouseQuantities, wh, -10);

  if (isDemoSession()) {
    liveItems = liveItems.map((i) =>
      i.docId === item.docId ? { ...i, quantity: nextQty, reserveQuantity: nextRsv, warehouseQuantities: whMap, updatedAtMillis: Date.now() } : i
    );
    liveMovements = sortMovementsDesc([
      {
        docId: `mov_${Date.now()}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        type: "Reserve",
        delta: -10,
        resultingQuantity: nextQty,
        reason: "Moved 10u into safety reserve vault",
        actor: getActorName(),
        warehouseName: wh,
        timestampMillis: Date.now(),
      },
      ...liveMovements,
    ]);
    persistDemo();
    renderCurrentTab();
    showToast(`Held 10 units of ${item.sku} in reserve.`);
    return;
  }

  try {
    const batch = writeBatch(db);
    batch.update(liveDocTarget("items", item.docId), {
      quantity: nextQty,
      reserveQuantity: nextRsv,
      warehouseQuantities: whMap,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(db, "users", activeWorkspaceUid, "movements")), {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      type: "Reserve",
      delta: -10,
      resultingQuantity: nextQty,
      reason: "Moved 10u into safety reserve vault",
      actor: getActorName().slice(0, 100),
      warehouseName: wh.slice(0, 100),
      createdAt: serverTimestamp(),
    });
    await batch.commit();
    showToast(`Held 10 units in reserve.`);
  } catch (e) {
    showToast(`Failed: ${e?.message || e}`);
  }
};

// =====================================================================
// WAREHOUSES, TRANSFERS & FIFO BATCHES
// =====================================================================

window.toggleHubPanel = (key) => {
  expandedHubSection = expandedHubSection === key ? "" : key;
  renderCurrentTab();
};

window.toggleHubExpand = (hubId) => {
  if (expandedHubIds.has(hubId)) expandedHubIds.delete(hubId);
  else expandedHubIds.add(hubId);
  renderCurrentTab();
};

window.filterStockByHub = (hubName) => {
  selectedWarehouseFilter = hubName;
  window.switchTab("stock");
};

window.applyHubPreset = (code) => {
  const preset = INDIAN_HUB_PRESETS.find((p) => p.code === code);
  if (!preset) return;
  document.getElementById("wh-name-in").value = preset.name;
  document.getElementById("wh-code-in").value = preset.code;
  document.getElementById("wh-bins-in").value = preset.binsCsv;
};

window.createWarehouse = async () => {
  if (!requirePerm("canManageWarehousesAndOps", "adding warehouses")) return;
  const name = (document.getElementById("wh-name-in")?.value || "").trim().slice(0, 100);
  const code = (document.getElementById("wh-code-in")?.value || "").trim().toUpperCase().slice(0, 24);
  const binsCsv = (document.getElementById("wh-bins-in")?.value || "A1, A2, B1").trim().slice(0, 400);
  if (!name) {
    showToast("Warehouse name is required.");
    return;
  }
  if (isDemoSession()) {
    liveHubs = [...liveHubs, { docId: `wh_${Date.now()}`, name, code, binsCsv, primaryLocation: liveHubs.length === 0 }];
    persistDemo();
    renderCurrentTab();
    showToast(`Added ${name} (Demo).`);
    return;
  }
  try {
    await addDoc(collection(db, "users", activeWorkspaceUid, "warehouses"), {
      name,
      code,
      binsCsv,
      primaryLocation: liveHubs.length === 0,
      createdAt: serverTimestamp(),
    });
    showToast(`Added ${name}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.editHubBinsPrompt = async (hubDocId) => {
  if (!requirePerm("canManageWarehousesAndOps", "updating warehouse bins")) return;
  const hub = liveHubs.find((h) => h.docId === hubDocId);
  if (!hub) return;
  const next = window.prompt(`Update comma-separated rack/bin zones for ${hub.name}:`, hub.binsCsv || "A1, B1");
  if (next === null) return;
  const clean = next.trim().slice(0, 400);
  if (isDemoSession()) {
    liveHubs = liveHubs.map((h) => (h.docId === hubDocId ? { ...h, binsCsv: clean } : h));
    persistDemo();
    renderCurrentTab();
    showToast(`Updated bins for ${hub.name}.`);
    return;
  }
  try {
    await updateDoc(liveDocTarget("warehouses", hubDocId), { binsCsv: clean });
    showToast(`Updated bins for ${hub.name}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

async function performHubTransfer(itemDocId, fromWh, toWh, qty, toBin = "A1", silent = false) {
  if (!requirePerm("canManageWarehousesAndOps", "transferring stock between hubs")) return false;
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item || !fromWh || !toWh || fromWh === toWh) {
    if (!silent) showToast("Pick an item and two different hubs.");
    return false;
  }
  const avail = Number(item.warehouseQuantities?.[fromWh] || 0);
  if (qty > avail) {
    if (!silent) showToast(`Only ${avail} units available in ${fromWh}.`);
    return false;
  }
  const whMap = { ...(item.warehouseQuantities || {}) };
  whMap[fromWh] = avail - qty;
  whMap[toWh] = Number(whMap[toWh] || 0) + qty;
  const binMap = { ...(item.warehouseBins || {}) };
  if (toBin) binMap[toWh] = toBin;
  const totalQty = Object.values(whMap).reduce((s, v) => s + Number(v || 0), 0);

  if (isDemoSession()) {
    liveItems = liveItems.map((i) =>
      i.docId === item.docId
        ? { ...i, quantity: totalQty, warehouseQuantities: whMap, warehouseBins: binMap, updatedAtMillis: Date.now() }
        : i
    );
    liveMovements = sortMovementsDesc([
      {
        docId: `mov_${Date.now()}_${Math.random().toString(36).slice(2, 5)}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        type: "Transfer",
        delta: 0,
        resultingQuantity: totalQty,
        reason: `AI Transfer ${qty} u: ${fromWh} -> ${toWh}${toBin ? ` (Bin ${toBin})` : ""}`,
        actor: getActorName(),
        warehouseName: toWh,
        timestampMillis: Date.now(),
      },
      ...liveMovements,
    ]);
    persistDemo();
    renderCurrentTab();
    if (!silent) showToast(`Transferred ${qty}u ${item.sku} -> ${toWh}.`);
    return true;
  }

  try {
    const batch = writeBatch(db);
    batch.update(liveDocTarget("items", item.docId), {
      quantity: totalQty,
      warehouseQuantities: whMap,
      warehouseBins: binMap,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(db, "users", activeWorkspaceUid, "movements")), {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      type: "Transfer",
      delta: 0,
      resultingQuantity: totalQty,
      reason: `${qty} u: ${fromWh} -> ${toWh}${toBin ? ` (Bin ${toBin})` : ""}`,
      actor: getActorName().slice(0, 100),
      warehouseName: toWh.slice(0, 100),
      createdAt: serverTimestamp(),
    });
    await batch.commit();
    if (!silent) showToast(`Transferred ${qty}u ${item.sku} -> ${toWh}.`);
    return true;
  } catch (e) {
    if (!silent) showToast(`Transfer failed: ${e?.message || e}`);
    return false;
  }
}

window.executeAiTransfer = async (itemDocId, fromHub, toHub, qty, destBin = "A1") => {
  await performHubTransfer(itemDocId, fromHub, toHub, Math.max(1, Number(qty || 1)), destBin, false);
};

window.executeTransfer = async () => {
  const itemDocId = document.getElementById("xfer-sku-sel")?.value;
  const fromWh = document.getElementById("xfer-from-sel")?.value;
  const toWh = document.getElementById("xfer-to-sel")?.value;
  const toBin = (document.getElementById("xfer-bin-in")?.value || "A1").trim().toUpperCase().slice(0, 64);
  const qty = Math.max(1, Math.trunc(Number(document.getElementById("xfer-qty-in")?.value || 0)));
  await performHubTransfer(itemDocId, fromWh, toWh, qty, toBin, false);
};

function getLiveAiCommandCenter() {
  return computeAiCommandCenter({
    items: liveItems,
    orders: liveOrders,
    movements: liveMovements,
    warehouses: liveHubs,
    batches: liveBatches,
    vehicles: liveVehicles,
    backups: liveBackups,
    whatIf: { demandShiftPct: whatIfDemandPct, leadShiftDays: whatIfLeadShift },
  });
}

window.addFifoBatch = async () => {
  if (!requirePerm("canManageWarehousesAndOps", "adding FIFO batches")) return;
  const itemDocId = document.getElementById("bat-sku-sel")?.value;
  const code = (document.getElementById("bat-code-in")?.value || "").trim().toUpperCase().slice(0, 64);
  const qty = Math.max(0, Math.trunc(Number(document.getElementById("bat-qty-in")?.value || 0)));
  const expDaysRaw = document.getElementById("bat-exp-in")?.value.trim();
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item || !code) {
    showToast("Select a SKU and enter a batch lot code.");
    return;
  }
  const expiryDateMillis = expDaysRaw !== "" ? Date.now() + Math.max(0, Math.trunc(Number(expDaysRaw))) * DAY_MS : null;

  if (isDemoSession()) {
    liveBatches = [
      { docId: `bat_${Date.now()}`, itemDocId: item.docId, sku: item.sku, itemName: item.name, code, quantity: qty, expiryDateMillis },
      ...liveBatches,
    ];
    persistDemo();
    renderCurrentTab();
    showToast(`Added FIFO lot ${code} (Demo).`);
    return;
  }

  try {
    await addDoc(collection(db, "users", activeWorkspaceUid, "batches"), {
      itemDocId: item.docId,
      sku: item.sku,
      itemName: item.name,
      code,
      quantity: qty,
      expiryDateMillis,
      createdAt: serverTimestamp(),
    });
    showToast(`Added FIFO lot ${code}.`);
  } catch (e) {
    showToast(`Failed: ${e?.message || e}`);
  }
};

window.applyClearance = async (itemDocId, discountPercent = 20) => {
  if (!requirePerm("canManageCatalog", "applying clearance pricing")) return;
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item) return;
  const nextPrice = computeClearanceSellingPrice(item, discountPercent);
  if (isDemoSession()) {
    liveItems = liveItems.map((i) => (i.docId === itemDocId ? { ...i, sellingPrice: nextPrice, updatedAtMillis: Date.now() } : i));
    persistDemo();
    renderCurrentTab();
    showToast(`Applied -${discountPercent}% clearance on ${item.sku}: ${formatInr(nextPrice)}.`);
    return;
  }
  try {
    await updateDoc(liveDocTarget("items", itemDocId), { sellingPrice: nextPrice, updatedAt: serverTimestamp() });
    showToast(`Updated ${item.sku} MRP to ${formatInr(nextPrice)}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

// =====================================================================
// PURCHASE ORDERS, VEHICLES & BACKUP SUPPLIERS
// =====================================================================

window.createManualPo = async (itemDocId, customQty = null, rationalePrefix = "Manual reorder requested") => {
  if (!requirePerm("canRequestPendingOrder", "creating purchase orders")) return;
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item) return;
  const qty = Math.max(1, Math.trunc(Number(customQty ?? item.reorderQuantity ?? 25)));
  const estCost = qty * Number(item.unitCost || 0);
  const rationale = `${rationalePrefix} by ${getActorName()}.`;

  if (isDemoSession()) {
    liveOrders = [
      {
        docId: `po_${Date.now()}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        supplier: item.supplier,
        orderQuantity: qty,
        estimatedCost: estCost,
        status: "PENDING",
        autoGenerated: false,
        rationale,
        createdAtMillis: Date.now(),
      },
      ...liveOrders,
    ];
    persistDemo();
    renderCurrentTab();
    showToast(`Queued PENDING PO for ${item.sku} (${qty}u).`);
    return;
  }

  try {
    await addDoc(collection(db, "users", activeWorkspaceUid, "orders"), {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      supplier: item.supplier,
      orderQuantity: qty,
      estimatedCost: estCost,
      status: "PENDING",
      autoGenerated: false,
      rationale: rationale.slice(0, 500),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast(`Queued PENDING PO for ${item.sku}.`);
  } catch (e) {
    showToast(`PO create failed: ${e?.message || e}`);
  }
};

window.autoOrderSweep = async () => {
  if (!requirePerm("canRequestPendingOrder", "running low-stock reorder scan")) return;
  const openIds = new Set(liveOrders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status)).map((o) => o.itemDocId));
  const candidates = liveItems.filter((i) => i.autoReorderEnabled && i.quantity <= i.reorderPoint && !openIds.has(i.docId));
  if (!candidates.length) {
    showToast("No uncovered low-stock SKUs need new POs.");
    return;
  }
  if (isDemoSession()) {
    const newPos = candidates.map((i) => ({
      docId: `po_scan_${Date.now()}_${i.sku}`,
      itemDocId: i.docId,
      itemName: i.name,
      sku: i.sku,
      supplier: i.supplier,
      orderQuantity: Math.max(1, i.reorderQuantity || 25),
      estimatedCost: Math.max(1, i.reorderQuantity || 25) * Number(i.unitCost || 0),
      status: "PENDING",
      autoGenerated: true,
      rationale: `Auto-order sweep: ${i.quantity} <= reorder point ${i.reorderPoint}.`,
      createdAtMillis: Date.now(),
    }));
    liveOrders = [...newPos, ...liveOrders];
    persistDemo();
    renderCurrentTab();
    showToast(`Queued ${newPos.length} auto PO(s) (Demo).`);
    return;
  }
  try {
    const batch = writeBatch(db);
    candidates.forEach((i) => {
      const q = Math.max(1, i.reorderQuantity || 25);
      batch.set(doc(collection(db, "users", activeWorkspaceUid, "orders")), {
        itemDocId: i.docId,
        itemName: i.name,
        sku: i.sku,
        supplier: i.supplier,
        orderQuantity: q,
        estimatedCost: q * Number(i.unitCost || 0),
        status: "PENDING",
        autoGenerated: true,
        rationale: `Auto-order sweep: ${i.quantity} <= ${i.reorderPoint}.`,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    });
    await batch.commit();
    showToast(`Queued ${candidates.length} auto PO(s).`);
  } catch (e) {
    showToast(`Sweep failed: ${e?.message || e}`);
  }
};

window.setOrderStatus = async (poDocId, nextStatus) => {
  if (!requirePerm("canApproveOrders", "updating purchase order status")) return;
  if (isDemoSession()) {
    liveOrders = liveOrders.map((o) => (o.docId === poDocId ? { ...o, status: nextStatus } : o));
    persistDemo();
    renderCurrentTab();
    showToast(`Order marked ${nextStatus} (Demo).`);
    return;
  }
  try {
    await updateDoc(liveDocTarget("orders", poDocId), { status: nextStatus, updatedAt: serverTimestamp() });
    showToast(`Order marked ${nextStatus}.`);
  } catch (e) {
    showToast(`Update failed: ${e?.message || e}`);
  }
};

window.approveAllPendingOrders = async () => {
  if (!requirePerm("canApproveOrders", "approving all pending POs")) return;
  const pending = liveOrders.filter((o) => o.status === "PENDING");
  if (!pending.length) return;
  if (isDemoSession()) {
    liveOrders = liveOrders.map((o) => (o.status === "PENDING" ? { ...o, status: "APPROVED" } : o));
    persistDemo();
    renderCurrentTab();
    showToast(`Approved ${pending.length} pending PO(s) (Demo).`);
    return;
  }
  try {
    const batch = writeBatch(db);
    pending.forEach((o) => {
      batch.update(liveDocTarget("orders", o.docId), { status: "APPROVED", updatedAt: serverTimestamp() });
    });
    await batch.commit();
    showToast(`Approved ${pending.length} pending PO(s).`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.openDispatchPoModal = (poDocId) => {
  if (!requirePerm("canApproveOrders", "dispatching PO emails")) return;
  const o = liveOrders.find((x) => x.docId === poDocId);
  if (!o) return;
  dispatchingPoDocId = poDocId;
  const slug = (o.supplier || "supplier").toLowerCase().replace(/[^a-z0-9]/g, "");
  document.getElementById("po-email-title").textContent = `Dispatch PO #${o.docId.slice(0, 6).toUpperCase()}`;
  document.getElementById("po-email-recipient").value = `orders@${slug || "supplier"}.in`;
  document.getElementById("po-email-summary").innerHTML =
    `<div><strong>${escapeHtml(o.orderQuantity)} &times; ${escapeHtml(o.itemName)}</strong> (${escapeHtml(o.sku)}) &middot; ${escapeHtml(formatInr(o.estimatedCost))}</div>` +
    `<div class="muted">Supplier: ${escapeHtml(o.supplier)}</div>` +
    (requiresEWayBill(o) ? `<div class="status-pill status-warn" style="margin-top:6px;">GST e-Way Bill Required (&ge; ₹50,000)</div>` : "");
  window.openModal("po-email-modal");
};

window.confirmDispatchPoEmail = async () => {
  const o = liveOrders.find((x) => x.docId === dispatchingPoDocId);
  const recipient = (document.getElementById("po-email-recipient")?.value || "").trim();
  if (!o || !recipient.includes("@")) {
    showToast("Enter a valid supplier email.");
    return;
  }
  const code = o.docId.slice(0, 6).toUpperCase();
  const subject = `StockChest Purchase Order #${code} — ${o.sku} (${o.orderQuantity} units)`;
  const body =
    `Purchase Order: #${code}\n` +
    `Organization: ${getWorkspaceTitle()}\n` +
    `Supplier: ${o.supplier}\n` +
    `SKU: ${o.sku} — ${o.itemName}\n` +
    `Quantity: ${o.orderQuantity} units\n` +
    `Estimated Base Cost: ${formatInr(o.estimatedCost)}\n` +
    (requiresEWayBill(o) ? `Compliance Note: Value >= ₹50,000 — please generate NIC e-Way Bill prior to dispatch.\n` : "") +
    `Rationale: ${o.rationale}`;

  await window.setOrderStatus(o.docId, "SENT");
  window.closeModal("po-email-modal");

  const fullText = `To: ${recipient}\nSubject: ${subject}\n\n${body}`;
  lastSimEmailText = fullText;
  lastInviteUrl = "";
  const titleEl = document.getElementById("sim-email-title");
  const noticeEl = document.getElementById("sim-email-notice");
  const copyLinkBtn = document.getElementById("sim-email-copy-link-btn");
  const mailtoBtn = document.getElementById("sim-email-mailto-btn");
  if (titleEl) titleEl.textContent = isDemoSession() ? "Simulated PO Email Preview (Demo Mode)" : "PO Email Dispatch Preview";
  if (noticeEl) {
    noticeEl.textContent = isDemoSession()
      ? "DEMO SIMULATION: No real email was sent. Purchase order marked SENT inside Demo Mode."
      : "Purchase order marked SENT. Click Open Mail App or copy the message below.";
  }
  if (copyLinkBtn) copyLinkBtn.classList.add("hidden");
  if (mailtoBtn) {
    mailtoBtn.href = `mailto:${encodeURIComponent(recipient)}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
    mailtoBtn.classList.toggle("hidden", isDemoSession());
  }
  document.getElementById("sim-email-body").textContent = fullText;
  window.openModal("sim-email-modal");
};

window.receiveOrder = async (poDocId) => {
  if (!requirePerm("canApproveOrders", "receiving purchase orders")) return;
  const o = liveOrders.find((x) => x.docId === poDocId);
  if (!o || o.status === "RECEIVED" || o.status === "CANCELLED") return;
  const item = liveItems.find((i) => i.docId === o.itemDocId);

  if (isDemoSession()) {
    liveOrders = liveOrders.map((x) => (x.docId === poDocId ? { ...x, status: "RECEIVED" } : x));
    if (item) {
      const nextQty = item.quantity + o.orderQuantity;
      const wh = Object.keys(item.warehouseQuantities || {})[0] || liveHubs[0]?.name || "Mumbai Central Warehouse";
      const whMap = allocateQuantityDelta(item.warehouseQuantities, wh, o.orderQuantity);
      liveItems = liveItems.map((i) =>
        i.docId === item.docId ? { ...i, quantity: nextQty, warehouseQuantities: whMap, updatedAtMillis: Date.now() } : i
      );
      liveMovements = sortMovementsDesc([
        {
          docId: `mov_po_${Date.now()}`,
          itemDocId: item.docId,
          itemName: item.name,
          sku: item.sku,
          type: "Receive",
          delta: o.orderQuantity,
          resultingQuantity: nextQty,
          reason: `PO #${poDocId.slice(0, 6).toUpperCase()} received (${o.supplier})`,
          actor: getActorName(),
          warehouseName: wh,
          timestampMillis: Date.now(),
        },
        ...liveMovements,
      ]);
      liveBatches = [
        {
          docId: `bat_po_${Date.now()}`,
          itemDocId: item.docId,
          sku: item.sku,
          itemName: item.name,
          code: `PO-${poDocId.slice(0, 5).toUpperCase()}`,
          quantity: o.orderQuantity,
          expiryDateMillis: item.expiryDateMillis ?? null,
        },
        ...liveBatches,
      ];
    }
    persistDemo();
    renderCurrentTab();
    showToast(`Received +${o.orderQuantity} ${o.sku} into stock (Demo).`);
    return;
  }

  try {
    const batch = writeBatch(db);
    batch.update(liveDocTarget("orders", o.docId), { status: "RECEIVED", updatedAt: serverTimestamp() });
    if (item) {
      const nextQty = item.quantity + o.orderQuantity;
      const wh = Object.keys(item.warehouseQuantities || {})[0] || liveHubs[0]?.name || "Mumbai Central Warehouse";
      const whMap = allocateQuantityDelta(item.warehouseQuantities, wh, o.orderQuantity);
      batch.update(liveDocTarget("items", item.docId), {
        quantity: nextQty,
        warehouseQuantities: whMap,
        updatedAt: serverTimestamp(),
      });
      batch.set(doc(collection(db, "users", activeWorkspaceUid, "movements")), {
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        type: "Receive",
        delta: o.orderQuantity,
        resultingQuantity: nextQty,
        reason: `PO #${poDocId.slice(0, 6).toUpperCase()} received (${o.supplier})`,
        actor: getActorName().slice(0, 100),
        warehouseName: wh.slice(0, 100),
        createdAt: serverTimestamp(),
      });
      batch.set(doc(collection(db, "users", activeWorkspaceUid, "batches")), {
        itemDocId: item.docId,
        sku: item.sku,
        itemName: item.name,
        code: `PO-${poDocId.slice(0, 5).toUpperCase()}`,
        quantity: o.orderQuantity,
        expiryDateMillis: item.expiryDateMillis ?? null,
        createdAt: serverTimestamp(),
      });
    }
    await batch.commit();
    showToast(`PO received (+${o.orderQuantity} ${o.sku}).`);
  } catch (e) {
    showToast(`Receive failed: ${e?.message || e}`);
  }
};

// Vehicles & Backup Suppliers (Clean Firestore schema, NO extra docId field!)
window.applyFleetPreset = (vType) => {
  const el = document.getElementById("veh-type-in");
  if (el) el.value = vType;
};

window.scheduleVehicle = async () => {
  if (!requirePerm("canManageWarehousesAndOps", "scheduling delivery vehicles")) return;
  const plate = (document.getElementById("veh-plate-in")?.value || "").trim().toUpperCase().slice(0, 40);
  const vehicleType = (document.getElementById("veh-type-in")?.value || "Eicher Canter").trim().slice(0, 64);
  const supplier = (document.getElementById("veh-sup-in")?.value || "").trim().slice(0, 100);
  const dayOffset = Math.max(0, Math.min(30, Math.trunc(Number(document.getElementById("veh-day-in")?.value || 0))));
  const hour = Math.max(0, Math.min(23, Math.trunc(Number(document.getElementById("veh-hour-in")?.value ?? 10))));
  const minute = Math.max(0, Math.min(59, Math.trunc(Number(document.getElementById("veh-min-in")?.value ?? 0))));
  const dock = (document.getElementById("veh-dock-in")?.value || "D1").trim().toUpperCase().slice(0, 24);
  const cargoSummary = (document.getElementById("veh-cargo-sum")?.value || "").trim().slice(0, 300);
  const cargoPairs = (document.getElementById("veh-cargo-pairs")?.value || "").trim().toUpperCase().slice(0, 300);

  if (!plate || !supplier) {
    showToast("Vehicle plate and supplier are required.");
    return;
  }
  const summaryFinal = cargoSummary || cargoPairs || "Inbound consignment";

  if (isDemoSession()) {
    liveVehicles = [
      ...liveVehicles,
      { docId: `veh_${Date.now()}`, plate, vehicleType, supplier, dayOffset, hour, minute, dock, cargoSummary: summaryFinal, cargoPairs },
    ];
    aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), true);
    persistDemo();
    renderCurrentTab();
    showToast(`Scheduled ${plate} at Dock ${dock} (Demo).`);
    return;
  }

  try {
    await addDoc(collection(db, "users", activeWorkspaceUid, "vehicles"), {
      plate,
      vehicleType,
      supplier,
      dayOffset,
      hour,
      minute,
      dock,
      cargoSummary: summaryFinal,
      cargoPairs,
      createdAt: serverTimestamp(),
    });
    showToast(`Scheduled ${plate} at Dock ${dock}.`);
  } catch (e) {
    showToast(`Vehicle schedule failed: ${e?.message || e}`);
  }
};

window.addBackupSupplier = async () => {
  if (!requirePerm("canManageWarehousesAndOps", "adding backup suppliers")) return;
  const mainSupplier = (document.getElementById("bak-main-in")?.value || "").trim().slice(0, 100);
  const backupName = (document.getElementById("bak-name-in")?.value || "").trim().slice(0, 100);
  const leadTimeDays = Math.max(1, Math.trunc(Number(document.getElementById("bak-lead-in")?.value || 2)));
  const priceDeltaLabel = (document.getElementById("bak-delta-in")?.value || "+2%").trim().slice(0, 32);
  if (!mainSupplier || !backupName) {
    showToast("Main supplier and backup supplier name are required.");
    return;
  }
  if (isDemoSession()) {
    liveBackups = [...liveBackups, { docId: `bak_${Date.now()}`, mainSupplier, backupName, leadTimeDays, priceDeltaLabel }];
    persistDemo();
    renderCurrentTab();
    showToast(`Added backup supplier ${backupName} (Demo).`);
    return;
  }
  try {
    await addDoc(collection(db, "users", activeWorkspaceUid, "backupSuppliers"), {
      mainSupplier,
      backupName,
      leadTimeDays,
      priceDeltaLabel,
      createdAt: serverTimestamp(),
    });
    showToast(`Added backup supplier ${backupName}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.switchOrderBackup = async (bakDocId) => {
  if (!requirePerm("canApproveOrders", "switching orders to backup supplier")) return;
  const bak = liveBackups.find((b) => b.docId === bakDocId);
  if (!bak) return;
  const targets = liveOrders.filter(
    (o) =>
      ["PENDING", "APPROVED"].includes(o.status) &&
      o.supplier.toLowerCase() === bak.mainSupplier.toLowerCase()
  );
  if (!targets.length) {
    showToast(`No PENDING/APPROVED POs currently assigned to ${bak.mainSupplier}.`);
    return;
  }
  const suffix = ` · Rerouted to backup ${bak.backupName} (${bak.priceDeltaLabel})`;

  if (isDemoSession()) {
    liveOrders = liveOrders.map((o) =>
      targets.some((t) => t.docId === o.docId)
        ? { ...o, supplier: bak.backupName, rationale: `${o.rationale}${suffix}`.slice(0, 500) }
        : o
    );
    persistDemo();
    renderCurrentTab();
    showToast(`Switched ${targets.length} PO(s) to ${bak.backupName} (Demo).`);
    return;
  }

  try {
    const batch = writeBatch(db);
    targets.forEach((o) => {
      batch.update(liveDocTarget("orders", o.docId), {
        supplier: bak.backupName,
        rationale: `${o.rationale}${suffix}`.slice(0, 500),
        updatedAt: serverTimestamp(),
      });
    });
    await batch.commit();
    showToast(`Switched ${targets.length} PO(s) to ${bak.backupName} in Firestore.`);
  } catch (e) {
    showToast(`Backup switch failed: ${e?.message || e}`);
  }
};

// Stocktake, CSV, JSON Export & Owner-Only Backup Restore
window.runPhysicalStocktake = async () => {
  const itemDocId = document.getElementById("st-sku-sel")?.value;
  const counted = Math.max(0, Math.trunc(Number(document.getElementById("st-count-in")?.value || 0)));
  const note = (document.getElementById("st-note-in")?.value || "Physical stocktake count").trim();
  if (!itemDocId) {
    showToast("Select a SKU first.");
    return;
  }
  await executeTransaction(itemDocId, "Discrepancy", counted, note);
};

window.downloadCsvFile = (kind) => {
  const content = kind === "movements" ? exportMovementsCsv(liveMovements) : exportInventoryCsv(liveItems);
  const blob = new Blob([content], { type: "text/csv;charset=utf-8;" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = kind === "movements" ? "stockchest_movements.csv" : "stockchest_inventory.csv";
  a.click();
  URL.revokeObjectURL(a.href);
  showToast(`Downloaded ${a.download}.`);
};

window.copyInventoryCsv = async () => {
  try {
    await navigator.clipboard.writeText(exportInventoryCsv(liveItems));
    showToast("Inventory CSV copied to clipboard.");
  } catch {
    showToast("Clipboard copy blocked by browser.");
  }
};

window.toggleCsvPreview = () => {
  csvPreviewOpen = !csvPreviewOpen;
  renderCurrentTab();
};

window.openExecSummary = () => {
  execSummaryText = buildExecutiveSummaryReport({
    items: liveItems,
    orders: liveOrders,
    movements: liveMovements,
    warehouses: liveHubs,
    batches: liveBatches,
    vehicles: liveVehicles,
    isDemo: isDemoSession(),
    orgName: getWorkspaceTitle(),
  });
  document.getElementById("exec-report-body").textContent = execSummaryText;
  window.openModal("exec-report-modal");
};

window.copyExecSummary = async () => {
  try {
    await navigator.clipboard.writeText(execSummaryText);
    showToast("Executive Summary copied.");
  } catch {
    showToast("Clipboard copy failed.");
  }
};

window.downloadExecSummary = () => {
  const blob = new Blob([execSummaryText], { type: "text/plain;charset=utf-8;" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = "stockchest_executive_summary.txt";
  a.click();
  URL.revokeObjectURL(a.href);
};

window.exportBackupJsonFile = () => {
  const payload = buildBackupPayload({
    items: liveItems,
    movements: liveMovements,
    orders: liveOrders,
    warehouses: liveHubs,
    batches: liveBatches,
    vehicles: liveVehicles,
    backupSuppliers: liveBackups,
    isDemo: isDemoSession(),
  });
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `stockchest_backup_${new Date().toISOString().slice(0, 10)}.json`;
  a.click();
  URL.revokeObjectURL(a.href);
  showToast("Exported StockChest JSON backup.");
};

window.handleBackupFileRestore = async (input) => {
  if (!requirePerm("canRestoreBackup", "restoring JSON backups")) {
    input.value = "";
    return;
  }
  const file = input.files?.[0];
  if (!file) return;
  const text = await file.text();
  input.value = "";
  const validated = validateBackupJson(text);
  if (!validated.ok) {
    showToast(validated.error);
    return;
  }
  const b = validated.backup;

  if (isDemoSession()) {
    liveItems = b.items;
    liveHubs = b.warehouses;
    liveOrders = b.orders;
    liveMovements = sortMovementsDesc(b.movements);
    liveBatches = b.batches;
    liveVehicles = b.vehicles;
    liveBackups = b.backupSuppliers;
    aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), true);
    persistDemo();
    renderCurrentTab();
    showToast(`Restored backup (${b.items.length} SKUs) into Demo.`);
    return;
  }

  try {
    // Delete existing workspace subcollections sequentially & re-write validated documents matching firestore.rules
    const cols = ["items", "warehouses", "orders", "movements", "batches", "vehicles", "backupSuppliers"];
    for (const c of cols) {
      const snap = await getDocs(collection(db, "users", activeWorkspaceUid, c));
      for (let i = 0; i < snap.docs.length; i += 350) {
        const batch = writeBatch(db);
        snap.docs.slice(i, i + 350).forEach((d) => batch.delete(d.ref));
        await batch.commit();
      }
    }

    const writeGroup = async (colName, rows, mapper) => {
      for (let i = 0; i < rows.length; i += 350) {
        const batch = writeBatch(db);
        rows.slice(i, i + 350).forEach((row) => {
          const ref = doc(collection(db, "users", activeWorkspaceUid, colName));
          batch.set(ref, mapper(row));
        });
        await batch.commit();
      }
    };

    const ts = serverTimestamp();
    await writeGroup("warehouses", b.warehouses, (w) => ({
      name: String(w.name || "Hub").slice(0, 100),
      code: String(w.code || "").slice(0, 24),
      binsCsv: String(w.binsCsv || "A1").slice(0, 400),
      primaryLocation: Boolean(w.primaryLocation),
      createdAt: ts,
    }));
    await writeGroup("items", b.items, (i) => ({
      sku: String(i.sku || "SKU").slice(0, 64),
      name: String(i.name || "Item").slice(0, 140),
      category: String(i.category || "General").slice(0, 64),
      supplier: String(i.supplier || "Supplier").slice(0, 100),
      quantity: Math.max(0, Math.trunc(Number(i.quantity || 0))),
      reorderPoint: Math.max(1, Math.trunc(Number(i.reorderPoint || 10))),
      reorderQuantity: Math.max(1, Math.trunc(Number(i.reorderQuantity || 25))),
      dailyUsageRate: Math.max(0.1, Number(i.dailyUsageRate || 1)),
      leadTimeDays: Math.max(1, Math.trunc(Number(i.leadTimeDays || 3))),
      unitCost: Math.max(0, Number(i.unitCost || 0)),
      sellingPrice: Math.max(0, Number(i.sellingPrice || 0)),
      reserveQuantity: Math.max(0, Math.trunc(Number(i.reserveQuantity || 0))),
      batchCode: String(i.batchCode || "").slice(0, 64),
      expiryDateMillis: i.expiryDateMillis ?? null,
      binLocation: String(i.binLocation || "").slice(0, 64),
      warehouseQuantities: i.warehouseQuantities || {},
      warehouseBins: i.warehouseBins || {},
      autoReorderEnabled: i.autoReorderEnabled !== false,
      hsnCode: String(i.hsnCode || "").slice(0, 24),
      gstRatePercent: [0, 5, 12, 18, 28].includes(Number(i.gstRatePercent)) ? Number(i.gstRatePercent) : 18,
      createdAt: ts,
      updatedAt: ts,
    }));
    await writeGroup("orders", b.orders, (o) => ({
      itemDocId: String(o.itemDocId || "restored").slice(0, 128),
      itemName: String(o.itemName || "Item").slice(0, 140),
      sku: String(o.sku || "SKU").slice(0, 64),
      supplier: String(o.supplier || "Supplier").slice(0, 100),
      orderQuantity: Math.max(1, Math.trunc(Number(o.orderQuantity || 1))),
      estimatedCost: Math.max(0, Number(o.estimatedCost || 0)),
      status: ["PENDING", "APPROVED", "SENT", "RECEIVED", "CANCELLED"].includes(o.status) ? o.status : "PENDING",
      autoGenerated: Boolean(o.autoGenerated),
      rationale: String(o.rationale || "").slice(0, 500),
      createdAt: ts,
      updatedAt: ts,
    }));
    await writeGroup("movements", b.movements, (m) => ({
      itemDocId: String(m.itemDocId || "restored").slice(0, 128),
      itemName: String(m.itemName || "Item").slice(0, 140),
      sku: String(m.sku || "SKU").slice(0, 64),
      type: String(m.type || "Adjustment").slice(0, 32),
      delta: Math.trunc(Number(m.delta || 0)),
      resultingQuantity: Math.max(0, Math.trunc(Number(m.resultingQuantity || 0))),
      reason: String(m.reason || "").slice(0, 240),
      actor: String(m.actor || getActorName()).slice(0, 100),
      warehouseName: String(m.warehouseName || "").slice(0, 100),
      createdAt: ts,
    }));
    await writeGroup("batches", b.batches, (x) => ({
      itemDocId: String(x.itemDocId || "restored").slice(0, 128),
      sku: String(x.sku || "SKU").slice(0, 64),
      itemName: String(x.itemName || "Item").slice(0, 140),
      code: String(x.code || "LOT").slice(0, 64),
      quantity: Math.max(0, Math.trunc(Number(x.quantity || 0))),
      expiryDateMillis: x.expiryDateMillis ?? null,
      createdAt: ts,
    }));
    await writeGroup("vehicles", b.vehicles, (v) => ({
      plate: String(v.plate || "MH00XX0000").slice(0, 40),
      vehicleType: String(v.vehicleType || "Truck").slice(0, 64),
      supplier: String(v.supplier || "Supplier").slice(0, 100),
      dayOffset: Math.max(0, Math.min(30, Math.trunc(Number(v.dayOffset || 0)))),
      hour: Math.max(0, Math.min(23, Math.trunc(Number(v.hour ?? 9)))),
      minute: Math.max(0, Math.min(59, Math.trunc(Number(v.minute ?? 0)))),
      dock: String(v.dock || "D1").slice(0, 24),
      cargoSummary: String(v.cargoSummary || "").slice(0, 300),
      cargoPairs: String(v.cargoPairs || "").slice(0, 300),
      createdAt: ts,
    }));
    await writeGroup("backupSuppliers", b.backupSuppliers, (s) => ({
      mainSupplier: String(s.mainSupplier || "Supplier").slice(0, 100),
      backupName: String(s.backupName || "Backup").slice(0, 100),
      leadTimeDays: Math.max(1, Math.trunc(Number(s.leadTimeDays || 2))),
      priceDeltaLabel: String(s.priceDeltaLabel || "+0%").slice(0, 32),
      createdAt: ts,
    }));

    showToast(`Restored ${b.items.length} SKUs and ${b.warehouses.length} hubs to Cloud Firestore.`);
  } catch (e) {
    showToast(`Restore failed: ${e?.message || e}`);
  }
};

// =====================================================================
// AI FORECASTING, BYOK GEMINI REST CLIENT & SAFETY CONTROLS
// =====================================================================

window.setAiMode = (mode) => {
  aiMode = mode;
  localStorage.setItem(AI_MODE_KEY, mode);
  renderCurrentTab();
};

window.openGeminiKeyModal = () => {
  const existing = getSessionGeminiKey();
  document.getElementById("gemini-existing-status").textContent = existing
    ? `Active session key: ${maskKey(existing)}`
    : "No active session key set.";
  document.getElementById("gemini-key-input").value = "";
  document.getElementById("gemini-verify-msg").textContent = "";
  window.openModal("gemini-key-modal");
};

window.clearSessionGeminiKey = () => {
  try { sessionStorage.removeItem(GEMINI_SESSION_KEY); } catch {}
  document.getElementById("gemini-existing-status").textContent = "No active session key set.";
  document.getElementById("gemini-verify-msg").textContent = "Removed session key.";
  renderCurrentTab();
  showToast("Removed session Gemini API key.");
};

window.saveSessionGeminiKey = async (verifyFirst) => {
  const key = (document.getElementById("gemini-key-input")?.value || "").trim();
  const msgEl = document.getElementById("gemini-verify-msg");
  if (key.length < 10) {
    msgEl.textContent = "Enter a valid Gemini API key.";
    return;
  }
  if (verifyFirst) {
    msgEl.textContent = "Checking key against Google Gemini API...";
    try {
      const res = await fetch(GEMINI_API_BASE, { headers: { "x-goog-api-key": key } });
      if (!res.ok) {
        msgEl.textContent = `Key check returned HTTP ${res.status}. Verify key or use Save Without Test.`;
        return;
      }
      msgEl.textContent = "Key verified & saved for this browser tab.";
    } catch (e) {
      msgEl.textContent = `Network check failed (${e?.message || "offline"}). Use Save Without Test if offline.`;
      return;
    }
  }
  try { sessionStorage.setItem(GEMINI_SESSION_KEY, key); } catch {}
  window.closeModal("gemini-key-modal");
  renderCurrentTab();
  showToast("Saved Gemini API key in browser sessionStorage.");
};

window.runAiForecast = async () => {
  if (isDemoSession() || aiMode === "builtin_math" || !getSessionGeminiKey()) {
    aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), isDemoSession());
    renderCurrentTab();
    showToast(isDemoSession() ? "Simulated Demo AI + Math refreshed." : "Built-in Math forecast updated (0 tokens).");
    return;
  }

  aiLoading = true;
  renderCurrentTab();
  const key = getSessionGeminiKey();
  const snapshot = liveItems
    .map(
      (i) =>
        `${i.sku}|${i.name}|qty=${i.quantity}|min=${i.reorderPoint}|rate=${i.dailyUsageRate}/d|lead=${i.leadTimeDays}d|cost=₹${i.unitCost}|gst=${i.gstRatePercent}%`
    )
    .join("\n");
  try {
    const res = await fetch(`${GEMINI_API_BASE}/${GEMINI_WEB_MODEL}:generateContent`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify({
        contents: [
          {
            role: "user",
            parts: [
              {
                text: `Respond as JSON only {"headline":"...","projected7DaySeries":[7 ints],"forecasts":[{"sku":"...","predicted7DayDemand":int,"predicted30DayDemand":int,"daysUntilStockout":int,"recommendedReorderPoint":int,"recommendedOrderQty":int,"risk":"CRITICAL|WARNING|HEALTHY","confidencePercent":int,"rationale":"..."}]}.\nSKUs:\n${snapshot}`,
              },
            ],
          },
        ],
        generationConfig: { responseMimeType: "application/json", temperature: 0.2 },
        safetySettings: [
          { category: "HARM_CATEGORY_HARASSMENT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_HATE_SPEECH", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_SEXUALLY_EXPLICIT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_DANGEROUS_CONTENT", threshold: "BLOCK_LOW_AND_ABOVE" },
        ],
      }),
    });
    const data = await res.json();
    const rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text || "";
    const parsed = JSON.parse(rawText);
    const base = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), false);
    const bySku = new Map((parsed.forecasts || []).map((f) => [String(f.sku || "").toUpperCase(), f]));
    aiForecastSummary = {
      ...base,
      headline: String(parsed.headline || base.headline),
      projected7DaySeries: Array.isArray(parsed.projected7DaySeries) && parsed.projected7DaySeries.length === 7
        ? parsed.projected7DaySeries.map((n) => Math.max(0, Math.trunc(Number(n || 0))))
        : base.projected7DaySeries,
      forecasts: base.forecasts.map((f) => {
        const g = bySku.get(String(f.sku || "").toUpperCase());
        return g ? { ...f, ...g, itemId: f.itemId, itemName: f.itemName, currentQuantity: f.currentQuantity } : f;
      }),
      isOfflineDeterministic: false,
    };
    showToast("Live Gemini forecast updated.");
  } catch (e) {
    aiForecastSummary = computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), false);
    showToast(`Gemini fallback to Built-in Math (${e?.message || "check key"}).`);
  } finally {
    aiLoading = false;
    renderCurrentTab();
  }
};

window.askAiQuestion = async (presetPrompt = null) => {
  const q = presetPrompt !== null ? presetPrompt : (document.getElementById("ai-q-input")?.value || aiQuestionDraft);
  const check = validateAiPrompt(q);
  if (!check.ok) {
    showToast(check.error);
    return;
  }
  aiQuestionDraft = "";
  const id = `msg_${Date.now()}`;
  const key = getSessionGeminiKey();
  const intent = resolveAiCopilotIntent(check.prompt, {
    items: liveItems,
    orders: liveOrders,
    movements: liveMovements,
    warehouses: liveHubs,
    batches: liveBatches,
    vehicles: liveVehicles,
    backups: liveBackups,
    whatIf: { demandShiftPct: whatIfDemandPct, leadShiftDays: whatIfLeadShift },
  });

  if (isDemoSession() || aiMode === "builtin_math" || !key) {
    const label = isDemoSession() ? intent.answer : intent.answer.replaceAll("[Simulated Demo AI]", "[Built-in Math Analytics]");
    aiMessages = [{ id, q: check.prompt, a: label, actions: intent.suggestedActions }, ...aiMessages];
    renderCurrentTab();
    return;
  }

  aiMessages = [{ id, q: check.prompt, a: "Querying Gemini using your session key...", actions: intent.suggestedActions }, ...aiMessages];
  renderCurrentTab();
  const context = liveItems
    .slice(0, 30)
    .map((i) => `- ${i.sku} (${i.name}): qty=${i.quantity}, rsv=${i.reserveQuantity}, min=${i.reorderPoint}, rate=${i.dailyUsageRate}/d, GST=${i.gstRatePercent}%`)
    .join("\n");
  try {
    const res = await fetch(`${GEMINI_API_BASE}/${GEMINI_WEB_MODEL}:generateContent`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify({
        contents: [
          {
            role: "user",
            parts: [
              {
                text: `You are StockChest Autonomous AI Copilot (India INR & GST operations). Answer concisely with concrete actions from these real records:\n${context}\nOpen POs: ${liveOrders.length}\nScheduled Vehicles: ${liveVehicles.length}\nQuestion: ${check.prompt}`,
              },
            ],
          },
        ],
        safetySettings: [
          { category: "HARM_CATEGORY_HARASSMENT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_HATE_SPEECH", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_SEXUALLY_EXPLICIT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_DANGEROUS_CONTENT", threshold: "BLOCK_LOW_AND_ABOVE" },
        ],
      }),
    });
    const data = await res.json();
    const reply = data?.candidates?.[0]?.content?.parts?.[0]?.text || `HTTP ${res.status}: empty Gemini response.`;
    aiMessages = aiMessages.map((m) => (m.id === id ? { ...m, a: reply } : m));
  } catch (e) {
    aiMessages = aiMessages.map((m) => (m.id === id ? { ...m, a: `Request failed: ${e?.message || e}` } : m));
  }
  renderCurrentTab();
};

window.flagAiMessage = (id) => {
  aiMessages = aiMessages.filter((m) => m.id !== id);
  renderCurrentTab();
  showToast("AI response removed.");
};

window.askAiGapAssist = () => {
  window.switchTab("ai");
  window.askAiQuestion("Which SKUs have 14-day stockout gaps and how should I close them?");
};

window.applyAiRecommendation = async (itemDocId, recPoint, recOrderQty) => {
  if (!requirePerm("canManageCatalog", "applying AI reorder tuning")) return;
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item) return;
  const rp = Math.max(1, Math.trunc(recPoint));
  const rq = Math.max(1, Math.trunc(recOrderQty));
  const est = rq * Number(item.unitCost || 0);

  if (isDemoSession()) {
    liveItems = liveItems.map((i) =>
      i.docId === itemDocId ? { ...i, reorderPoint: rp, reorderQuantity: rq, updatedAtMillis: Date.now() } : i
    );
    liveOrders = [
      {
        docId: `po_ai_${Date.now()}`,
        itemDocId: item.docId,
        itemName: item.name,
        sku: item.sku,
        supplier: item.supplier,
        orderQuantity: rq,
        estimatedCost: est,
        status: "PENDING",
        autoGenerated: true,
        rationale: `AI tuning applied: reorder @ ${rp}, ROQ ${rq}u.`,
        createdAtMillis: Date.now(),
      },
      ...liveOrders,
    ];
    persistDemo();
    renderCurrentTab();
    showToast(`Applied AI tuning on ${item.sku} & queued PO.`);
    return;
  }

  try {
    const batch = writeBatch(db);
    batch.update(liveDocTarget("items", item.docId), {
      reorderPoint: rp,
      reorderQuantity: rq,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(db, "users", activeWorkspaceUid, "orders")), {
      itemDocId: item.docId,
      itemName: item.name,
      sku: item.sku,
      supplier: item.supplier,
      orderQuantity: rq,
      estimatedCost: est,
      status: "PENDING",
      autoGenerated: true,
      rationale: `AI tuning applied: reorder @ ${rp}, ROQ ${rq}u.`,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
    showToast(`Applied AI tuning on ${item.sku} & queued PO.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.setWhatIfSim = (demandPct, leadDays) => {
  whatIfDemandPct = Math.max(-40, Math.min(150, Math.trunc(Number(demandPct ?? whatIfDemandPct))));
  whatIfLeadShift = Math.max(0, Math.min(10, Math.trunc(Number(leadDays ?? whatIfLeadShift))));
  renderAppShellChrome();
  renderCurrentTab();
};

async function runSingleAiAction(action) {
  if (!action) return false;
  const p = action.payload || {};
  if (action.kind === "RELEASE_RESERVE" && p.itemDocId) {
    await window.releaseReserve(p.itemDocId);
    return true;
  }
  if (action.kind === "REORDER" && p.itemDocId) {
    if (getEffectivePerms().canManageCatalog) {
      await window.applyAiRecommendation(p.itemDocId, p.reorderPoint || 10, p.orderQty || 25);
    } else {
      await window.createManualPo(p.itemDocId, p.orderQty || 25, "AI Autopilot reorder");
    }
    return true;
  }
  if (action.kind === "CLEARANCE" && p.itemDocId) {
    await window.applyClearance(p.itemDocId, p.discountPercent || 20);
    return true;
  }
  if (action.kind === "SWITCH_BACKUP" && p.backupDocId) {
    await window.switchOrderBackup(p.backupDocId);
    return true;
  }
  if (action.kind === "REBALANCE" && p.itemDocId) {
    await window.executeAiTransfer(p.itemDocId, p.fromHub, p.toHub, p.qty, p.destBin || "A1");
    return true;
  }
  return false;
}

window.executeAiActionById = async (actionId) => {
  const cmd = getLiveAiCommandCenter();
  const action = cmd.priorityActions.find((a) => a.id === actionId);
  if (!action) return;
  await runSingleAiAction(action);
};

window.executeAllSafeAiActions = async () => {
  const perms = getEffectivePerms();
  const cmd = getLiveAiCommandCenter();
  const eligible = cmd.priorityActions.filter((a) => {
    if (a.kind === "REORDER") return perms.canRequestPendingOrder;
    if (a.kind === "RELEASE_RESERVE" || a.kind === "REBALANCE") return perms.canManageWarehousesAndOps;
    if (a.kind === "CLEARANCE") return perms.canManageCatalog;
    if (a.kind === "SWITCH_BACKUP") return perms.canApproveOrders;
    return false;
  });
  if (!eligible.length) {
    showToast("No executable AI actions allowed or queued right now.");
    return;
  }
  let done = 0;
  for (const act of eligible.slice(0, 6)) {
    const ok = await runSingleAiAction(act);
    if (ok) done++;
  }
  showToast(`AI Autopilot executed ${done} optimization(s)!`);
};

window.executeAiCopilotAction = async (kind, payloadB64 = "") => {
  let payload = {};
  try {
    if (payloadB64) payload = JSON.parse(decodeURIComponent(payloadB64));
  } catch {}
  if (kind === "AUTO_REORDER_SWEEP") {
    await window.autoOrderSweep();
    return;
  }
  if (kind === "NAVIGATE" && payload.tab) {
    window.switchTab(payload.tab);
    return;
  }
  if (kind === "SIMULATE_WHATIF") {
    window.setWhatIfSim(payload.demandShiftPct ?? 40, payload.leadShiftDays ?? 2);
    window.switchTab("ai");
    showToast("Simulated festive demand surge active.");
    return;
  }
  await runSingleAiAction({ kind, payload });
};

// AI Invoice / Manifest / Packing Slip Extractor (Text + Optional Gemini Vision)
function renderParsedInvoiceResultsMarkup() {
  if (!aiParsedManifestRows.length) {
    return `<div class="small muted">Paste invoice lines or load the sample GRN, then click <strong>Extract Items with AI</strong>.</div>`;
  }
  const perms = getEffectivePerms();
  return [
    `<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
      <strong>${aiParsedManifestRows.length} Parsed Line Item(s)</strong>
      ${perms.canAdjustStock ? `<button type="button" class="btn btn-ok btn-xs" onclick="window.commitAllParsedInvoiceRows()">Commit All to Inventory</button>` : ""}
    </div>`,
    ...aiParsedManifestRows.map((row, idx) => `
      <div class="row-card" style="padding:9px 11px;">
        <div class="row-top">
          <div>
            <span class="status-pill ${row.matched ? "status-ok" : "status-info"}">${row.matched ? "Matched SKU" : "New SKU Draft"}</span>
            <strong>${escapeHtml(row.sku)}</strong> &middot; ${escapeHtml(row.name)}
            <div class="small muted">Qty: <strong>+${row.qty}u</strong> &middot; Unit Cost: ${escapeHtml(formatInr(row.unitCost))} &middot; HSN ${escapeHtml(row.hsnCode)} (${row.gstRatePercent}% GST)${row.batchCode ? ` &middot; Lot ${escapeHtml(row.batchCode)}` : ""}</div>
          </div>
          ${perms.canAdjustStock ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.commitParsedInvoiceRow(${idx})">${row.matched ? `Receive +${row.qty}u` : "Create & Receive"}</button>` : ""}
        </div>
      </div>`),
  ].join("");
}

function refreshInvoiceParserDom() {
  const modalOut = document.getElementById("ai-inv-results");
  if (modalOut) modalOut.innerHTML = renderParsedInvoiceResultsMarkup();
  const inlineOut = document.getElementById("ai-tab-inv-results");
  if (inlineOut) inlineOut.innerHTML = renderParsedInvoiceResultsMarkup();
}

window.openAiInvoiceModal = () => {
  const txt = document.getElementById("ai-inv-text-input");
  if (txt && !txt.value && aiInvoiceTextDraft) txt.value = aiInvoiceTextDraft;
  refreshInvoiceParserDom();
  window.openModal("ai-invoice-modal");
};

window.loadSampleInvoiceManifest = () => {
  const sample = [
    "30x OIL-SUN-15 @1890 lot B26-OIL9",
    "25 bags RICE-BAS-25 @2150 lot B26-RICE9",
    "15x TVS QR Scanner Pro ELEC-SCN-02 @3450",
    "40x Cotton Packing Apron @320",
  ].join("\n");
  aiInvoiceTextDraft = sample;
  const el1 = document.getElementById("ai-inv-text-input");
  const el2 = document.getElementById("ai-tab-inv-text");
  if (el1) el1.value = sample;
  if (el2) el2.value = sample;
  window.runInvoiceManifestParse(sample);
};

window.runInvoiceManifestParse = (overrideText = null) => {
  const txt =
    overrideText !== null
      ? overrideText
      : (document.getElementById("ai-inv-text-input")?.value || document.getElementById("ai-tab-inv-text")?.value || aiInvoiceTextDraft);
  aiInvoiceTextDraft = txt;
  aiParsedManifestRows = parseInvoiceOrManifestText(txt, liveItems);
  refreshInvoiceParserDom();
  showToast(aiParsedManifestRows.length ? `AI extracted ${aiParsedManifestRows.length} item(s).` : "Enter at least one invoice line.");
};

window.handleInvoicePhotoUpload = async (inputEl) => {
  const file = inputEl?.files?.[0];
  if (!file) return;
  inputEl.value = "";
  const key = getSessionGeminiKey();
  if (isDemoSession() || !key || aiMode === "builtin_math") {
    showToast("Demo/0-token mode: loading sample visual GRN extraction (add Gemini Key in Live Mode for real invoice OCR).");
    window.loadSampleInvoiceManifest();
    return;
  }
  showToast("Analyzing invoice photo with Gemini Vision...");
  try {
    const b64 = await new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result || "").split(",")[1] || "");
      reader.onerror = reject;
      reader.readAsDataURL(file);
    });
    const res = await fetch(`${GEMINI_API_BASE}/${GEMINI_WEB_MODEL}:generateContent`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify({
        contents: [
          {
            role: "user",
            parts: [
              { text: "Extract every line item from this supplier invoice as plain lines in format: '<qty>x <SKU_OR_NAME> @<unit_cost> lot <batch_if_visible>'. Return only those lines." },
              { inlineData: { mimeType: file.type || "image/jpeg", data: b64 } },
            ],
          },
        ],
        safetySettings: [
          { category: "HARM_CATEGORY_HARASSMENT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_HATE_SPEECH", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_SEXUALLY_EXPLICIT", threshold: "BLOCK_LOW_AND_ABOVE" },
          { category: "HARM_CATEGORY_DANGEROUS_CONTENT", threshold: "BLOCK_LOW_AND_ABOVE" },
        ],
      }),
    });
    const data = await res.json();
    const extracted = data?.candidates?.[0]?.content?.parts?.[0]?.text || "";
    if (!extracted.trim()) {
      showToast("Gemini Vision returned empty text; check invoice clarity.");
      return;
    }
    const el1 = document.getElementById("ai-inv-text-input");
    const el2 = document.getElementById("ai-tab-inv-text");
    if (el1) el1.value = extracted;
    if (el2) el2.value = extracted;
    window.runInvoiceManifestParse(extracted);
  } catch (e) {
    showToast(`Vision parse failed: ${e?.message || e}`);
  }
};

window.commitParsedInvoiceRow = async (idx) => {
  const row = aiParsedManifestRows[idx];
  if (!row) return;
  if (row.matched && row.matchedItemDocId) {
    await executeTransaction(row.matchedItemDocId, "Receive", row.qty, `AI Invoice GRN${row.batchCode ? ` (${row.batchCode})` : ""}`);
  } else {
    if (!requirePerm("canManageCatalog", "creating new SKUs from AI invoice")) return;
    const whName = liveHubs[0]?.name || "Mumbai Central Warehouse";
    if (isDemoSession()) {
      const docId = `item_ai_${Date.now()}_${idx}`;
      liveItems = [
        {
          docId,
          sku: row.sku,
          name: row.name,
          category: row.category,
          supplier: "Invoice Extracted Supplier",
          quantity: row.qty,
          reorderPoint: 10,
          reorderQuantity: 25,
          dailyUsageRate: 2.0,
          leadTimeDays: 3,
          unitCost: row.unitCost,
          sellingPrice: row.sellingPrice,
          reserveQuantity: 0,
          batchCode: row.batchCode || `GRN-${row.sku.slice(0, 4)}`,
          expiryDateMillis: null,
          binLocation: "A1",
          warehouseQuantities: { [whName]: row.qty },
          warehouseBins: { [whName]: "A1" },
          autoReorderEnabled: true,
          hsnCode: row.hsnCode,
          gstRatePercent: row.gstRatePercent,
          updatedAtMillis: Date.now(),
        },
        ...liveItems,
      ];
      persistDemo();
    } else {
      await addDoc(collection(db, "users", activeWorkspaceUid, "items"), {
        sku: row.sku.slice(0, 64),
        name: row.name.slice(0, 140),
        category: row.category.slice(0, 64),
        supplier: "Invoice Extracted Supplier",
        quantity: row.qty,
        reorderPoint: 10,
        reorderQuantity: 25,
        dailyUsageRate: 2.0,
        leadTimeDays: 3,
        unitCost: row.unitCost,
        sellingPrice: row.sellingPrice,
        reserveQuantity: 0,
        batchCode: row.batchCode || "",
        expiryDateMillis: null,
        binLocation: "A1",
        warehouseQuantities: { [whName]: row.qty },
        warehouseBins: { [whName]: "A1" },
        autoReorderEnabled: true,
        hsnCode: row.hsnCode.slice(0, 24),
        gstRatePercent: Number(row.gstRatePercent || 18),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    showToast(`Created SKU ${row.sku} (+${row.qty}u) via AI Invoice.`);
  }
  aiParsedManifestRows = aiParsedManifestRows.filter((_, i) => i !== idx);
  refreshInvoiceParserDom();
  renderCurrentTab();
};

window.commitAllParsedInvoiceRows = async () => {
  if (!aiParsedManifestRows.length) return;
  const snapshot = [...aiParsedManifestRows];
  for (let i = 0; i < snapshot.length; i++) {
    await window.commitParsedInvoiceRow(0);
  }
  showToast(`Committed ${snapshot.length} AI invoice line(s)!`);
};

window.addClientSmartBasket = () => {
  const bundle = computeClientSmartBasket(liveItems, liveVehicles);
  if (!bundle.lines.length) {
    showToast("No in-stock products available for AI bundle yet.");
    return;
  }
  bundle.lines.forEach((line) => {
    const live = liveItems.find((i) => i.docId === line.itemDocId);
    if (!live || live.quantity <= 0) return;
    const ex = clientCart.find((c) => c.itemDocId === line.itemDocId);
    if (ex) {
      ex.qty = Math.min(live.quantity, ex.qty + line.qty);
    } else {
      clientCart = [...clientCart, { itemDocId: live.docId, sku: live.sku, name: live.name, unitPrice: Number(live.sellingPrice || 0), qty: line.qty }];
    }
  });
  renderAppShellChrome();
  renderCurrentTab();
  showToast(`Added ${bundle.lines.length} AI-recommended SKUs to your basket!`);
};

// =====================================================================
// BARCODE SCANNER, MOVEMENTS, TEAM RBAC, SETTINGS & DELETE ACCOUNT
// =====================================================================

window.openMovementsModal = () => {
  const body = document.getElementById("movements-modal-body");
  if (!liveMovements.length) {
    body.innerHTML = `<div class="panel small muted">No stock movements recorded yet.</div>`;
  } else {
    body.innerHTML = liveMovements
      .slice(0, 80)
      .map((m) => {
        const sign = m.delta >= 0 ? `+${m.delta}` : `${m.delta}`;
        const cls = m.delta >= 0 ? "status-ok" : "status-crit";
        return `
          <div class="row-card">
            <div class="row-top">
              <div>
                <div><span class="status-pill status-info">${escapeHtml(m.type)}</span> <strong>${escapeHtml(m.sku)}</strong> &middot; ${escapeHtml(m.itemName)}</div>
                <div class="small muted">${escapeHtml(m.reason)}${m.warehouseName ? ` &middot; ${escapeHtml(m.warehouseName)}` : ""} &middot; by ${escapeHtml(m.actor)} &middot; ${escapeHtml(formatDateTime(m.timestampMillis))}</div>
              </div>
              <div style="text-align:right;">
                <span class="status-pill ${cls}">${escapeHtml(sign)}</span>
                <div class="small muted">Bal: ${m.resultingQuantity}</div>
              </div>
            </div>
          </div>`;
      })
      .join("");
  }
  window.openModal("movements-modal");
};

window.openScannerModal = (mode = "lookup") => {
  scannerTargetMode = mode;
  document.getElementById("scanner-code-input").value = "";
  const chips = (liveItems.length ? liveItems.slice(0, 6).map((i) => ({ sku: i.sku, label: i.name })) : QUICK_SAMPLE_BARCODES)
    .map((c) => `<button type="button" class="chip" onclick="document.getElementById('scanner-code-input').value=${jsAttr(c.sku)};window.submitScannedCode()">${escapeHtml(c.sku)}</button>`)
    .join("");
  document.getElementById("scanner-quick-chips").innerHTML = chips;
  window.openModal("scanner-modal");
};

window.closeScannerModal = () => {
  if (scannerTimer) { clearInterval(scannerTimer); scannerTimer = null; }
  if (scannerStream) {
    scannerStream.getTracks().forEach((t) => t.stop());
    scannerStream = null;
  }
  document.getElementById("scanner-video-wrap")?.classList.add("hidden");
  window.closeModal("scanner-modal");
};

window.startBrowserBarcodeCamera = async () => {
  const status = document.getElementById("scanner-status");
  if (!navigator.mediaDevices?.getUserMedia) {
    status.textContent = "Camera unavailable in this browser context. Enter or pick a SKU below.";
    return;
  }
  try {
    scannerStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
    const video = document.getElementById("scanner-video");
    video.srcObject = scannerStream;
    document.getElementById("scanner-video-wrap").classList.remove("hidden");
    if ("BarcodeDetector" in window) {
      const detector = new window.BarcodeDetector({ formats: ["qr_code", "ean_13", "ean_8", "code_128", "upc_a"] });
      status.textContent = "Scanning live camera feed...";
      scannerTimer = setInterval(async () => {
        try {
          const hits = await detector.detect(video);
          if (hits.length && hits[0].rawValue) {
            document.getElementById("scanner-code-input").value = hits[0].rawValue;
            window.submitScannedCode();
          }
        } catch {}
      }, 450);
    } else {
      status.textContent = "Camera preview open. This browser lacks BarcodeDetector — type the code manually below.";
    }
  } catch (e) {
    status.textContent = `Camera permission denied or unavailable (${e?.message || e}).`;
  }
};

window.submitScannedCode = () => {
  const code = (document.getElementById("scanner-code-input")?.value || "").trim().toUpperCase();
  if (!code) {
    showToast("Enter or scan a SKU / barcode.");
    return;
  }
  window.closeScannerModal();
  if (scannerTargetMode === "fill_sku") {
    document.getElementById("sku-code").value = code;
    return;
  }
  const found = liveItems.find((i) => i.sku.toUpperCase() === code);
  if (found) {
    window.switchTab("stock");
    window.openAdjustModal(found.docId);
  } else if (getEffectivePerms().canManageCatalog) {
    window.switchTab("stock");
    window.openAddSkuModal(code);
  } else {
    showToast(`Barcode '${code}' not found. Ask a Manager or Owner to register new SKUs.`);
  }
};

window.openTeamModal = () => {
  renderTeamModal();
  window.openModal("team-modal");
};

function buildTeamManagementMarkup(idPrefix = "modal") {
  const demo = isDemoSession();
  const eff = getEffectiveRole();
  const effMeta = getEffectivePerms();
  const canOwner = demo ? true : actualRole === "OWNER";
  const canViewRoster = demo ? (eff !== "EMPLOYEE" && eff !== "CLIENT") : (actualRole === "OWNER" || actualRole === "MANAGER");
  const curOrg = demo ? demoOrgName : (workspaceProfile.organizationName || getWorkspaceTitle());

  const parts = [];
  if (demo) {
    parts.push(`<div class="role-notice">DEMO SIMULATION: Switch roles, preview Client storefront, or test inviting teammates via simulated email without touching Firebase.</div>`);
    parts.push(`
      <div class="row-card">
        <div class="small" style="font-weight:700;">Demo Perspective Switcher</div>
        <div class="row-actions">${["OWNER", "MANAGER", "EMPLOYEE", "CLIENT"].map((r) => `<button type="button" class="chip ${demoRole === r ? "active" : ""}" onclick="window.setDemoRole('${r}');if(document.getElementById('team-modal')?.classList.contains('open'))window.openTeamModal()">${rolePermissions(r, true).label}</button>`).join("")}</div>
      </div>`);
  }

  parts.push(`
    <div class="row-card">
      <div class="small" style="font-weight:700;color:var(--mint);">Active Mode: ${escapeHtml(effMeta.label)}</div>
      <div class="small muted">${escapeHtml(effMeta.subtitle)}</div>
    </div>`);

  if (!demo && currentUser) {
    const activeShared = sharedWorkspaces.filter((w) => w.status === "ACTIVE" && w.ownerUid !== currentUser.uid);
    parts.push(`
      <div class="row-card">
        <div class="small" style="font-weight:700;">Switch Workspace</div>
        <button type="button" class="btn ${activeWorkspaceUid === currentUser.uid ? "btn-primary" : "btn-secondary"} btn-sm" onclick="window.switchWorkspace(${jsAttr(currentUser.uid)})">
          My Organization (Owner)
        </button>
        ${activeShared.map((w) => `<button type="button" class="btn ${activeWorkspaceUid === w.ownerUid ? "btn-primary" : "btn-secondary"} btn-sm" onclick="window.switchWorkspace(${jsAttr(w.ownerUid)})">${escapeHtml(w.organizationName || w.ownerName || "Partner")} (${escapeHtml(w.role)})</button>`).join("") || `<div class="small muted">No external organizations shared with your Google email yet.</div>`}
      </div>`);

    if (actualRole === "OWNER") {
      parts.push(`
        <div class="row-card">
          <div class="small" style="font-weight:700;">Owner UI Mode Preview</div>
          <div class="row-actions">${["OWNER", "MANAGER", "EMPLOYEE", "CLIENT"].map((r) => `<button type="button" class="chip ${(previewRole || "OWNER") === r ? "active" : ""}" onclick="window.setOwnerPreviewRole(${jsAttr(r)});if(document.getElementById('team-modal')?.classList.contains('open'))window.openTeamModal()">${rolePermissions(r, true).label}</button>`).join("")}</div>
        </div>`);
    }
  }

  if (canOwner && (!demo || demoRole === "OWNER")) {
    const orgInId = `${idPrefix}-team-org-in`;
    const emailInId = `${idPrefix}-team-inv-email`;
    const nameInId = `${idPrefix}-team-inv-name`;
    const roleInId = `${idPrefix}-team-inv-role`;
    const sendCbId = `${idPrefix}-team-inv-send`;
    parts.push(`
      <div class="row-card">
        <label class="field-label" for="${orgInId}">Organization Name</label>
        <div style="display:flex;gap:8px;">
          <input id="${orgInId}" value="${escapeHtml(curOrg)}" />
          <button type="button" class="btn btn-primary btn-sm" onclick="window.saveOrgName(${jsAttr(orgInId)})">Save</button>
        </div>
      </div>
      <div class="row-card">
        <div class="small" style="font-weight:800;">Invite Teammate via Email &amp; RBAC Grant</div>
        <div class="small muted">Grants zero-trust workspace access to their normalized Google email and prepares an invite email with a one-click join link.</div>
        <div class="form-grid">
          <input id="${emailInId}" type="email" placeholder="teammate@company.com" />
          <input id="${nameInId}" placeholder="Display Name (opt.)" />
        </div>
        <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
          <select id="${roleInId}" style="width:auto;">
            <option value="MANAGER">Manager</option>
            <option value="EMPLOYEE">Employee</option>
          </select>
          <label style="display:inline-flex;align-items:center;gap:6px;font-size:0.78rem;cursor:pointer;">
            <input id="${sendCbId}" type="checkbox" checked />
            <span>Open invite email preview</span>
          </label>
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-primary btn-sm" onclick="window.grantTeamMember(${jsAttr(idPrefix)},true)">Grant &amp; Invite via Email</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.grantTeamMember(${jsAttr(idPrefix)},false)">Grant Access Only</button>
        </div>
      </div>`);
  }

  if (canViewRoster) {
    parts.push(`
      <div class="row-card">
        <div class="small" style="font-weight:700;">Team Roster (${teamMembers.length})</div>
        ${teamMembers.length
          ? teamMembers
              .map((m) => {
                const isAct = m.status === "ACTIVE";
                const alt = m.role === "MANAGER" ? "EMPLOYEE" : "MANAGER";
                return `
                  <div class="row-card" style="background:var(--glass-subtle);">
                    <div class="row-top">
                      <div>
                        <strong>${escapeHtml(m.displayName || m.email)}</strong>
                        <div class="small muted">${escapeHtml(m.email)}</div>
                      </div>
                      <span class="status-pill ${isAct ? "status-ok" : "status-crit"}">${isAct ? escapeHtml(m.role) : "REVOKED"}</span>
                    </div>
                    ${canOwner && (!demo || demoRole === "OWNER")
                      ? `<div class="row-actions">
                          <button type="button" class="btn btn-primary btn-xs" onclick="window.openTeamInviteEmail(${jsAttr(m.email)},${jsAttr(m.displayName)},${jsAttr(m.role)})">Email Invite</button>
                          <button type="button" class="btn btn-secondary btn-xs" onclick="window.copyTeamInviteLink(${jsAttr(m.email)},${jsAttr(m.displayName)},${jsAttr(m.role)})">Copy Link</button>
                          <button type="button" class="btn btn-secondary btn-xs" onclick="window.changeMemberRole(${jsAttr(m.email)},${jsAttr(m.displayName)},${jsAttr(alt)})">${isAct ? `Make ${rolePermissions(alt).label}` : `Reactivate (${rolePermissions(m.role).label})`}</button>
                          ${isAct
                            ? `<button type="button" class="btn btn-danger btn-xs" onclick="window.revokeTeamMember(${jsAttr(m.email)})">Revoke</button>`
                            : `<button type="button" class="btn btn-danger btn-xs" onclick="window.removeTeamMember(${jsAttr(m.email)})">Remove</button>`}
                        </div>`
                      : ""}
                  </div>`;
              })
              .join("")
          : `<div class="small muted">No Managers or Employees added yet.</div>`}
      </div>`);
  }

  return parts.join("");
}

function renderTeamModal() {
  const body = document.getElementById("team-modal-body");
  if (!body) return;
  body.innerHTML = buildTeamManagementMarkup("modal");
}

window.saveOrgName = async (inputId = "modal-team-org-in") => {
  const el = document.getElementById(inputId) || document.getElementById("modal-team-org-in") || document.getElementById("tab-team-org-in");
  const clean = (el?.value || "").trim().slice(0, 120);
  if (!clean) return;
  if (isDemoSession()) {
    demoOrgName = clean;
    persistDemo();
    updateChrome();
    if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
    if (activeTab === "team") renderCurrentTab();
    showToast(`Organization renamed to ${clean} (Demo).`);
    return;
  }
  if (!currentUser || actualRole !== "OWNER") return;
  try {
    const batch = writeBatch(db);
    batch.set(
      doc(db, "users", activeWorkspaceUid),
      {
        uid: currentUser.uid,
        displayName: (currentUser.displayName || "").slice(0, 120),
        email: (currentUser.email || "").slice(0, 160),
        organizationName: clean,
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
    teamMembers.forEach((m) => {
      batch.update(doc(db, "users", activeWorkspaceUid, "members", m.email), { organizationName: clean, updatedAt: serverTimestamp() });
      batch.update(doc(db, "directory", m.email, "workspaces", activeWorkspaceUid), { organizationName: clean, updatedAt: serverTimestamp() });
    });
    await batch.commit();
    showToast(`Organization saved: ${clean}`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.openTeamInviteEmail = (emailRaw, displayName = "", role = "EMPLOYEE") => {
  const org = isDemoSession() ? demoOrgName : (workspaceProfile.organizationName || getWorkspaceTitle());
  const inviter = isDemoSession() ? DEMO_USER_NAME : (currentUser?.displayName || currentUser?.email || "Workspace Owner");
  const ownerUid = isDemoSession() ? "demo-local-workspace" : (activeWorkspaceUid || currentUser?.uid || "");
  const baseUrl = window.location.href.split("#")[0].split("?")[0];
  const payload = buildTeamInviteEmailPayload({
    recipientEmail: emailRaw,
    recipientName: displayName,
    role,
    orgName: org,
    inviterName: inviter,
    ownerUid,
    baseUrl,
  });
  const fullText = `To: ${payload.recipientEmail}\nSubject: ${payload.subject}\n\n${payload.body}`;
  lastInviteUrl = payload.inviteUrl;
  lastSimEmailText = fullText;

  const titleEl = document.getElementById("sim-email-title");
  const noticeEl = document.getElementById("sim-email-notice");
  const bodyEl = document.getElementById("sim-email-body");
  const copyLinkBtn = document.getElementById("sim-email-copy-link-btn");
  const mailtoBtn = document.getElementById("sim-email-mailto-btn");

  if (titleEl) titleEl.textContent = isDemoSession() ? "Simulated Team Invite Email (Demo Mode)" : `Invite ${payload.recipientEmail} via Email`;
  if (noticeEl) {
    noticeEl.textContent = isDemoSession()
      ? `DEMO SIMULATION: Ready-to-send email invite for ${payload.roleLabel} role. Sign in with Google to send real workspace invites.`
      : `Access granted for ${payload.recipientEmail} (${payload.roleLabel}). Click Open Mail App or copy the join link below.`;
  }
  if (bodyEl) bodyEl.textContent = fullText;
  if (copyLinkBtn) copyLinkBtn.classList.remove("hidden");
  if (mailtoBtn) {
    mailtoBtn.href = payload.mailtoHref;
    mailtoBtn.classList.toggle("hidden", isDemoSession());
  }
  window.openModal("sim-email-modal");
};

window.copyTeamInviteLink = async (emailRaw, displayName = "", role = "EMPLOYEE") => {
  const org = isDemoSession() ? demoOrgName : (workspaceProfile.organizationName || getWorkspaceTitle());
  const ownerUid = isDemoSession() ? "demo-local-workspace" : (activeWorkspaceUid || currentUser?.uid || "");
  const payload = buildTeamInviteEmailPayload({
    recipientEmail: emailRaw,
    recipientName: displayName,
    role,
    orgName: org,
    ownerUid,
    baseUrl: window.location.href.split("#")[0].split("?")[0],
  });
  try {
    await navigator.clipboard.writeText(payload.inviteUrl);
    showToast("Workspace join link copied.");
  } catch {
    showToast("Clipboard copy blocked by browser.");
  }
};

window.copyActiveInviteLink = async () => {
  if (!lastInviteUrl) return;
  try {
    await navigator.clipboard.writeText(lastInviteUrl);
    showToast("Join link copied.");
  } catch {
    showToast("Clipboard copy failed.");
  }
};

window.copySimEmailBody = async () => {
  const txt = lastSimEmailText || document.getElementById("sim-email-body")?.textContent || "";
  if (!txt) return;
  try {
    await navigator.clipboard.writeText(txt);
    showToast("Email text copied.");
  } catch {
    showToast("Clipboard copy failed.");
  }
};

window.grantTeamMember = async (idPrefix = "modal", forceSendEmail = null) => {
  const emailLower = normalizeEmail(document.getElementById(`${idPrefix}-team-inv-email`)?.value);
  const nameRaw = (document.getElementById(`${idPrefix}-team-inv-name`)?.value || "").trim();
  const role = normalizeRole(document.getElementById(`${idPrefix}-team-inv-role`)?.value);
  const sendCheckbox = document.getElementById(`${idPrefix}-team-inv-send`)?.checked !== false;
  const shouldEmail = forceSendEmail !== null ? Boolean(forceSendEmail) : sendCheckbox;

  if (!emailLower.includes("@") || !emailLower.includes(".")) {
    showToast("Enter a valid Google email.");
    return;
  }
  const ok = await window.changeMemberRole(emailLower, nameRaw || emailLower.split("@")[0], role);
  if (ok && shouldEmail) {
    window.openTeamInviteEmail(emailLower, nameRaw, role);
  }
};

window.changeMemberRole = async (emailLowerRaw, displayName, targetRole) => {
  const emailLower = normalizeEmail(emailLowerRaw);
  const role = targetRole === "MANAGER" ? "MANAGER" : "EMPLOYEE";
  const org = isDemoSession() ? demoOrgName : (workspaceProfile.organizationName || getWorkspaceTitle());
  if (isDemoSession()) {
    const existing = teamMembers.find((m) => m.email === emailLower);
    const updated = {
      email: emailLower,
      displayName: displayName || existing?.displayName || emailLower,
      role,
      status: "ACTIVE",
      ownerUid: "demo-local-workspace",
      ownerName: DEMO_USER_NAME,
      organizationName: org,
      updatedAtMillis: Date.now(),
    };
    teamMembers = existing ? teamMembers.map((m) => (m.email === emailLower ? updated : m)) : [...teamMembers, updated];
    persistDemo();
    if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
    if (activeTab === "team") renderCurrentTab();
    renderAppShellChrome();
    showToast(`Granted ${role} to ${emailLower} (Demo).`);
    return true;
  }
  if (!currentUser || actualRole !== "OWNER") return false;
  if (emailLower === normalizeEmail(currentUser.email)) {
    showToast("You are already the workspace Owner.");
    return false;
  }
  try {
    const existing = teamMembers.find((m) => m.email === emailLower);
    const createdAtVal = existing?.createdAt || serverTimestamp();
    const ownerName = (currentUser.displayName || currentUser.email || "").slice(0, 120);
    const cleanOrg = String(org || "").slice(0, 120);
    const cleanName = String(displayName || emailLower.split("@")[0] || emailLower).slice(0, 120);
    const batch = writeBatch(db);
    batch.set(doc(db, "users", activeWorkspaceUid, "members", emailLower), {
      email: emailLower,
      displayName: cleanName,
      role,
      status: "ACTIVE",
      ownerUid: activeWorkspaceUid,
      ownerName,
      organizationName: cleanOrg,
      grantedByUid: activeWorkspaceUid,
      createdAt: createdAtVal,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(db, "directory", emailLower, "workspaces", activeWorkspaceUid), {
      ownerUid: activeWorkspaceUid,
      ownerName,
      organizationName: cleanOrg,
      memberEmail: emailLower,
      role,
      status: "ACTIVE",
      createdAt: createdAtVal,
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
    showToast(`Granted ${role} access to ${emailLower}.`);
    return true;
  } catch (e) {
    showToast(`Failed: ${e?.message || e}`);
    return false;
  }
};

window.revokeTeamMember = async (emailLowerRaw) => {
  const emailLower = normalizeEmail(emailLowerRaw);
  if (isDemoSession()) {
    teamMembers = teamMembers.map((m) => (m.email === emailLower ? { ...m, status: "REVOKED" } : m));
    persistDemo();
    if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
    if (activeTab === "team") renderCurrentTab();
    showToast(`Revoked ${emailLower} (Demo).`);
    return;
  }
  if (!currentUser || actualRole !== "OWNER") return;
  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "users", activeWorkspaceUid, "members", emailLower), { status: "REVOKED", updatedAt: serverTimestamp() });
    batch.update(doc(db, "directory", emailLower, "workspaces", activeWorkspaceUid), { status: "REVOKED", updatedAt: serverTimestamp() });
    await batch.commit();
    showToast(`Revoked ${emailLower}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

window.removeTeamMember = async (emailLowerRaw) => {
  const emailLower = normalizeEmail(emailLowerRaw);
  if (isDemoSession()) {
    teamMembers = teamMembers.filter((m) => m.email !== emailLower);
    persistDemo();
    if (document.getElementById("team-modal")?.classList.contains("open")) renderTeamModal();
    if (activeTab === "team") renderCurrentTab();
    renderAppShellChrome();
    showToast(`Removed ${emailLower} (Demo).`);
    return;
  }
  if (!currentUser || actualRole !== "OWNER") return;
  try {
    const batch = writeBatch(db);
    batch.delete(doc(db, "users", activeWorkspaceUid, "members", emailLower));
    batch.delete(doc(db, "directory", emailLower, "workspaces", activeWorkspaceUid));
    await batch.commit();
    showToast(`Removed ${emailLower}.`);
  } catch (e) {
    showToast(`Error: ${e?.message || e}`);
  }
};

// Settings, Terms & Account Deletion Cascade
window.openTermsModal = () => {
  document.getElementById("terms-modal-body").innerHTML = TERMS_SECTIONS.map(
    (s) => `<div class="row-card"><strong>${escapeHtml(s.title)}</strong><div class="small muted">${escapeHtml(s.body)}</div></div>`
  ).join("");
  window.openModal("terms-modal");
};

window.openSettingsModal = () => {
  const demo = isDemoSession();
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";
  const keyPreview = maskKey(getSessionGeminiKey());
  const body = document.getElementById("settings-modal-body");

  body.innerHTML = `
    <div class="row-card">
      <strong>${escapeHtml(demo ? DEMO_USER_NAME : (currentUser?.displayName || "Guest Visitor"))}</strong>
      <div class="small muted">${escapeHtml(demo ? DEMO_USER_EMAIL : (currentUser?.email || "Not signed in"))}</div>
      <div class="small" style="font-weight:700;color:var(--mint);">Workspace: ${escapeHtml(getWorkspaceTitle())} &middot; Role: ${escapeHtml(getEffectivePerms().label)}</div>
      ${currentUser ? `<div class="small mono muted">UID: ${escapeHtml(currentUser.uid)}</div>` : ""}
    </div>
    ${currentUser ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.copyUid()">Copy User ID</button>` : ""}
    ${demo ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.closeModal('settings-modal');window.handleAuthAction()">Continue with Google (Live Sync)</button>` : ""}
    ${(currentUser || demo) ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.closeModal('settings-modal');window.openTeamModal()">${demo ? "Demo Roles & Simulated Team" : "Team, Roles & Workspaces"}</button>` : ""}
    <button type="button" class="btn btn-secondary btn-sm" onclick="window.toggleTheme();window.openSettingsModal()">Theme: ${isDark ? "Slate Dark Mode (Switch to Light)" : "Daylight Light Mode (Switch to Dark)"}</button>
    ${!demo ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.closeModal('settings-modal');window.openGeminiKeyModal()">${keyPreview ? `Gemini Session Key: ${escapeHtml(keyPreview)}` : "Setup Own Gemini API Key (Optional)"}</button>` : ""}
    <button type="button" class="btn btn-secondary btn-sm" onclick="window.closeModal('settings-modal');window.openTermsModal()">Terms, Privacy &amp; Open Source</button>
    <a class="btn btn-secondary btn-sm" href="https://github.com/teerthakoduri/StockChest" target="_blank" rel="noopener">Open-Source GitHub Repo &middot; Teertha Koduri</a>
    <a class="btn btn-secondary btn-sm" href="https://www.linkedin.com/in/teertha-koduri-922333425" target="_blank" rel="noopener noreferrer">Creator LinkedIn &middot; Teertha Koduri</a>
    ${currentUser ? `<button type="button" class="btn btn-danger btn-sm" onclick="window.closeModal('settings-modal');window.openModal('delete-account-modal')">Delete Account &amp; Cloud Data</button>` : ""}
    ${currentUser ? `<button type="button" class="btn btn-danger btn-sm" onclick="window.closeModal('settings-modal');window.handleAuthAction()">Sign Out</button>` : ""}
    ${demo ? `<button type="button" class="btn btn-danger btn-sm" onclick="window.closeModal('settings-modal');window.exitDemoMode()">Exit Demo Mode</button>` : ""}`;
  window.openModal("settings-modal");
};

window.copyUid = async () => {
  if (!currentUser) return;
  try {
    await navigator.clipboard.writeText(currentUser.uid);
    showToast("User ID copied.");
  } catch {
    showToast("Clipboard copy failed.");
  }
};

window.confirmDeleteAccountAndData = async () => {
  if (!currentUser || !db || !auth) return;
  const btn = document.getElementById("confirm-delete-acct-btn");
  btn.disabled = true;
  btn.textContent = "Deleting...";
  const uid = currentUser.uid;
  const emailLower = normalizeEmail(currentUser.email);

  try {
    // 1. Delete subcollections & teammate directory pointers matching InventoryRepository.deleteAllUserCloudData
    const memSnap = await getDocs(collection(db, "users", uid, "members"));
    for (const mDoc of memSnap.docs) {
      await deleteDoc(doc(db, "directory", mDoc.id, "workspaces", uid)).catch(() => {});
      await deleteDoc(mDoc.ref);
    }

    const subcols = ["items", "movements", "orders", "warehouses", "batches", "vehicles", "backupSuppliers"];
    for (const c of subcols) {
      const snap = await getDocs(collection(db, "users", uid, c));
      for (let i = 0; i < snap.docs.length; i += 350) {
        const batch = writeBatch(db);
        snap.docs.slice(i, i + 350).forEach((d) => batch.delete(d.ref));
        await batch.commit();
      }
    }

    if (emailLower) {
      const dirSnap = await getDocs(collection(db, "directory", emailLower, "workspaces"));
      for (const d of dirSnap.docs) await deleteDoc(d.ref);
    }

    await deleteDoc(doc(db, "users", uid)).catch(() => {});
    try { sessionStorage.removeItem(GEMINI_SESSION_KEY); } catch {}
    localStorage.removeItem(`stockchest_workspace_${uid}`);

    try {
      await deleteUser(currentUser);
    } catch (authErr) {
      if (authErr?.code === "auth/requires-recent-login") {
        const provider = new GoogleAuthProvider();
        provider.setCustomParameters({ prompt: "select_account" });
        await reauthenticateWithPopup(currentUser, provider);
        await deleteUser(currentUser);
      } else {
        throw authErr;
      }
    }

    window.closeModal("delete-account-modal");
    showToast("Account and all personal Cloud Firestore data permanently deleted.");
  } catch (e) {
    showToast(`Deletion error: ${e?.message || e}`);
  } finally {
    btn.disabled = false;
    btn.textContent = "Permanently Delete";
  }
};

// =====================================================================
// SVG CHARTS & TAB RENDERING (HOME, HUBS, STOCK, AI, ORDERS & OPS)
// =====================================================================

function renderSvgHealthDonut(items) {
  const total = Math.max(1, items.length);
  const healthy = items.filter((i) => itemHealth(i) === "HEALTHY").length;
  const low = items.filter((i) => itemHealth(i) === "LOW").length;
  const crit = items.filter((i) => itemHealth(i) === "CRITICAL").length;
  const r = 36;
  const circ = 2 * Math.PI * r;
  const segH = (healthy / total) * circ;
  const segL = (low / total) * circ;
  const segC = (crit / total) * circ;
  return `
    <div style="display:flex;align-items:center;gap:16px;flex-wrap:wrap;">
      <svg width="102" height="102" viewBox="0 0 96 96" aria-label="Stock health breakdown chart">
        <defs>
          <linearGradient id="scDonutOk" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#22c55e"/><stop offset="100%" stop-color="#15803d"/></linearGradient>
          <linearGradient id="scDonutWarn" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#fbbf24"/><stop offset="100%" stop-color="#d97706"/></linearGradient>
          <linearGradient id="scDonutCrit" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#f87171"/><stop offset="100%" stop-color="#dc2626"/></linearGradient>
        </defs>
        <circle cx="48" cy="48" r="${r}" fill="none" stroke="var(--outline)" stroke-width="10" opacity="0.55" />
        <circle cx="48" cy="48" r="${r}" fill="none" stroke="url(#scDonutOk)" stroke-width="10" stroke-linecap="round" stroke-dasharray="${segH} ${circ}" transform="rotate(-90 48 48)" />
        <circle cx="48" cy="48" r="${r}" fill="none" stroke="url(#scDonutWarn)" stroke-width="10" stroke-linecap="round" stroke-dasharray="${segL} ${circ}" stroke-dashoffset="-${segH}" transform="rotate(-90 48 48)" />
        <circle cx="48" cy="48" r="${r}" fill="none" stroke="url(#scDonutCrit)" stroke-width="10" stroke-linecap="round" stroke-dasharray="${segC} ${circ}" stroke-dashoffset="-${segH + segL}" transform="rotate(-90 48 48)" />
        <text x="48" y="49" text-anchor="middle" font-size="15" font-weight="800" fill="currentColor">${items.length}</text>
        <text x="48" y="61" text-anchor="middle" font-size="7.5" font-weight="700" fill="var(--muted)">SKUs</text>
      </svg>
      <div class="small" style="display:grid;gap:6px;">
        <div><span class="status-pill status-ok">Healthy</span> <strong>${healthy}</strong> SKUs</div>
        <div><span class="status-pill status-warn">Low</span> <strong>${low}</strong> SKUs</div>
        <div><span class="status-pill status-crit">Critical</span> <strong>${crit}</strong> SKUs</div>
      </div>
    </div>`;
}

function renderSvg7DayBarChart(series, labelPrefix = "") {
  const vals = (series && series.length ? series : [0, 0, 0, 0, 0, 0, 0]).slice(0, 7);
  const maxVal = Math.max(1, ...vals);
  const w = 320;
  const h = 114;
  const bw = 30;
  const gap = 13;
  const gradId = `scBarGrad_${Math.random().toString(36).slice(2, 7)}`;
  const bars = vals
    .map((v, idx) => {
      const bh = Math.max(8, Math.round((v / maxVal) * 72));
      const x = 15 + idx * (bw + gap);
      const y = 86 - bh;
      const delay = (idx * 0.05).toFixed(2);
      return `
        <rect class="svg-bar-anim" style="animation-delay:${delay}s" x="${x}" y="${y}" width="${bw}" height="${bh}" rx="8" fill="url(#${gradId})" opacity="${0.74 + (idx % 3) * 0.09}" />
        <text x="${x + bw / 2}" y="${y - 5}" text-anchor="middle" font-size="9" font-weight="700" fill="currentColor">${v}</text>
        <text x="${x + bw / 2}" y="103" text-anchor="middle" font-size="9" font-weight="600" fill="var(--muted)">D${idx + 1}</text>`;
    })
    .join("");
  return `
    <svg viewBox="0 0 ${w} ${h}" style="width:100%;max-height:136px;" aria-label="${escapeHtml(labelPrefix)} 7-day chart">
      <defs>
        <linearGradient id="${gradId}" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#60a5fa" />
          <stop offset="100%" stop-color="#2563eb" />
        </linearGradient>
      </defs>
      <line x1="12" y1="24" x2="308" y2="24" stroke="var(--outline)" stroke-dasharray="3 4" />
      <line x1="12" y1="55" x2="308" y2="55" stroke="var(--outline)" stroke-dasharray="3 4" />
      <line x1="12" y1="86" x2="308" y2="86" stroke="var(--outline)" />
      ${bars}
    </svg>`;
}

function renderSvg12MonthSalesChart(items) {
  const baseRev = Math.max(25000, items.reduce((s, i) => s + Number(i.dailyUsageRate || 1) * Number(i.sellingPrice || 200) * 30, 0));
  const factors = [0.78, 0.82, 0.91, 0.85, 0.88, 0.84, 0.8, 0.86, 0.95, 1.18, 1.24, 1.05, 1.08, 1.12, 1.16];
  const labels = ["M1", "M2", "M3", "M4", "M5", "M6", "M7", "M8", "M9", "Oct", "Nov", "Dec", "+1M", "+2M", "+3M"];
  const pts = factors.map((f) => Math.round(baseRev * f));
  const maxV = Math.max(1, ...pts);
  const w = 520;
  const h = 138;
  const stepX = 32;
  const coords = pts.map((v, idx) => ({
    x: 22 + idx * stepX,
    y: 105 - Math.round((v / maxV) * 80),
    label: labels[idx],
    forecast: idx >= 12,
  }));
  const histCoords = coords.slice(0, 12);
  const histPath = histCoords.map((p, i) => `${i === 0 ? "M" : "L"}${p.x},${p.y}`).join(" ");
  const areaPath = `${histPath} L${histCoords[histCoords.length - 1].x},106 L${histCoords[0].x},106 Z`;
  const fcPath = coords.slice(11).map((p, i) => `${i === 0 ? "M" : "L"}${p.x},${p.y}`).join(" ");
  return `
    <svg viewBox="0 0 ${w} ${h}" style="width:100%;max-height:156px;" aria-label="12-month sales and 3-month forecast">
      <defs>
        <linearGradient id="scAreaGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="rgba(37, 99, 235, 0.28)" />
          <stop offset="100%" stop-color="rgba(37, 99, 235, 0.0)" />
        </linearGradient>
      </defs>
      <line x1="16" y1="30" x2="494" y2="30" stroke="var(--outline)" stroke-dasharray="3 4" />
      <line x1="16" y1="68" x2="494" y2="68" stroke="var(--outline)" stroke-dasharray="3 4" />
      <line x1="16" y1="106" x2="494" y2="106" stroke="var(--outline)" />
      <path d="${areaPath}" fill="url(#scAreaGrad)" />
      <path class="svg-line-anim" d="${histPath}" fill="none" stroke="var(--mint)" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" />
      <path d="${fcPath}" fill="none" stroke="var(--amber)" stroke-width="3" stroke-dasharray="5 4" stroke-linecap="round" />
      ${coords.map((p) => `<circle cx="${p.x}" cy="${p.y}" r="${p.forecast ? "4" : "3.5"}" fill="${p.forecast ? "var(--amber)" : "var(--mint)"}" stroke="#fff" stroke-width="1.2" /><text x="${p.x}" y="126" text-anchor="middle" font-size="9" font-weight="600" fill="var(--muted)">${p.label}</text>`).join("")}
    </svg>`;
}

function renderCurrentTab() {
  const stage = document.getElementById("tab-stage");
  if (!stage) return;

  if (isWelcomeSession()) {
    lastRenderedTabKey = "welcome";
    stage.innerHTML = `
      <div class="welcome-gate">
        <div>
          <span class="pill"><span class="pulse-dot"></span> Instant Walkthrough &middot; Live Cloud Ready</span>
          <h3 style="font-size:1.38rem;font-weight:800;margin-bottom:8px;">Welcome to StockChest (India Edition)</h3>
          <p class="small muted">Explore an active Indian multi-warehouse retail operation in the interactive demo, or sign in with Google to save your company's live inventory in the cloud.</p>
          <div class="welcome-gate-bullets">
            <div class="welcome-bullet-item">
              <span class="welcome-bullet-icon"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg></span>
              <div><strong>Curated Indian Retail Catalog</strong> across Rice, Atta, Cooking Oil, Thermal Printers &amp; Apparel with HSN codes &amp; GST slabs</div>
            </div>
            <div class="welcome-bullet-item">
              <span class="welcome-bullet-icon"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg></span>
              <div><strong>4 Regional Warehouses</strong> (Mumbai, Hyderabad, Bengaluru, Delhi NCR) with bin tracking &amp; stock transfers</div>
            </div>
            <div class="welcome-bullet-item">
              <span class="welcome-bullet-icon"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg></span>
              <div><strong>Owner, Manager &amp; Staff Permissions</strong> switchable live so every team role stays clear and accountable</div>
            </div>
          </div>
          <div class="row-actions">
            <button type="button" class="btn btn-primary" onclick="window.enterDemoMode()">Launch Interactive Demo</button>
            <button type="button" class="btn btn-secondary" onclick="window.handleAuthAction()">Continue with Google</button>
            <button type="button" class="btn btn-secondary btn-sm" onclick="window.openTermsModal()">Terms &amp; Privacy</button>
          </div>
        </div>
        <div class="welcome-preview-card">
          <div class="welcome-banner-frame">
            <img src="assets/welcome-logistics-3d.jpg" alt="Connected multi-hub Indian distribution network illustration" />
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <span style="font-weight:800;font-size:0.9rem;">Inside the Interactive Demo</span>
            <span class="status-pill status-info">Live Demo</span>
          </div>
          <div class="kpi-grid-2" style="margin-bottom:0;">
            <div class="kpi">
              <div class="kpi-head-row"><span>Hubs &amp; Bins</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg></span></div>
              <strong>4 Hubs</strong><small>MUM, HYD, BLR, DEL</small>
            </div>
            <div class="kpi ok">
              <div class="kpi-head-row"><span>Compliance</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg></span></div>
              <strong>&#8377;50k+</strong><small>GST &amp; e-Way Alerts</small>
            </div>
          </div>
          <div class="small muted">Edit SKUs, post stock counts, approve purchase orders, schedule inbound deliveries &amp; export reports immediately.</div>
        </div>
      </div>`;
    return;
  }

  if (isClientPreview() && !activeTab.startsWith("client_")) {
    activeTab = "client_catalog";
  } else if (!isClientPreview() && activeTab.startsWith("client_")) {
    activeTab = "home";
  }

  renderAppShellChrome();

  const nextTabKey = activeTab === "orders" ? `orders:${activeOpsSubTab}` : activeTab;
  const shouldAnimate = lastRenderedTabKey !== nextTabKey;
  lastRenderedTabKey = nextTabKey;

  let html = "";
  if (activeTab === "client_catalog") html = renderClientCatalogTab();
  else if (activeTab === "client_orders") html = renderClientOrdersTab();
  else if (activeTab === "home") html = renderHomeTab();
  else if (activeTab === "hubs") html = renderHubsTab();
  else if (activeTab === "stock") html = renderStockTab();
  else if (activeTab === "ai") html = renderAiTab();
  else if (activeTab === "gst") html = renderInAppGstTab();
  else if (activeTab === "team") html = renderTeamTab();
  else html = renderOrdersOpsTab();
  stage.innerHTML = shouldAnimate ? `<div class="tab-stage-anim">${html}</div>` : `<div>${html}</div>`;
  if (activeTab === "gst") window.updateInAppGstCalc();
}

function renderWarehouseFloorMapSvg() {
  const zones = computeCategoryZoneHealth(liveItems);
  const docks = ["D1", "D2", "D3", "D4"].map((d) => {
    const veh = liveVehicles.find((v) => Number(v.dayOffset) === 0 && v.dock === d);
    return { dock: d, veh };
  });
  const nowH = new Date().getHours();
  const zoneWidth = 112;
  const zoneBoxes = zones.slice(0, 4).map((z, idx) => {
    const x = 16 + idx * 124;
    const fill = z.status === "HEALTHY" ? "rgba(34, 197, 94, 0.16)" : z.status === "CAUTION" ? "rgba(245, 158, 11, 0.18)" : "rgba(239, 68, 68, 0.18)";
    const stroke = z.status === "HEALTHY" ? "#16a34a" : z.status === "CAUTION" ? "#d97706" : "#dc2626";
    return `
      <g>
        <rect x="${x}" y="14" width="${zoneWidth}" height="68" rx="12" fill="${fill}" stroke="${stroke}" stroke-width="1.6" />
        <text x="${x + 10}" y="33" font-size="10.5" font-weight="800" fill="currentColor">${escapeHtml(z.category.slice(0, 14))}</text>
        <text x="${x + 10}" y="49" font-size="9.5" font-weight="700" fill="${stroke}">${z.healthPercent}% Healthy</text>
        <text x="${x + 10}" y="66" font-size="9" font-weight="600" fill="var(--muted)">${z.totalSkus} SKUs · ${z.unitsOnHand}u</text>
      </g>`;
  }).join("");

  const dockBoxes = docks.map((d, idx) => {
    const x = 16 + idx * 124;
    const busy = Boolean(d.veh);
    const arrived = busy && Number(d.veh.hour || 0) <= nowH;
    const fill = busy ? (arrived ? "rgba(34, 197, 94, 0.16)" : "rgba(245, 158, 11, 0.20)") : "var(--well-bg)";
    const stroke = busy ? (arrived ? "#16a34a" : "#d97706") : "var(--outline-strong)";
    const lbl = busy ? `${String(d.veh.hour).padStart(2, "0")}:${String(d.veh.minute).padStart(2, "0")} ${arrived ? "Arrived" : "Due"}` : "Dock Open";
    return `
      <g>
        <rect x="${x}" y="98" width="${zoneWidth}" height="46" rx="10" fill="${fill}" stroke="${stroke}" stroke-width="1.4" />
        <text x="${x + 10}" y="117" font-size="10.5" font-weight="800" fill="currentColor">${d.dock} · ${busy ? escapeHtml(d.veh.plate.slice(-7)) : "Free"}</text>
        <text x="${x + 10}" y="133" font-size="9" font-weight="700" fill="${busy ? stroke : "var(--muted)"}">${escapeHtml(lbl)}</text>
      </g>`;
  }).join("");

  return `
    <svg viewBox="0 0 512 158" style="width:100%;max-height:178px;" aria-label="Warehouse category zone health and dock map">
      <rect x="4" y="4" width="504" height="150" rx="16" fill="var(--glass-subtle)" stroke="var(--outline)" />
      ${zoneBoxes || `<text x="20" y="48" font-size="11" fill="var(--muted)">Add SKUs to map category zones</text>`}
      <line x1="16" y1="90" x2="496" y2="90" stroke="var(--outline)" stroke-dasharray="4 4" />
      ${dockBoxes}
    </svg>`;
}

function canRunAiActionKind(kind, perms) {
  if (!perms) return false;
  if (kind === "RELEASE_RESERVE" || kind === "REBALANCE") return Boolean(perms.canManageWarehousesAndOps);
  if (kind === "REORDER") return Boolean(perms.canRequestPendingOrder);
  if (kind === "CLEARANCE") return Boolean(perms.canManageCatalog);
  if (kind === "SWITCH_BACKUP") return Boolean(perms.canApproveOrders);
  return false;
}

function renderAiHealthRingSvg(score) {
  const s = Math.max(0, Math.min(100, Math.round(Number(score || 0))));
  const r = 27;
  const c = 2 * Math.PI * r;
  const dash = (s / 100) * c;
  const stroke = s >= 82 ? "#16a34a" : s >= 60 ? "#d97706" : "#dc2626";
  return `
    <div style="position:relative;width:68px;height:68px;flex-shrink:0;display:grid;place-items:center;">
      <svg width="68" height="68" viewBox="0 0 68 68" aria-label="AI Supply Health Score ${s} out of 100">
        <circle cx="34" cy="34" r="${r}" fill="none" stroke="var(--outline-strong)" stroke-width="6" />
        <circle cx="34" cy="34" r="${r}" fill="none" stroke="${stroke}" stroke-width="6" stroke-linecap="round"
          stroke-dasharray="${dash.toFixed(1)} ${c.toFixed(1)}" transform="rotate(-90 34 34)" />
      </svg>
      <div style="position:absolute;text-align:center;line-height:1;">
        <strong style="font-size:1.05rem;">${s}</strong>
        <div style="font-size:0.56rem;font-weight:800;color:var(--muted);">/100</div>
      </div>
    </div>`;
}

function renderCopilotActionButtons(actions) {
  if (!Array.isArray(actions) || !actions.length) return "";
  return `
    <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;">
      ${actions.map((act) => {
        const enc = encodeURIComponent(JSON.stringify(act.payload || {}));
        return `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiCopilotAction(${jsAttr(act.kind)},${jsAttr(enc)})">${escapeHtml(act.label)}</button>`;
      }).join("")}
    </div>`;
}

function renderHomeTab() {
  const perms = getEffectivePerms();
  const cmd = getLiveAiCommandCenter();
  const totalCost = liveItems.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.unitCost || 0), 0);
  const totalGstCredit = liveItems.reduce((s, i) => s + computeTotalGstCredit(i), 0);
  const totalUnits = liveItems.reduce((s, i) => s + Number(i.quantity || 0), 0);
  const lowCount = liveItems.filter((i) => itemHealth(i) !== "HEALTHY").length;
  const critItems = liveItems.filter((i) => itemHealth(i) === "CRITICAL");
  const pendingCount = liveOrders.filter((o) => o.status === "PENDING").length;
  const openPos = liveOrders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status));
  const dailyUnits = Math.max(1, Math.round(liveItems.reduce((s, i) => s + Number(i.dailyUsageRate || 0), 0)));
  const dailySeries = [0.85, 0.92, 1.05, 0.98, 1.12, 1.2, 1.0].map((m) => Math.round(dailyUnits * m));

  const todayVehicles = liveVehicles.filter((v) => Number(v.dayOffset) === 0).sort((a, b) => a.hour - b.hour);
  const nextVeh = todayVehicles[0] || liveVehicles.slice().sort((a, b) => a.dayOffset - b.dayOffset)[0];
  const nextArrivalTxt = nextVeh ? `Next truck ${nextVeh.plate} -> Dock ${nextVeh.dock} (${formatDayMonth(nextVeh.dayOffset)} ${String(nextVeh.hour).padStart(2, "0")}:${String(nextVeh.minute).padStart(2, "0")})` : "No inbound trucks scheduled";

  const tickerText = [
    `AI Health ${cmd.healthScore}/100 (${cmd.priorityActions.length} autopilot fixes ready)`,
    critItems.length ? `${critItems.length} Critical SKU alert (${critItems[0].sku})` : "All critical thresholds covered",
    `${openPos.length} open POs (${openPos.filter(requiresEWayBill).length} e-Way Bill >= ₹50k)`,
    nextArrivalTxt,
    `${liveHubs.length} active hubs · GST Credit ${formatInrCompact(totalGstCredit)}`,
  ].join("   •   ");

  const safeCount = cmd.priorityActions.filter((a) => canRunAiActionKind(a.kind, perms)).length;
  const scoreTone = cmd.healthScore >= 82 ? "status-ok" : cmd.healthScore >= 60 ? "status-warn" : "status-crit";

  return `
    <div class="ai-spotlight-card">
      <div class="row-top">
        <div style="display:flex;align-items:center;gap:14px;min-width:240px;flex:1;">
          ${renderAiHealthRingSvg(cmd.healthScore)}
          <div>
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:4px;">
              <span class="ai-insight-chip"><span class="pulse-dot"></span> AI Supply Brain</span>
              <span class="status-pill ${scoreTone}">${escapeHtml(cmd.statusLabel)}</span>
              <span class="small muted">${escapeHtml(getWorkspaceTitle())}</span>
            </div>
            <div style="font-size:0.88rem;font-weight:700;line-height:1.4;">${escapeHtml(cmd.executiveBrief)}</div>
          </div>
        </div>
        <div class="row-actions">
          ${safeCount > 0 ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.executeAllSafeAiActions()">Execute All Safe AI (${safeCount})</button>` : ""}
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.switchTab('ai')">AI Command Center</button>
          ${perms.canAdjustStock ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.openAiInvoiceModal()">AI Parse Invoice</button>` : ""}
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.openScannerModal('lookup')">Scan SKU</button>
        </div>
      </div>

      ${cmd.priorityActions.length ? `
        <div class="row-list">
          ${cmd.priorityActions.slice(0, 3).map((act) => {
            const uCls = act.urgency === "CRITICAL" ? "status-crit" : act.urgency === "HIGH" ? "status-warn" : "status-info";
            const canAct = canRunAiActionKind(act.kind, perms);
            return `
              <div class="ai-action-card">
                <div style="flex:1;min-width:200px;">
                  <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                    <span class="status-pill ${uCls}">${escapeHtml(act.urgency)}</span>
                    <strong>${escapeHtml(act.title)}</strong>
                    <span class="info-tag">${escapeHtml(act.metricsLabel)}</span>
                  </div>
                  <div class="small muted" style="margin-top:3px;">${escapeHtml(act.detail)}</div>
                </div>
                <div class="row-actions">
                  ${canAct
                    ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiActionById(${jsAttr(act.id)})">Execute AI Fix</button>`
                    : `<span class="small muted">Manager+ action</span>`}
                </div>
              </div>`;
          }).join("")}
        </div>` : `<div class="small" style="color:var(--mint);font-weight:700;">&check; Autonomous AI reports zero urgent replenishment, reserve, or transfer bottlenecks right now.</div>`}
    </div>

    <div class="ticker-strip">
      <span class="pulse-dot"></span>
      <div class="bulletin-marquee-wrap">
        <div class="bulletin-marquee-track">
          <span>${escapeHtml(tickerText)}</span>
          <span aria-hidden="true">${escapeHtml(tickerText)}</span>
        </div>
      </div>
    </div>

    <div class="kpi-grid-4">
      <div class="kpi">
        <div class="kpi-head-row"><span>Stock Valuation (INR)</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M6 3h12"/><path d="M6 8h12"/><path d="m6 13 8.5 8"/><path d="M6 13h3a4 4 0 0 0 0-8"/></svg></span></div>
        <strong>${escapeHtml(formatInrCompact(totalCost))}</strong><small>GST Credit: ${escapeHtml(formatInrCompact(totalGstCredit))}</small>
      </div>
      <div class="kpi ${lowCount > 0 ? "crit" : "ok"}">
        <div class="kpi-head-row"><span>Low / Critical SKUs</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg></span></div>
        <strong>${lowCount}</strong><small>${critItems.length} critical right now</small>
      </div>
      <div class="kpi ${pendingCount > 0 ? "warn" : "ok"}">
        <div class="kpi-head-row"><span>Pending POs &amp; Orders</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg></span></div>
        <strong>${pendingCount}</strong><small>${openPos.length} open POs · ${clientOrders.filter((c) => c.statusStep < 3).length} client orders</small>
      </div>
      <div class="kpi ok">
        <div class="kpi-head-row"><span>Units On Hand</span><span class="kpi-icon-badge"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/></svg></span></div>
        <strong>${totalUnits}</strong><small>+ ${liveItems.reduce((s, i) => s + Number(i.reserveQuantity || 0), 0)} reserve units</small>
      </div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <h4>Warehouse Zone Health &amp; Dock Bay Floor Map</h4>
        <div class="row-actions">
          <span class="status-pill status-ok">&ge;80% Healthy</span>
          <span class="status-pill status-warn">60–79% Caution</span>
          <span class="status-pill status-crit">&lt;60% Critical</span>
          <button type="button" class="btn btn-secondary btn-xs" onclick="window.navigateShell('orders:inbound')">Fleet Map</button>
        </div>
      </div>
      ${renderWarehouseFloorMapSvg()}
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Stock Health Breakdown</h4><span class="small muted">${liveItems.length} total SKUs</span></div>
        ${renderSvgHealthDonut(liveItems)}
      </div>
      <div class="panel">
        <div class="panel-head"><h4>7-Day Demand Trajectory (Units)</h4><span class="small muted">~${dailyUnits}u/day burn</span></div>
        ${renderSvg7DayBarChart(dailySeries, "Home overview")}
      </div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Today's Hub Allocation</h4><span class="small muted">${liveHubs.length} hubs</span></div>
        <div class="row-list">
          ${liveHubs.slice(0, 4).map((h) => {
            const units = liveItems.reduce((s, i) => s + Number(i.warehouseQuantities?.[h.name] || 0), 0);
            return `<div class="row-card" style="padding:8px 10px;"><div class="row-top"><strong>${escapeHtml(h.name)}</strong><span class="small muted">${units} units &middot; Bins: ${escapeHtml(h.binsCsv)}</span></div></div>`;
          }).join("") || `<div class="small muted">No hubs created yet.</div>`}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h4>Needs Immediate Attention</h4><span class="small muted">Top critical / reserve alerts</span></div>
        <div class="row-list">
          ${critItems.slice(0, 4).map((i) => `
            <div class="row-card" style="padding:8px 10px;">
              <div class="row-top">
                <div>
                  <strong>${escapeHtml(i.sku)}</strong> &middot; ${escapeHtml(i.name)}
                  <div class="small muted">${i.quantity}u left (${daysOfCover(i)}d cover) &middot; Reserve: ${i.reserveQuantity || 0}u</div>
                </div>
                <div class="row-actions">
                  ${perms.canManageWarehousesAndOps && (i.reserveQuantity || 0) > 0 ? `<button type="button" class="btn btn-warn btn-xs" onclick="window.releaseReserve(${jsAttr(i.docId)})">Release Reserve</button>` : ""}
                  <button type="button" class="btn btn-primary btn-xs" onclick="window.openAdjustModal(${jsAttr(i.docId)})">Adjust</button>
                </div>
              </div>
            </div>`).join("") || `<div class="small muted">Everything is well above critical levels!</div>`}
        </div>
      </div>
    </div>`;
}

function renderHubsTab() {
  const perms = getEffectivePerms();
  const cmd = getLiveAiCommandCenter();
  const totalBins = liveHubs.reduce((s, h) => s + parsedBins(h.binsCsv).length, 0);
  const totalUnits = liveItems.reduce((s, i) => s + Object.values(i.warehouseQuantities || {}).reduce((a, b) => a + Number(b || 0), 0), 0);
  const openIds = new Set(liveOrders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status)).map((o) => o.itemDocId));
  const suggestions = liveItems.filter((i) => i.quantity <= i.reorderPoint || daysOfCover(i) <= i.leadTimeDays + 3);

  return `
    <div class="kpi-grid-4">
      <div class="kpi"><span>Active Hubs</span><strong>${liveHubs.length}</strong></div>
      <div class="kpi ok"><span>Rack Bins</span><strong>${totalBins}</strong></div>
      <div class="kpi"><span>Hub Units</span><strong>${totalUnits}</strong></div>
      <div class="kpi warn"><span>FIFO Batches</span><strong>${liveBatches.length}</strong></div>
    </div>

    <div class="ai-spotlight-card">
      <div class="row-top">
        <div>
          <span class="ai-insight-chip"><span class="pulse-dot"></span> AI Cross-Hub Rebalance Optimizer</span>
          <div class="small muted" style="margin-top:4px;">Detects hubs carrying surplus buffer while another hub drops to &le;2 units, eliminating unnecessary supplier POs.</div>
        </div>
      </div>
      ${cmd.crossHubTransfers.length ? `
        <div class="row-list">
          ${cmd.crossHubTransfers.slice(0, 4).map((tr) => `
            <div class="ai-action-card">
              <div>
                <strong>${escapeHtml(tr.sku)}</strong> &middot; ${escapeHtml(tr.itemName)}
                <div class="small muted">${escapeHtml(tr.fromHub)} (${tr.fromQty}u surplus) &rarr; <strong>${escapeHtml(tr.toHub)}</strong> (${tr.toQty}u) &middot; Bin ${escapeHtml(tr.destBin)} &middot; Saves <strong>${escapeHtml(formatInrCompact(tr.savingEstimate))}</strong></div>
              </div>
              ${perms.canManageWarehousesAndOps
                ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiTransfer(${jsAttr(tr.itemDocId)},${jsAttr(tr.fromHub)},${jsAttr(tr.toHub)},${tr.qty},${jsAttr(tr.destBin)})">Apply AI Transfer (+${tr.qty}u)</button>`
                : `<span class="small muted">Manager+ action</span>`}
            </div>`).join("")}
        </div>` : `<div class="small" style="color:var(--mint);font-weight:700;">&check; Multi-hub inventory is balanced across all active zones — zero emergency transfers needed.</div>`}
    </div>

    ${perms.canManageWarehousesAndOps ? `
      <div class="filter-row">
        <button type="button" class="btn ${expandedHubSection === "add_hub" ? "btn-primary" : "btn-secondary"} btn-sm" onclick="window.toggleHubPanel('add_hub')">+ Add Hub (Indian Presets)</button>
        <button type="button" class="btn ${expandedHubSection === "transfer" ? "btn-primary" : "btn-secondary"} btn-sm" onclick="window.toggleHubPanel('transfer')">Inter-Warehouse Transfer</button>
        <button type="button" class="btn ${expandedHubSection === "batch" ? "btn-primary" : "btn-secondary"} btn-sm" onclick="window.toggleHubPanel('batch')">+ Add FIFO Lot</button>
      </div>` : ""}

    ${expandedHubSection === "add_hub" && perms.canManageWarehousesAndOps ? `
      <div class="panel" style="margin-bottom:12px;">
        <div class="panel-head"><h4>Add Warehouse &amp; Rack Bins</h4></div>
        <div class="filter-row">
          ${INDIAN_HUB_PRESETS.map((p) => `<button type="button" class="chip" onclick="window.applyHubPreset('${escapeHtml(p.code)}')">${escapeHtml(p.shortLabel)}</button>`).join("")}
        </div>
        <div class="form-grid-3">
          <div><label class="field-label" for="wh-name-in">Warehouse Name *</label><input id="wh-name-in" placeholder="Mumbai Bhiwandi Hub" /></div>
          <div><label class="field-label" for="wh-code-in">Short Code</label><input id="wh-code-in" placeholder="MUM-01" /></div>
          <div><label class="field-label" for="wh-bins-in">Bins (comma-separated)</label><input id="wh-bins-in" value="A1, A2, B1, C1" /></div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.createWarehouse()">Create Hub</button>
      </div>` : ""}

    ${expandedHubSection === "transfer" && perms.canManageWarehousesAndOps ? `
      <div class="panel" style="margin-bottom:12px;">
        <div class="panel-head"><h4>Inter-Warehouse Stock Transfer</h4></div>
        <div class="form-grid-3">
          <div>
            <label class="field-label" for="xfer-sku-sel">SKU</label>
            <select id="xfer-sku-sel">${liveItems.map((i) => `<option value="${escapeHtml(i.docId)}">${escapeHtml(i.sku)} — ${escapeHtml(i.name)} (${i.quantity}u)</option>`).join("")}</select>
          </div>
          <div>
            <label class="field-label" for="xfer-from-sel">From Hub</label>
            <select id="xfer-from-sel">${liveHubs.map((h) => `<option value="${escapeHtml(h.name)}">${escapeHtml(h.name)}</option>`).join("")}</select>
          </div>
          <div>
            <label class="field-label" for="xfer-to-sel">To Hub</label>
            <select id="xfer-to-sel">${liveHubs.slice().reverse().map((h) => `<option value="${escapeHtml(h.name)}">${escapeHtml(h.name)}</option>`).join("")}</select>
          </div>
        </div>
        <div class="form-grid">
          <div><label class="field-label" for="xfer-qty-in">Quantity</label><input id="xfer-qty-in" type="number" min="1" value="5" /></div>
          <div><label class="field-label" for="xfer-bin-in">Destination Bin</label><input id="xfer-bin-in" value="A1" /></div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.executeTransfer()">Transfer Stock</button>
      </div>` : ""}

    ${expandedHubSection === "batch" && perms.canManageWarehousesAndOps ? `
      <div class="panel" style="margin-bottom:12px;">
        <div class="panel-head"><h4>Add Perishable / FIFO Batch Lot</h4></div>
        <div class="form-grid">
          <div>
            <label class="field-label" for="bat-sku-sel">SKU</label>
            <select id="bat-sku-sel">${liveItems.map((i) => `<option value="${escapeHtml(i.docId)}">${escapeHtml(i.sku)} — ${escapeHtml(i.name)}</option>`).join("")}</select>
          </div>
          <div><label class="field-label" for="bat-code-in">Batch Code *</label><input id="bat-code-in" placeholder="B26-LOT1" /></div>
        </div>
        <div class="form-grid">
          <div><label class="field-label" for="bat-qty-in">Lot Qty</label><input id="bat-qty-in" type="number" min="1" value="20" /></div>
          <div><label class="field-label" for="bat-exp-in">Expires in Days (opt.)</label><input id="bat-exp-in" type="number" min="0" placeholder="14" /></div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.addFifoBatch()">Save Lot</button>
      </div>` : ""}

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Warehouses &amp; Rack Zones</h4><span class="small muted">Tap to expand SKUs</span></div>
        <div class="row-list">
          ${liveHubs.map((h) => {
            const hubSkus = liveItems.filter((i) => (i.warehouseQuantities?.[h.name] || 0) > 0 || i.warehouseBins?.[h.name]);
            const hubUnits = liveItems.reduce((s, i) => s + Number(i.warehouseQuantities?.[h.name] || 0), 0);
            const isOpen = expandedHubIds.has(h.docId);
            return `
              <div class="row-card">
                <div class="row-top">
                  <div style="cursor:pointer;flex:1;" onclick="window.toggleHubExpand(${jsAttr(h.docId)})">
                    <strong>${escapeHtml(h.name)}</strong> ${h.code ? `<span class="status-pill status-info">${escapeHtml(h.code)}</span>` : ""}
                    <div class="small muted">${hubUnits} units across ${hubSkus.length} SKUs &middot; Bins: ${escapeHtml(h.binsCsv || "None")}</div>
                  </div>
                  <div class="row-actions">
                    ${perms.canManageWarehousesAndOps ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.editHubBinsPrompt(${jsAttr(h.docId)})">Bins</button>` : ""}
                    <button type="button" class="btn btn-primary btn-xs" onclick="window.filterStockByHub(${jsAttr(h.name)})">Filter Stock</button>
                  </div>
                </div>
                ${isOpen ? `<div class="row-list" style="margin-top:6px;">${hubSkus.map((i) => `<div class="small"><strong>${escapeHtml(i.sku)}</strong> (${escapeHtml(binForWarehouse(i, h.name) || "-")}) : <strong>${i.warehouseQuantities?.[h.name] || 0}</strong> units</div>`).join("") || `<div class="small muted">No SKUs assigned yet.</div>`}</div>` : ""}
              </div>`;
          }).join("") || `<div class="small muted">No warehouses added yet.</div>`}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h4>FIFO Batches &amp; Clearance</h4><span class="small muted">${liveBatches.length} active lots</span></div>
        <div class="row-list">
          ${liveBatches.map((b) => {
            const exp = daysUntilExpiry(b.expiryDateMillis);
            const expBadge = exp === null ? `<span class="status-pill status-info">No exp</span>` : exp <= 0 ? `<span class="status-pill status-crit">Expired</span>` : exp <= 10 ? `<span class="status-pill status-warn">${exp}d left</span>` : `<span class="status-pill status-ok">${exp}d left</span>`;
            const showClr = perms.canManageCatalog && exp !== null && exp <= 10;
            return `
              <div class="row-card">
                <div class="row-top">
                  <div>
                    <strong>${escapeHtml(b.code)}</strong> &middot; ${escapeHtml(b.sku)} (${b.quantity}u)
                    <div class="small muted">${escapeHtml(b.itemName)}</div>
                  </div>
                  <div class="row-actions">
                    ${expBadge}
                    ${showClr ? `<button type="button" class="btn btn-warn btn-xs" onclick="window.applyClearance(${jsAttr(b.itemDocId)},20)">-20% Clearance</button>` : ""}
                  </div>
                </div>
              </div>`;
          }).join("") || `<div class="small muted">No batches recorded.</div>`}
        </div>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head"><h4>Lead-Time Reorder Suggestions</h4><span class="small muted">ceil(rate &times; (lead + 7) + min &minus; qty)</span></div>
      <div class="row-list">
        ${suggestions.map((i) => {
          const sug = computeSuggestedReorderQty(i);
          const hasOpen = openIds.has(i.docId);
          return `
            <div class="row-card">
              <div class="row-top">
                <div>
                  <strong>${escapeHtml(i.sku)}</strong> &middot; ${escapeHtml(i.name)}
                  <div class="small muted">${i.quantity}u on hand (${daysOfCover(i)}d cover, lead ${i.leadTimeDays}d) &middot; Suggested order: <strong>${sug}u</strong> (${escapeHtml(formatInr(sug * i.unitCost))})</div>
                </div>
                <div class="row-actions">
                  ${hasOpen ? `<span class="status-pill status-ok">PO Open</span>` : `<button type="button" class="btn btn-primary btn-xs" onclick="window.createManualPo(${jsAttr(i.docId)},${sug},'Lead-time suggestion')">Draft PO (+${sug})</button>`}
                </div>
              </div>
            </div>`;
        }).join("") || `<div class="small muted">All SKUs have healthy runway past lead time.</div>`}
      </div>
    </div>`;
}

// Stock Tab Controls
window.setStockSearch = (val) => {
  stockSearch = val;
  const listEl = document.getElementById("stock-list-container");
  if (listEl) listEl.innerHTML = renderStockListHtml(getEffectivePerms());
  else renderCurrentTab();
};
window.setStockStatusFilter = (f) => { statusFilter = f; renderCurrentTab(); };
window.setStockCategoryFilter = (c) => { categoryFilter = c; renderCurrentTab(); };
window.setStockWarehouseFilter = (w) => { selectedWarehouseFilter = w; renderCurrentTab(); };
window.setStockSort = (s) => {
  if (sortBy === s) sortAsc = !sortAsc;
  else { sortBy = s; sortAsc = true; }
  renderCurrentTab();
};
window.toggleQuickEntry = () => { quickEntryOpen = !quickEntryOpen; renderCurrentTab(); };
window.runQuickEntry = async () => {
  const id = document.getElementById("qe-sku-sel")?.value;
  const type = document.getElementById("qe-type-sel")?.value || "Sale";
  const qty = Math.max(1, Math.trunc(Number(document.getElementById("qe-qty-in")?.value || 1)));
  if (!id) return;
  await executeTransaction(id, type, qty, `Quick entry ${type}`);
};

function renderStockListHtml(perms) {
  const cmd = getLiveAiCommandCenter();
  const q = stockSearch.trim().toLowerCase();
  const filtered = liveItems.filter((i) => {
    const matchText =
      !q ||
      i.sku.toLowerCase().includes(q) ||
      i.name.toLowerCase().includes(q) ||
      i.supplier.toLowerCase().includes(q) ||
      i.category.toLowerCase().includes(q) ||
      (i.hsnCode || "").toLowerCase().includes(q) ||
      (i.binLocation || "").toLowerCase().includes(q) ||
      Object.values(i.warehouseBins || {}).some((b) => String(b).toLowerCase().includes(q));
    if (!matchText) return false;
    if (selectedWarehouseFilter !== "All" && i.warehouseQuantities?.[selectedWarehouseFilter] == null) return false;
    if (categoryFilter !== "All" && i.category !== categoryFilter) return false;
    if (statusFilter === "Low / Out") return itemHealth(i) !== "HEALTHY";
    if (statusFilter === "Critical") return itemHealth(i) === "CRITICAL";
    if (statusFilter === "Expiring <=14d") {
      const e = daysUntilExpiry(i.expiryDateMillis);
      return e !== null && e <= 14;
    }
    if (statusFilter === "Auto-Reorder") return i.autoReorderEnabled;
    return true;
  });

  const sorted = [...filtered].sort((a, b) => {
    let cmp = 0;
    if (sortBy === "priority") {
      const rank = { CRITICAL: 0, LOW: 1, HEALTHY: 2 };
      cmp = rank[itemHealth(a)] - rank[itemHealth(b)] || daysOfCover(a) - daysOfCover(b);
    } else if (sortBy === "cover") cmp = daysOfCover(a) - daysOfCover(b);
    else if (sortBy === "stock") cmp = a.quantity - b.quantity;
    else if (sortBy === "name") cmp = a.name.localeCompare(b.name);
    else if (sortBy === "price") cmp = a.sellingPrice - b.sellingPrice;
    else cmp = a.sku.localeCompare(b.sku);
    return sortAsc ? cmp : -cmp;
  });

  return (
    sorted
      .map((i) => {
        const h = itemHealth(i);
        const pillCls = h === "HEALTHY" ? "status-ok" : h === "LOW" ? "status-warn" : "status-crit";
        const barCls = h === "CRITICAL" ? "crit" : h === "LOW" ? "warn" : "";
        const pct = Math.min(100, Math.round((i.quantity / Math.max(1, i.reorderPoint * 2.5)) * 100));
        const exp = daysUntilExpiry(i.expiryDateMillis);
        const ins = cmd.skuInsights?.[i.docId];
        const canFix = ins && ins.actionKind && ins.actionKind !== "NONE" && canRunAiActionKind(ins.actionKind, perms);
        const encPayload = ins?.payload ? encodeURIComponent(JSON.stringify(ins.payload)) : "";
        const whBadges = Object.entries(i.warehouseQuantities || {})
          .map(([wh, qty]) => `<span class="info-tag">${escapeHtml(wh.split(" ")[0])}(${escapeHtml(binForWarehouse(i, wh) || "-")}) : ${qty}</span>`)
          .join("");
        return `
          <div class="row-card">
            <div class="row-top">
              <div>
                <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                  <span class="status-pill ${pillCls}">${h}</span>
                  <strong>${escapeHtml(i.sku)}</strong> &middot; <strong>${escapeHtml(i.name)}</strong>
                  ${i.autoReorderEnabled ? `<span class="status-pill status-info">Auto-PO</span>` : ""}
                  ${i.hsnCode ? `<span class="info-tag">HSN ${escapeHtml(i.hsnCode)}</span>` : ""}
                  ${exp !== null && exp <= 14 ? `<span class="status-pill status-warn">${exp <= 0 ? "Expired" : `${exp}d exp`}</span>` : ""}
                  ${ins ? `<span class="ai-insight-chip">${escapeHtml(ins.pillText)}</span>` : ""}
                </div>
                <div class="small muted" style="margin-top:3px;">
                  ${escapeHtml(i.category)} &middot; ${escapeHtml(i.supplier)} &middot; <strong>${daysOfCover(i)}d cover</strong> &middot; Min ${i.reorderPoint}u &middot; Cost ${escapeHtml(formatInr(i.unitCost))} &middot; MRP ${escapeHtml(formatInr(i.sellingPrice))} (GST ${i.gstRatePercent ?? 18}%, Margin ${computeMarginPercent(i)}%)
                  ${i.reserveQuantity > 0 ? ` &middot; <strong>Reserve: ${i.reserveQuantity}u</strong>` : ""}
                </div>
              </div>
              <div class="row-actions">
                ${canFix ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiCopilotAction(${jsAttr(ins.actionKind)},${jsAttr(encPayload)})">${escapeHtml(ins.actionLabel)}</button>` : ""}
                <button type="button" class="btn btn-secondary btn-xs" onclick="window.quickAdjust(${jsAttr(i.docId)},-1)">-1</button>
                <strong style="min-width:44px;text-align:center;">${i.quantity}u</strong>
                <button type="button" class="btn btn-secondary btn-xs" onclick="window.quickAdjust(${jsAttr(i.docId)},1)">+1</button>
                <button type="button" class="btn btn-primary btn-xs" onclick="window.openAdjustModal(${jsAttr(i.docId)})">Adjust</button>
                ${perms.canManageCatalog ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.openEditSkuModal(${jsAttr(i.docId)})">Edit</button>` : ""}
              </div>
            </div>
            <div class="progress-track"><div class="progress-fill ${barCls}" style="width:${pct}%"></div></div>
            ${whBadges ? `<div class="filter-row" style="margin-bottom:0;">${whBadges}</div>` : ""}
          </div>`;
      })
      .join("") || `<div class="panel small muted">No matching inventory SKUs. Adjust filters or add your first SKU.</div>`
  );
}

function renderStockTab() {
  const perms = getEffectivePerms();
  const cmd = getLiveAiCommandCenter();
  const categories = ["All", ...new Set(liveItems.map((i) => i.category).filter(Boolean))];
  const hubNames = ["All", ...liveHubs.map((h) => h.name)];

  return `
    <div class="ai-spotlight-card" style="padding:12px 16px;">
      <div class="row-top">
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
          <span class="ai-insight-chip"><span class="pulse-dot"></span> AI Catalog Intelligence</span>
          <span class="small"><strong>${cmd.priorityActions.length}</strong> optimization(s) &middot; <strong>${cmd.pricingAlerts.length}</strong> pricing/margin alert(s)</span>
        </div>
        <div class="row-actions">
          ${perms.canAdjustStock ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.openAiInvoiceModal()">AI Parse Invoice / GRN</button>` : ""}
          <button type="button" class="btn btn-secondary btn-xs" onclick="window.switchTab('ai')">What-If Simulator</button>
        </div>
      </div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="row-top" style="margin-bottom:10px;">
        <div style="flex:1;min-width:210px;">
          <input id="stock-search-input" value="${escapeHtml(stockSearch)}" placeholder="Search SKU, barcode, item, supplier, HSN, or bin..." oninput="window.setStockSearch(this.value)" />
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.openScannerModal('lookup')">Scan / Find</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.toggleQuickEntry()">Quick Entry</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.openMovementsModal()">Movement Log (${liveMovements.length})</button>
          ${perms.canAdjustStock ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.openAiInvoiceModal()">AI Invoice</button>` : ""}
          ${perms.canManageCatalog ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openAddSkuModal()">+ Add SKU</button>` : ""}
        </div>
      </div>

      ${quickEntryOpen ? `
        <div class="row-card" style="margin-bottom:10px;background:var(--mint-soft-bg);">
          <div class="form-grid-3" style="margin-bottom:0;align-items:end;">
            <div>
              <label class="field-label" for="qe-sku-sel">Quick Entry SKU</label>
              <select id="qe-sku-sel">${liveItems.map((i) => `<option value="${escapeHtml(i.docId)}">${escapeHtml(i.sku)} (${i.quantity}u)</option>`).join("")}</select>
            </div>
            <div>
              <label class="field-label" for="qe-type-sel">Movement Type</label>
              <select id="qe-type-sel"><option>Sale</option><option>Receive</option><option>Damaged</option><option>Lost</option></select>
            </div>
            <div style="display:flex;gap:8px;align-items:end;">
              <div style="flex:1;"><label class="field-label" for="qe-qty-in">Units</label><input id="qe-qty-in" type="number" min="1" value="1" /></div>
              <button type="button" class="btn btn-primary btn-sm" onclick="window.runQuickEntry()">Post</button>
            </div>
          </div>
        </div>` : ""}

      <div class="filter-row">
        <span class="small muted">Status:</span>
        ${["All", "Low / Out", "Critical", "Expiring <=14d", "Auto-Reorder"].map((s) => `<button type="button" class="chip ${statusFilter === s ? "active" : ""}" onclick="window.setStockStatusFilter(${jsAttr(s)})">${escapeHtml(s)}</button>`).join("")}
      </div>
      <div class="filter-row">
        <span class="small muted">Hub:</span>
        ${hubNames.map((h) => `<button type="button" class="chip ${selectedWarehouseFilter === h ? "active" : ""}" onclick="window.setStockWarehouseFilter(${jsAttr(h)})">${escapeHtml(h)}</button>`).join("")}
      </div>
      <div class="filter-row">
        <span class="small muted">Category:</span>
        ${categories.map((c) => `<button type="button" class="chip ${categoryFilter === c ? "active" : ""}" onclick="window.setStockCategoryFilter(${jsAttr(c)})">${escapeHtml(c)}</button>`).join("")}
      </div>
      <div class="filter-row" style="margin-bottom:0;">
        <span class="small muted">Sort:</span>
        ${[
          ["priority", "Priority"],
          ["cover", "AI Cover"],
          ["stock", "Stock"],
          ["name", "Name"],
          ["price", "MRP"],
          ["sku", "SKU"],
        ].map(([k, lbl]) => `<button type="button" class="chip ${sortBy === k ? "active" : ""}" onclick="window.setStockSort(${jsAttr(k)})">${escapeHtml(lbl)}${sortBy === k ? (sortAsc ? " ↑" : " ↓") : ""}</button>`).join("")}
      </div>
    </div>

    <div id="stock-list-container" class="row-list">
      ${renderStockListHtml(perms)}
    </div>`;
}

function renderAiTab() {
  const perms = getEffectivePerms();
  const cmd = getLiveAiCommandCenter();
  const sum = aiForecastSummary || computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles, Date.now(), isDemoSession());
  const sessionKey = getSessionGeminiKey();
  const sim = cmd.whatIfSummary;
  const safeCount = cmd.priorityActions.filter((a) => canRunAiActionKind(a.kind, perms)).length;
  const scoreTone = cmd.healthScore >= 82 ? "status-ok" : cmd.healthScore >= 60 ? "status-warn" : "status-crit";

  return `
    <div class="ai-spotlight-card">
      <div class="row-top">
        <div style="display:flex;align-items:center;gap:14px;flex:1;min-width:240px;">
          ${renderAiHealthRingSvg(cmd.healthScore)}
          <div>
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:3px;">
              <h4 style="margin:0;">Autonomous AI Command Center</h4>
              <span class="status-pill ${scoreTone}">${escapeHtml(cmd.statusLabel)}</span>
            </div>
            <div class="small muted">${escapeHtml(cmd.executiveBrief)}</div>
            <div class="small muted">${escapeHtml(sum.headline)}</div>
          </div>
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-primary btn-sm" onclick="window.runAiForecast()" ${aiLoading ? "disabled" : ""}>${aiLoading ? "Analyzing..." : "Run Live AI Analysis"}</button>
          ${safeCount > 0 ? `<button type="button" class="btn btn-ok btn-sm" onclick="window.executeAllSafeAiActions()">Execute All Safe (${safeCount})</button>` : ""}
          ${!isDemoSession() ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.openGeminiKeyModal()">${sessionKey ? `Key: ${escapeHtml(maskKey(sessionKey))}` : "Own Gemini Key"}</button>` : ""}
          ${perms.canApproveOrders ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.approveAllPendingOrders()">Approve All POs</button>` : ""}
        </div>
      </div>
      <div class="filter-row" style="margin-bottom:0;">
        <span class="small muted">AI Engine Mode:</span>
        ${[
          ["both_optional", "Hybrid (Built-in + Gemini BYOK)"],
          ["builtin_math", "Built-in Math (0 tokens)"],
          ["gemini_byok", "Own Gemini Key"],
        ].map(([k, lbl]) => `<button type="button" class="chip ${aiMode === k ? "active" : ""}" onclick="window.setAiMode('${k}')">${lbl}</button>`).join("")}
      </div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <div>
          <h4>Interactive AI What-If Demand &amp; Lead-Time Simulator</h4>
          <div class="small muted">Stress-test Diwali/festive demand spikes or transport delays before stockouts happen</div>
        </div>
        <div class="row-actions">
          <button type="button" class="chip ${whatIfDemandPct === 0 && whatIfLeadShift === 0 ? "active" : ""}" onclick="window.setWhatIfSim(0,0)">Baseline</button>
          <button type="button" class="chip ${whatIfDemandPct === 45 && whatIfLeadShift === 2 ? "active" : ""}" onclick="window.setWhatIfSim(45,2)">Festive Surge (+45% / +2d)</button>
          <button type="button" class="chip ${whatIfDemandPct === 10 && whatIfLeadShift === 5 ? "active" : ""}" onclick="window.setWhatIfSim(10,5)">Supplier Delay (+10% / +5d)</button>
          <button type="button" class="chip ${whatIfDemandPct === -20 && whatIfLeadShift === 0 ? "active" : ""}" onclick="window.setWhatIfSim(-20,0)">Off-Peak (-20%)</button>
        </div>
      </div>
      <div class="sim-slider-row" style="margin-bottom:12px;">
        <div>
          <div style="display:flex;justify-content:space-between;font-size:0.78rem;font-weight:800;">
            <span>Demand Shift (%)</span>
            <span id="sim-demand-val">${whatIfDemandPct > 0 ? `+${whatIfDemandPct}%` : `${whatIfDemandPct}%`}</span>
          </div>
          <input type="range" min="-40" max="150" step="5" value="${whatIfDemandPct}"
            oninput="document.getElementById('sim-demand-val').textContent=(this.value>0?'+':'')+this.value+'%'"
            onchange="window.setWhatIfSim(this.value, ${whatIfLeadShift})" />
        </div>
        <div>
          <div style="display:flex;justify-content:space-between;font-size:0.78rem;font-weight:800;">
            <span>Supplier Lead Delay (Days)</span>
            <span id="sim-lead-val">+${whatIfLeadShift}d</span>
          </div>
          <input type="range" min="0" max="10" step="1" value="${whatIfLeadShift}"
            oninput="document.getElementById('sim-lead-val').textContent='+'+this.value+'d'"
            onchange="window.setWhatIfSim(${whatIfDemandPct}, this.value)" />
        </div>
      </div>
      <div class="kpi-grid-4" style="margin-bottom:10px;">
        <div class="kpi ${sim.simCritCount > 0 ? "crit" : "ok"}"><span>Simulated Critical SKUs</span><strong>${sim.simCritCount}</strong><small>${sim.simWarnCount} warning SKUs</small></div>
        <div class="kpi"><span>Simulated 7d Demand</span><strong>${sim.sim7DayDemand}u</strong><small>vs ${sum.projected7DaySeries.reduce((a, b) => a + b, 0)}u baseline</small></div>
        <div class="kpi warn"><span>Required PO Buffer</span><strong>${escapeHtml(formatInrCompact(sim.simPoBudget))}</strong><small>Uncovered sim reorders</small></div>
        <div class="kpi ${sim.totalRevenueAtRisk > 0 ? "crit" : "ok"}"><span>14d Revenue at Risk</span><strong>${escapeHtml(formatInrCompact(sim.totalRevenueAtRisk))}</strong><small>vs fleet delivery plan</small></div>
      </div>
      ${renderSvg7DayBarChart(whatIfDemandPct !== 0 || whatIfLeadShift !== 0 ? sim.simSeries : sum.projected7DaySeries, "What-If 7d Simulation")}
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head">
          <h4>Autonomous AI Action Queue</h4>
          <span class="small muted">${cmd.priorityActions.length} queued</span>
        </div>
        <div class="row-list">
          ${cmd.priorityActions.map((act) => {
            const uCls = act.urgency === "CRITICAL" ? "status-crit" : act.urgency === "HIGH" ? "status-warn" : "status-info";
            const canAct = canRunAiActionKind(act.kind, perms);
            return `
              <div class="ai-action-card">
                <div style="flex:1;min-width:190px;">
                  <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                    <span class="status-pill ${uCls}">${escapeHtml(act.urgency)}</span>
                    <strong>${escapeHtml(act.title)}</strong>
                    <span class="info-tag">${escapeHtml(act.metricsLabel)}</span>
                  </div>
                  <div class="small muted" style="margin-top:3px;">${escapeHtml(act.detail)}</div>
                </div>
                ${canAct ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiActionById(${jsAttr(act.id)})">Execute</button>` : ""}
              </div>`;
          }).join("") || `<div class="small muted">All stock levels, hubs, and reserves are optimal right now.</div>`}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h4>AI Margin, Pricing &amp; Anomaly Radar</h4><span class="small muted">ABC &middot; Expiry &middot; Z-score</span></div>
        <div class="kpi-grid-2" style="margin-bottom:10px;">
          <div class="kpi"><span>ABC Value (70/20/10%)</span><strong>A:${sum.abcCounts.aCount} &middot; B:${sum.abcCounts.bCount} &middot; C:${sum.abcCounts.cCount}</strong></div>
          <div class="kpi ${sum.expiryRisks.length ? "warn" : "ok"}"><span>Expiry Waste Alerts</span><strong>${sum.expiryRisks.length} SKUs</strong></div>
        </div>
        <div class="row-list">
          ${cmd.pricingAlerts.slice(0, 4).map((p) => `
            <div class="row-card" style="padding:8px 10px;">
              <div class="row-top">
                <div>
                  <span class="status-pill ${p.type === "EXPIRY_MARKDOWN" ? "status-warn" : "status-info"}">${escapeHtml(p.type)}</span>
                  <strong>${escapeHtml(p.sku)}</strong> &middot; ${escapeHtml(p.detail)}
                </div>
                ${p.type === "EXPIRY_MARKDOWN" && perms.canManageCatalog ? `<button type="button" class="btn btn-warn btn-xs" onclick="window.applyClearance(${jsAttr(p.itemDocId)},20)">-20%</button>` : ""}
              </div>
            </div>`).join("") || `<div class="small muted">&check; Margins &amp; stock turnover look healthy across all SKUs.</div>`}
          ${cmd.anomalies.slice(0, 3).map((a) => `<div class="small" style="color:var(--danger);">&bull; Z-Score Anomaly: <strong>${escapeHtml(a.sku)}</strong> ${escapeHtml(a.type)} (${a.delta}u) &mdash; ${escapeHtml(a.reason)}</div>`).join("")}
        </div>
      </div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <div>
          <h4>AI Invoice, Packing Slip &amp; GRN Manifest Extractor</h4>
          <div class="small muted">Auto-matches supplier invoices to SKUs, HSN codes, GST slabs &amp; batch lots &mdash; or scan a photo with Gemini Vision</div>
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-secondary btn-xs" onclick="window.loadSampleInvoiceManifest()">Load Sample GRN</button>
          <label class="btn btn-secondary btn-xs" style="cursor:pointer;">
            Upload Invoice Photo
            <input type="file" accept="image/*" style="display:none;" onchange="window.handleInvoicePhotoUpload(this)" />
          </label>
          <button type="button" class="btn btn-primary btn-xs" onclick="window.runInvoiceManifestParse(document.getElementById('ai-tab-inv-text')?.value)">Extract Items with AI</button>
        </div>
      </div>
      <textarea id="ai-tab-inv-text" rows="3" style="margin-bottom:10px;" placeholder="e.g. 30x OIL-SUN-15 @1890 lot B26-OIL9&#10;15x Thermal Shipping Printer @3450" oninput="aiInvoiceTextDraft=this.value">${escapeHtml(aiInvoiceTextDraft)}</textarea>
      <div id="ai-tab-inv-results" class="row-list">
        ${renderParsedInvoiceResultsMarkup()}
      </div>
    </div>

    <div class="ai-chat-panel" style="margin-bottom:14px;">
      <div class="panel-head" style="margin-bottom:0;">
        <h4>StockChest AI Action Copilot</h4>
        <span class="small muted">${isDemoSession() ? "Interactive Action Copilot (Demo)" : sessionKey && aiMode !== "builtin_math" ? "Gemini 2.5 Flash + Action Execution" : "Built-in Action Copilot (0 tokens)"}</span>
      </div>
      <div class="filter-row" style="margin-bottom:0;">
        ${[
          "What should I reorder first?",
          "Balance stock across Indian hubs",
          "Which expiry batches need clearance?",
          "Simulate Diwali festive surge impact",
          "How many e-Way Bill GST orders are open?",
        ].map((p) => `<button type="button" class="chip" onclick="window.askAiQuestion(${jsAttr(p)})">${escapeHtml(p)}</button>`).join("")}
      </div>
      <div style="display:flex;gap:8px;">
        <input id="ai-q-input" value="${escapeHtml(aiQuestionDraft)}" placeholder="Ask AI to execute reorders, balance hubs, apply clearance, or simulate demand..." oninput="aiQuestionDraft=this.value" />
        <button type="button" class="btn btn-primary btn-sm" onclick="window.askAiQuestion()">Ask AI</button>
      </div>
      <div class="row-list">
        ${aiMessages.map((m) => `
          <div class="ai-msg">
            <div class="ai-msg-head">
              <strong>You: ${escapeHtml(m.q)}</strong>
              <button type="button" class="btn btn-danger btn-xs" onclick="window.flagAiMessage(${jsAttr(m.id)})">Flag / Remove</button>
            </div>
            <div>${escapeHtml(m.a)}</div>
            ${renderCopilotActionButtons(m.actions)}
          </div>`).join("")}
      </div>
    </div>

    <div class="panel">
      <div class="panel-head"><h4>Itemized SKU Runway &amp; Reorder Tuning</h4><span class="small muted">${sum.forecasts.length} SKUs analyzed</span></div>
      <div class="row-list">
        ${sum.forecasts.map((f) => {
          const cls = f.risk === "CRITICAL" ? "status-crit" : f.risk === "WARNING" ? "status-warn" : "status-ok";
          return `
            <div class="row-card">
              <div class="row-top">
                <div>
                  <span class="status-pill ${cls}">${escapeHtml(f.risk)}</span> <strong>${escapeHtml(f.sku)}</strong> &middot; ${escapeHtml(f.itemName)}
                  <div class="small muted">Now: ${f.currentQuantity}u &middot; 7d: ${f.predicted7DayDemand}u &middot; 30d: ${f.predicted30DayDemand}u &middot; Runway: <strong>${f.daysUntilStockout}d</strong> &middot; Conf: ${f.confidencePercent}%</div>
                  <div class="small muted">${escapeHtml(f.rationale)}</div>
                </div>
                ${perms.canManageCatalog ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.applyAiRecommendation(${jsAttr(f.itemId)},${f.recommendedReorderPoint},${f.recommendedOrderQty})">Set Reorder @ ${f.recommendedReorderPoint} &amp; Queue PO (+${f.recommendedOrderQty})</button>` : ""}
              </div>
            </div>`;
        }).join("")}
      </div>
    </div>`;
}

function renderOrdersOpsTab() {
  const perms = getEffectivePerms();
  const subtabs = [
    ["pos", `Purchase Orders (${liveOrders.length})`],
    ["inbound", `Inbound & 14d Flow (${liveVehicles.length})`],
    ["reserve", "Reserve & Backup"],
    ["reports", "Reports & 12m"],
    ["stocktake", "Stocktake & JSON"],
  ];

  let body = "";
  if (activeOpsSubTab === "pos") body = renderPoSubTab(perms);
  else if (activeOpsSubTab === "inbound") body = renderInboundSubTab(perms);
  else if (activeOpsSubTab === "reserve") body = renderReserveBackupSubTab(perms);
  else if (activeOpsSubTab === "reports") body = renderReportsSubTab();
  else body = renderStocktakeJsonSubTab(perms);

  return `
    <div class="subtab-bar">
      ${subtabs.map(([k, lbl]) => `<button type="button" class="subtab-btn ${activeOpsSubTab === k ? "active" : ""}" onclick="window.switchOpsSubTab('${k}')">${escapeHtml(lbl)}</button>`).join("")}
    </div>
    ${body}`;
}

function renderPoSubTab(perms) {
  const cmd = getLiveAiCommandCenter();
  const openPos = liveOrders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status));
  const openBudget = openPos.reduce((s, o) => s + Number(o.estimatedCost || 0), 0);
  const eWayCount = openPos.filter(requiresEWayBill).length;
  const poAiActions = cmd.priorityActions.filter((a) => a.kind === "REORDER" || a.kind === "SWITCH_BACKUP");
  const stepNames = ["Placed", "Packed", "Out for delivery", "Delivered"];

  return `
    <div class="ai-spotlight-card" style="padding:13px 16px;">
      <div class="row-top">
        <div>
          <span class="ai-insight-chip"><span class="pulse-dot"></span> AI Procurement &amp; e-Way Advisor</span>
          <div class="small" style="margin-top:4px;"><strong>${poAiActions.length}</strong> AI reorder/failover trigger(s) ready &middot; <strong>${eWayCount}</strong> open PO(s) above &#8377;50,000 GST e-Way threshold</div>
        </div>
        <div class="row-actions">
          ${poAiActions.length && canRunAiActionKind(poAiActions[0].kind, perms) ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.executeAiActionById(${jsAttr(poAiActions[0].id)})">${escapeHtml(poAiActions[0].title)}</button>` : ""}
          ${perms.canAdjustStock ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.openAiInvoiceModal()">AI Parse Invoice</button>` : ""}
        </div>
      </div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="row-top">
        <div>
          <h4>Purchase Orders Pipeline</h4>
          <div class="small muted">Open PO Budget: <strong>${escapeHtml(formatInrCompact(openBudget))}</strong> (${openPos.length} open &middot; ${eWayCount} require &#8377;50,000+ e-Way Bill)</div>
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.autoOrderSweep()">Auto-Order Scan</button>
          ${perms.canApproveOrders ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.approveAllPendingOrders()">Approve All Pending</button>` : ""}
        </div>
      </div>
    </div>
    <div class="row-list" style="margin-bottom:16px;">
      ${liveOrders.map((o) => {
        const cls = o.status === "RECEIVED" ? "status-ok" : o.status === "CANCELLED" ? "status-crit" : o.status === "PENDING" ? "status-warn" : "status-info";
        return `
          <div class="row-card">
            <div class="row-top">
              <div>
                <div>
                  <span class="status-pill ${cls}">${escapeHtml(o.status)}</span>
                  <strong>${o.autoGenerated ? "AUTO #" : "PO #"}${escapeHtml(o.docId.slice(0, 6).toUpperCase())}</strong> &middot; ${escapeHtml(o.sku)} (${o.orderQuantity}u)
                  ${requiresEWayBill(o) ? `<span class="status-pill status-warn">e-Way Bill &ge; ₹50k</span>` : ""}
                </div>
                <div class="small muted">${escapeHtml(o.itemName)} &middot; Supplier: <strong>${escapeHtml(o.supplier)}</strong> &middot; Base Est: <strong>${escapeHtml(formatInr(o.estimatedCost))}</strong> &middot; ${escapeHtml(formatDateTime(o.createdAtMillis))}</div>
                <div class="small muted">${escapeHtml(o.rationale)}</div>
              </div>
              <div class="row-actions">
                ${perms.canApproveOrders && o.status === "PENDING" ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.setOrderStatus(${jsAttr(o.docId)},'APPROVED')">Approve</button>` : ""}
                ${perms.canApproveOrders && o.status === "APPROVED" ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.openDispatchPoModal(${jsAttr(o.docId)})">Email PO</button><button type="button" class="btn btn-secondary btn-xs" onclick="window.setOrderStatus(${jsAttr(o.docId)},'SENT')">Mark Sent</button>` : ""}
                ${perms.canApproveOrders && ["APPROVED", "SENT"].includes(o.status) ? `<button type="button" class="btn btn-ok btn-xs" onclick="window.receiveOrder(${jsAttr(o.docId)})">Receive (+${o.orderQuantity})</button>` : ""}
                ${perms.canApproveOrders && ["PENDING", "APPROVED"].includes(o.status) ? `<button type="button" class="btn btn-danger btn-xs" onclick="window.setOrderStatus(${jsAttr(o.docId)},'CANCELLED')">Cancel</button>` : ""}
              </div>
            </div>
          </div>`;
      }).join("") || `<div class="panel small muted">No purchase orders yet. Run Auto-Order Scan or request one from Stock.</div>`}
    </div>

    <div class="panel">
      <div class="panel-head">
        <div>
          <h4>Client Orders Fulfillment</h4>
          <div class="small muted">Orders placed via Client Storefront (${clientOrders.length} total)</div>
        </div>
        <button type="button" class="btn btn-secondary btn-xs" onclick="window.toggleClientPreview()">See Client View</button>
      </div>
      <div class="row-list">
        ${clientOrders.map((co) => {
          const st = Math.max(0, Math.min(3, Number(co.statusStep || 0)));
          const nextStep = st < 3 ? st + 1 : null;
          return `
            <div class="row-card">
              <div class="row-top">
                <div>
                  <span class="status-pill ${st === 3 ? "status-ok" : st >= 1 ? "status-info" : "status-warn"}">${stepNames[st]}</span>
                  <strong>Order #${escapeHtml(co.docId.slice(-4).toUpperCase())}</strong> &middot; ${escapeHtml(co.customerName)}
                  <div class="small muted">${escapeHtml(formatDateTime(co.placedAtMillis))} &middot; Total: <strong>${escapeHtml(formatInr(co.totalAmount))}</strong></div>
                  <div class="small muted">${co.items.map((it) => `${it.qty}x ${escapeHtml(it.name)}`).join(", ")}</div>
                </div>
                <div class="row-actions">
                  ${perms.canApproveOrders && nextStep !== null
                    ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.advanceClientOrder(${jsAttr(co.docId)})">Mark ${stepNames[nextStep]}</button>`
                    : `<span class="status-pill status-ok">Completed</span>`}
                </div>
              </div>
            </div>`;
        }).join("") || `<div class="small muted">No client orders yet. Open Client Preview to test placing one.</div>`}
      </div>
    </div>`;
}

function renderInboundSubTab(perms) {
  const cmd = getLiveAiCommandCenter();
  const flows = (aiForecastSummary?.flowProjections || computeOfflineForecastSummary(liveItems, liveMovements, liveVehicles).flowProjections);
  const gapFlows = flows.filter((f) => f.daysWithoutStock > 0).sort((a, b) => b.salesAtRisk - a.salesAtRisk);
  const byDay = Array.from({ length: 7 }, (_, d) => liveVehicles.filter((v) => Number(v.dayOffset) === d).length);
  const busiestIdx = byDay.indexOf(Math.max(0, ...byDay));
  const hourly = computeHourlyArrivals(liveVehicles, 6, 19);
  const nowHour = new Date().getHours();
  const nowMin = new Date().getMinutes();

  return `
    <div class="ai-spotlight-card" style="padding:13px 16px;">
      <div class="row-top">
        <div>
          <span class="ai-insight-chip"><span class="pulse-dot"></span> AI 14-Day Stockout Gap Optimizer</span>
          <div class="small" style="margin-top:4px;">${gapFlows.length ? `${gapFlows.length} SKU(s) face stockout gaps before scheduled fleet arrivals (${escapeHtml(formatInrCompact(cmd.whatIfSummary.totalRevenueAtRisk))} sales at risk)` : "&check; Scheduled trucks cover all SKUs across the 14-day window."}</div>
        </div>
        <div class="row-actions">
          <button type="button" class="btn btn-primary btn-xs" onclick="window.askAiGapAssist()">Ask AI How to Close Gaps</button>
          ${cmd.priorityActions.find((a) => a.kind === "RELEASE_RESERVE") && perms.canManageWarehousesAndOps ? `<button type="button" class="btn btn-warn btn-xs" onclick="window.executeAiActionById(${jsAttr(cmd.priorityActions.find((a) => a.kind === 'RELEASE_RESERVE').id)})">Release Reserve Now</button>` : ""}
        </div>
      </div>
    </div>

    <div class="kpi-grid-4">
      <div class="kpi"><span>Vehicles / Week</span><strong>${liveVehicles.length}</strong></div>
      <div class="kpi ok"><span>Peak Arrival Hour</span><strong>${escapeHtml(hourly.peak.label)}</strong><small>${hourly.peak.count} vehicle(s)</small></div>
      <div class="kpi warn"><span>Today's Docks</span><strong>${liveVehicles.filter((v) => Number(v.dayOffset) === 0).length} scheduled</strong><small>Busiest: Day +${busiestIdx}</small></div>
      <div class="kpi crit"><span>14d Stockout SKUs</span><strong>${gapFlows.length}</strong></div>
    </div>

    ${perms.canManageWarehousesAndOps ? `
      <div class="panel" style="margin-bottom:12px;">
        <div class="panel-head"><h4>Schedule Inbound Delivery Vehicle</h4></div>
        <div class="filter-row">${INDIAN_FLEET_TYPES.map((t) => `<button type="button" class="chip" onclick="window.applyFleetPreset('${escapeHtml(t)}')">${escapeHtml(t)}</button>`).join("")}</div>
        <div class="form-grid-3">
          <div><label class="field-label" for="veh-plate-in">Plate *</label><input id="veh-plate-in" placeholder="MH-04-AB-1234" /></div>
          <div><label class="field-label" for="veh-type-in">Vehicle Type</label><input id="veh-type-in" value="Eicher Canter" /></div>
          <div><label class="field-label" for="veh-sup-in">Supplier *</label><input id="veh-sup-in" placeholder="Adani Wilmar Depot" /></div>
        </div>
        <div class="form-grid-3">
          <div><label class="field-label" for="veh-day-in">Day Offset (0=Today..30)</label><input id="veh-day-in" type="number" min="0" max="30" value="1" /></div>
          <div><label class="field-label" for="veh-hour-in">Hour (0–23)</label><input id="veh-hour-in" type="number" min="0" max="23" value="10" /></div>
          <div><label class="field-label" for="veh-min-in">Minute (0–59)</label><input id="veh-min-in" type="number" min="0" max="59" value="30" /></div>
        </div>
        <div class="form-grid-3">
          <div><label class="field-label" for="veh-dock-in">Dock</label><input id="veh-dock-in" value="D1" /></div>
          <div><label class="field-label" for="veh-cargo-pairs">Cargo Pairs (SKU:QTY;...)</label><input id="veh-cargo-pairs" placeholder="OIL-SUN-15:30" /></div>
          <div><label class="field-label" for="veh-cargo-sum">Cargo Summary</label><input id="veh-cargo-sum" placeholder="30x Sunflower Oil 15L" /></div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.scheduleVehicle()">Schedule Vehicle</button>
      </div>` : ""}

    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <h4>Hourly Dock Window Distribution (06:00–19:00)</h4>
        <span class="small muted">Peak bay hour: <strong>${escapeHtml(hourly.peak.label)}</strong></span>
      </div>
      <div class="hourly-chart-grid">
        ${hourly.buckets.map((b) => {
          const pct = b.count > 0 ? Math.max(18, Math.round((b.count / hourly.maxCount) * 76)) : 4;
          const isPeak = b.count > 0 && b.hour === hourly.peak.hour;
          return `
            <div class="hourly-bar-col" title="${b.label}: ${b.count} vehicle(s)">
              <span class="small" style="font-size:0.65rem;font-weight:800;">${b.count || ""}</span>
              <div class="hourly-bar-fill ${isPeak ? "peak" : ""}" style="height:${pct}px;opacity:${b.count ? 1 : 0.28};"></div>
              <span class="small muted" style="font-size:0.62rem;">${String(b.hour).padStart(2, "0")}</span>
            </div>`;
        }).join("")}
      </div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Vehicles per Day &amp; Dock Queue</h4></div>
        ${renderSvg7DayBarChart(byDay, "Vehicles per day")}
        <div class="row-list" style="margin-top:8px;">
          ${liveVehicles.map((v) => {
            const isToday = Number(v.dayOffset) === 0;
            const arrived = isToday && (Number(v.hour) < nowHour || (Number(v.hour) === nowHour && Number(v.minute) <= nowMin));
            const statusPill = isToday
              ? `<span class="status-pill ${arrived ? "status-ok" : "status-warn"}">${arrived ? "Arrived" : "Due Today"}</span>`
              : `<span class="status-pill status-info">${escapeHtml(formatDayMonth(v.dayOffset))}</span>`;
            return `
            <div class="row-card" style="padding:9px 11px;">
              <div class="row-top">
                <div><strong>${escapeHtml(v.plate)}</strong> &middot; ${escapeHtml(v.vehicleType)} &middot; <span class="status-pill status-info">Dock ${escapeHtml(v.dock)}</span></div>
                ${statusPill}
              </div>
              <div class="small muted">${escapeHtml(formatDayMonth(v.dayOffset))} @ ${String(v.hour).padStart(2, "0")}:${String(v.minute).padStart(2, "0")} &middot; ${escapeHtml(v.supplier)} &middot; ${escapeHtml(v.cargoSummary)}</div>
            </div>`;
          }).join("") || `<div class="small muted">No vehicles scheduled.</div>`}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h4>14-Day Stockout vs Delivery Flow</h4>
          <button type="button" class="btn btn-primary btn-xs" onclick="window.askAiGapAssist()">Ask AI How to Close Gaps</button>
        </div>
        <div class="row-list">
          ${flows.slice().sort((a, b) => b.daysWithoutStock - a.daysWithoutStock).slice(0, 8).map((f) => `
            <div class="row-card" style="padding:9px 11px;">
              <div class="row-top">
                <div><strong>${escapeHtml(f.sku)}</strong> &middot; ${escapeHtml(f.itemName)}</div>
                <span class="status-pill ${f.daysWithoutStock > 0 ? "status-crit" : "status-ok"}">${f.daysWithoutStock > 0 ? `${f.daysWithoutStock}d gap` : "Covered"}</span>
              </div>
              <div class="small muted">Next Delivery: ${escapeHtml(f.nextDeliveryLabel)} &middot; Reserve Cover: ${f.reserveCoverDays.toFixed(1)}d &middot; Risk: ${escapeHtml(formatInr(f.salesAtRisk))}</div>
            </div>`).join("")}
        </div>
      </div>
    </div>`;
}

function renderReserveBackupSubTab(perms) {
  const reserveItems = liveItems.filter((i) => (i.reserveQuantity || 0) > 0 || i.quantity >= 10);
  const totalRsvUnits = liveItems.reduce((s, i) => s + Number(i.reserveQuantity || 0), 0);
  const totalRsvCost = liveItems.reduce((s, i) => s + Number(i.reserveQuantity || 0) * Number(i.unitCost || 0), 0);

  return `
    <div class="kpi-grid-4">
      <div class="kpi"><span>Reserve Value</span><strong>${escapeHtml(formatInrCompact(totalRsvCost))}</strong></div>
      <div class="kpi warn"><span>Reserve Units</span><strong>${totalRsvUnits}</strong></div>
      <div class="kpi"><span>SKUs w/ Reserve</span><strong>${liveItems.filter((i) => i.reserveQuantity > 0).length}</strong></div>
      <div class="kpi ok"><span>Backup Suppliers</span><strong>${liveBackups.length}</strong></div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Safety Reserve Vault</h4><span class="small muted">Hold or release back to floor</span></div>
        <div class="row-list">
          ${reserveItems.map((i) => `
            <div class="row-card" style="padding:9px 11px;">
              <div class="row-top">
                <div><strong>${escapeHtml(i.sku)}</strong> &middot; Floor: ${i.quantity}u &middot; <strong>Reserve: ${i.reserveQuantity || 0}u</strong></div>
                ${perms.canManageWarehousesAndOps ? `
                  <div class="row-actions">
                    ${i.reserveQuantity > 0 ? `<button type="button" class="btn btn-warn btn-xs" onclick="window.releaseReserve(${jsAttr(i.docId)})">Release</button>` : ""}
                    ${i.quantity >= 10 ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.holdTenReserve(${jsAttr(i.docId)})">Hold 10</button>` : ""}
                  </div>` : ""}
              </div>
            </div>`).join("") || `<div class="small muted">No reserve stock eligible right now.</div>`}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h4>Backup Suppliers</h4><span class="small muted">Switch open POs with 1 tap</span></div>
        ${perms.canManageWarehousesAndOps ? `
          <div class="form-grid" style="margin-bottom:8px;">
            <input id="bak-main-in" placeholder="Primary Supplier" />
            <input id="bak-name-in" placeholder="Backup Supplier Name" />
            <input id="bak-lead-in" type="number" min="1" value="2" placeholder="Lead days" />
            <input id="bak-delta-in" value="+2%" placeholder="Price delta (e.g. +2%)" />
          </div>
          <button type="button" class="btn btn-primary btn-xs" style="margin-bottom:10px;" onclick="window.addBackupSupplier()">Add Backup Supplier</button>` : ""}
        <div class="row-list">
          ${liveBackups.map((b) => `
            <div class="row-card" style="padding:9px 11px;">
              <div class="row-top">
                <div>
                  <strong>${escapeHtml(b.mainSupplier)}</strong> &rarr; <strong>${escapeHtml(b.backupName)}</strong>
                  <div class="small muted">${b.leadTimeDays}d lead &middot; ${escapeHtml(b.priceDeltaLabel)}</div>
                </div>
                ${perms.canApproveOrders ? `<button type="button" class="btn btn-primary btn-xs" onclick="window.switchOrderBackup(${jsAttr(b.docId)})">Switch Open POs</button>` : ""}
              </div>
            </div>`).join("") || `<div class="small muted">No backup suppliers configured.</div>`}
        </div>
      </div>
    </div>`;
}

function renderReportsSubTab() {
  const receivedUnits = liveMovements.filter((m) => m.delta > 0).reduce((s, m) => s + Number(m.delta), 0);
  const removedUnits = liveMovements.filter((m) => m.delta < 0).reduce((s, m) => s + Math.abs(Number(m.delta)), 0);
  const saleMovs = liveMovements.filter((m) => m.type === "Sale");
  const totalCost = liveItems.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.unitCost || 0), 0);
  const totalRetail = liveItems.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.sellingPrice || 0), 0);
  const totalGst = liveItems.reduce((s, i) => s + computeTotalGstCredit(i), 0);

  const byCat = {};
  liveItems.forEach((i) => {
    byCat[i.category || "General"] = (byCat[i.category || "General"] || 0) + Number(i.quantity || 0) * Number(i.sellingPrice || 0);
  });
  const maxCat = Math.max(1, ...Object.values(byCat));

  return `
    <div class="kpi-grid-4">
      <div class="kpi ok"><span>Units Received</span><strong>+${receivedUnits}</strong></div>
      <div class="kpi crit"><span>Units Removed</span><strong>-${removedUnits}</strong></div>
      <div class="kpi"><span>Recorded Sales</span><strong>${saleMovs.length} tx</strong></div>
      <div class="kpi"><span>GST Input Credit</span><strong>${escapeHtml(formatInrCompact(totalGst))}</strong></div>
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <h4>Exports, Print &amp; Executive Reports</h4>
        <div class="row-actions">
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.downloadCsvFile('inventory')">Inventory CSV</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.downloadCsvFile('movements')">Movements CSV</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.copyInventoryCsv()">Copy CSV</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.toggleCsvPreview()">Preview CSV</button>
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.printWorkspaceReport()">Print / Save PDF</button>
          <button type="button" class="btn btn-primary btn-sm" onclick="window.openExecSummary()">Executive Summary</button>
        </div>
      </div>
      <div class="small muted">Stock Cost: <strong>${escapeHtml(formatInr(totalCost))}</strong> &middot; Retail MRP: <strong>${escapeHtml(formatInr(totalRetail))}</strong></div>
      ${csvPreviewOpen ? `<pre class="panel mono small" style="margin-top:10px;max-height:180px;overflow:auto;">${escapeHtml(exportInventoryCsv(liveItems))}</pre>` : ""}
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>12-Month Sales History &amp; 3-Month Forecast</h4><span class="small muted">Festive Oct–Nov trend</span></div>
        ${renderSvg12MonthSalesChart(liveItems)}
      </div>
      <div class="panel">
        <div class="panel-head"><h4>Retail Valuation by Category</h4></div>
        <div class="row-list">
          ${Object.entries(byCat).sort((a, b) => b[1] - a[1]).map(([cat, val]) => `
            <div>
              <div style="display:flex;justify-content:space-between;font-size:0.8rem;margin-bottom:3px;"><strong>${escapeHtml(cat)}</strong><span>${escapeHtml(formatInr(val))}</span></div>
              <div class="progress-track"><div class="progress-fill" style="width:${Math.round((val / maxCat) * 100)}%"></div></div>
            </div>`).join("") || `<div class="small muted">No categories yet.</div>`}
        </div>
      </div>
    </div>`;
}

function renderStocktakeJsonSubTab(perms) {
  return `
    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h4>Physical Stocktake / Cycle Count</h4><span class="small muted">Logs DISCREPANCY movement</span></div>
        <div class="row-list">
          <div>
            <label class="field-label" for="st-sku-sel">Select SKU</label>
            <select id="st-sku-sel">${liveItems.map((i) => `<option value="${escapeHtml(i.docId)}">${escapeHtml(i.sku)} — ${escapeHtml(i.name)} (System: ${i.quantity}u)</option>`).join("")}</select>
          </div>
          <div class="form-grid">
            <div><label class="field-label" for="st-count-in">Counted Physical Qty</label><input id="st-count-in" type="number" min="0" value="0" /></div>
            <div><label class="field-label" for="st-note-in">Count Note</label><input id="st-note-in" value="Physical cycle count" /></div>
          </div>
          <button type="button" class="btn btn-primary btn-sm" onclick="window.runPhysicalStocktake()">Record Physical Count</button>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h4>JSON Workspace Backup &amp; Restore</h4><span class="small muted">Restore is Owner-only</span></div>
        <div class="row-list">
          <button type="button" class="btn btn-secondary btn-sm" onclick="window.exportBackupJsonFile()">Save Full Backup JSON</button>
          ${perms.canRestoreBackup
            ? `<div><label class="field-label" for="restore-json-file">Restore from Backup JSON File (Replaces workspace collections)</label><input id="restore-json-file" type="file" accept=".json,application/json" onchange="window.handleBackupFileRestore(this)" /></div>`
            : `<div class="role-notice">Only Owners can restore full JSON backups into a workspace.</div>`}
        </div>
      </div>
    </div>`;
}

// In-App GST Calculator & Team Tab
function renderInAppGstTab() {
  return `
    <div class="panel" style="margin-bottom:12px;">
      <div class="panel-head">
        <div>
          <h4>India GST, Input Tax Credit &amp; e-Way Bill Calculator</h4>
          <div class="small muted">Evaluate 0/5/12/18/28% CGST+SGST split, retail margin, and &#8377;50,000+ NIC e-Way thresholds inside your console</div>
        </div>
      </div>
      <div class="calc-card" style="box-shadow:none;padding:12px 0 0;background:transparent;border:none;">
        <div>
          <div class="form-grid">
            <div><label class="field-label" for="app-calc-qty">Quantity (Units)</label><input id="app-calc-qty" type="number" min="1" value="30" oninput="window.updateInAppGstCalc()" /></div>
            <div><label class="field-label" for="app-calc-cost">Unit Cost (&#8377; INR)</label><input id="app-calc-cost" type="number" min="0" step="0.01" value="1890" oninput="window.updateInAppGstCalc()" /></div>
          </div>
          <div class="form-grid">
            <div><label class="field-label" for="app-calc-mrp">Selling MRP / Unit (&#8377;)</label><input id="app-calc-mrp" type="number" min="0" step="0.01" value="2290" oninput="window.updateInAppGstCalc()" /></div>
            <div>
              <label class="field-label" for="app-calc-gst">GST Slab (%)</label>
              <select id="app-calc-gst" onchange="window.updateInAppGstCalc()">
                <option value="0">0% (Essential / Wheat)</option>
                <option value="5" selected>5% (Rice / Oil / Sugar)</option>
                <option value="12">12% (Workwear / Apparel)</option>
                <option value="18">18% (Electronics / Printers)</option>
                <option value="28">28% (Commercial Cooling)</option>
              </select>
            </div>
          </div>
        </div>
        <div id="app-gst-calc-output" class="panel"></div>
      </div>
    </div>`;
}

function renderTeamTab() {
  return `
    <div class="row-list">
      ${buildTeamManagementMarkup("tab")}
      <div class="panel" style="overflow-x:auto;">
        <div class="panel-head"><h4>Permissions Matrix (Enforced Client + Cloud Security Rules)</h4></div>
        <table class="rbac-table">
          <thead><tr><th>Workflow</th><th>Owner</th><th>Manager</th><th>Employee</th></tr></thead>
          <tbody>
            <tr><td>Invite Teammates via Email &amp; Rename Org</td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-info">View</span></td><td><span class="status-pill status-crit">Restricted</span></td></tr>
            <tr><td>Manage SKUs, Pricing, Hubs, Batches &amp; Fleet</td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-crit">Restricted</span></td></tr>
            <tr><td>Scan SKUs, Adjust Counts &amp; Stocktakes</td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-ok">Full</span></td></tr>
            <tr><td>Approve / Receive / Dispatch Purchase Orders</td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-crit">Restricted</span></td></tr>
            <tr><td>Delete Records &amp; Restore JSON Backups</td><td><span class="status-pill status-ok">Full</span></td><td><span class="status-pill status-crit">Restricted</span></td><td><span class="status-pill status-crit">Restricted</span></td></tr>
          </tbody>
        </table>
      </div>
    </div>`;
}

// Client Storefront Preview & Fulfillment Actions
function expectedRestockForSku(sku) {
  const cleanSku = String(sku || "").toUpperCase();
  const candidates = liveVehicles
    .filter((v) => parsedCargo(v.cargoPairs).some((c) => c.sku.toUpperCase() === cleanSku))
    .sort((a, b) => a.dayOffset - b.dayOffset || a.hour - b.hour);
  if (!candidates.length) return "Restock ETA pending";
  const v = candidates[0];
  return `Restock ETA: ${formatDayMonth(v.dayOffset)} (${String(v.hour).padStart(2, "0")}:${String(v.minute).padStart(2, "0")})`;
}

function renderClientCatalogTab() {
  const readyCount = liveItems.filter((i) => Number(i.quantity || 0) > 0).length;
  const smartBundle = computeClientSmartBasket(liveItems, liveVehicles);
  const categories = ["All", ...new Set(liveItems.map((i) => i.category).filter(Boolean))];
  const q = clientSearch.trim().toLowerCase();
  const filtered = liveItems.filter((i) => {
    if (clientCategoryFilter !== "All" && i.category !== clientCategoryFilter) return false;
    return !q || i.name.toLowerCase().includes(q) || i.sku.toLowerCase().includes(q) || i.category.toLowerCase().includes(q);
  });
  const cartTotal = clientCart.reduce((s, c) => s + Number(c.unitPrice || 0) * Number(c.qty || 0), 0);
  const cartUnits = clientCart.reduce((s, c) => s + Number(c.qty || 0), 0);
  const backLabel = `Back to ${rolePermissions(prevNonClientRole || "OWNER").label} View`;

  return `
    <div class="client-hero-banner">
      <div>
        <span class="status-pill status-info">Client Storefront Preview</span>
        <h3 style="font-size:1.15rem;margin-top:6px;">${escapeHtml(getWorkspaceTitle())} — Wholesale &amp; Retail Catalog</h3>
        <div class="small muted">${readyCount} of ${liveItems.length} products ready for immediate dispatch &middot; All prices inclusive of listed retail MRP</div>
      </div>
      <div class="row-actions">
        <button type="button" class="btn btn-secondary btn-sm" onclick="window.switchTab('client_orders')">My Orders (${clientOrders.length})</button>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.toggleClientPreview()">${escapeHtml(backLabel)}</button>
      </div>
    </div>

    <div class="ai-spotlight-card">
      <div class="row-top">
        <div>
          <span class="ai-insight-chip"><span class="pulse-dot"></span> AI Smart Restock Concierge</span>
          <div style="font-size:0.86rem;font-weight:700;margin-top:5px;">${escapeHtml(smartBundle.headline)}</div>
          ${smartBundle.lines.length ? `<div class="small muted" style="margin-top:3px;">${smartBundle.lines.map((l) => `${l.qty}&times; ${escapeHtml(l.name)} (${escapeHtml(l.reason)})`).join(" &middot; ")}</div>` : ""}
        </div>
        ${smartBundle.lines.length ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.addClientSmartBasket()">Add AI Bundle (${escapeHtml(formatInr(smartBundle.totalMrp))})</button>` : ""}
      </div>
    </div>

    <div class="panel" style="margin-bottom:14px;">
      <div class="panel-head">
        <h4>Shopping Basket (${cartUnits} items &middot; ${escapeHtml(formatInr(cartTotal))})</h4>
        <div class="row-actions">
          <input id="client-buyer-name" style="width:auto;min-width:190px;padding:6px 12px;" value="${escapeHtml(clientBuyerName)}" placeholder="Buyer / Store Name" oninput="window.setClientBuyerName(this.value)" />
          ${clientCart.length ? `<button type="button" class="btn btn-secondary btn-xs" onclick="window.clearClientCart()">Clear</button>` : ""}
          <button type="button" class="btn btn-primary btn-sm" onclick="window.placeClientOrder()" ${!clientCart.length ? "disabled" : ""}>Place Order</button>
        </div>
      </div>
      ${clientCart.length
        ? `<div class="row-list">${clientCart.map((c) => `
            <div class="row-card" style="padding:8px 12px;">
              <div class="row-top">
                <div><strong>${escapeHtml(c.name)}</strong> <span class="small muted">(${escapeHtml(c.sku)})</span><div class="small muted">${escapeHtml(formatInr(c.unitPrice))} / unit &middot; Subtotal ${escapeHtml(formatInr(c.unitPrice * c.qty))}</div></div>
                <div class="row-actions">
                  <button type="button" class="btn btn-secondary btn-xs" onclick="window.updateClientCartQty(${jsAttr(c.itemDocId)},-1)">-</button>
                  <strong style="min-width:26px;text-align:center;">${c.qty}</strong>
                  <button type="button" class="btn btn-secondary btn-xs" onclick="window.updateClientCartQty(${jsAttr(c.itemDocId)},1)">+</button>
                  <button type="button" class="btn btn-danger btn-xs" onclick="window.removeClientCartItem(${jsAttr(c.itemDocId)})">Remove</button>
                </div>
              </div>
            </div>`).join("")}</div>`
        : `<div class="small muted">Your basket is empty. Add products below or click <strong>Add AI Bundle</strong> above.</div>`}
    </div>

    <div class="panel" style="margin-bottom:12px;">
      <div class="row-top" style="margin-bottom:8px;">
        <input style="flex:1;min-width:200px;" value="${escapeHtml(clientSearch)}" placeholder="Search client catalog by item, category, or SKU..." oninput="window.setClientSearch(this.value)" />
      </div>
      <div class="filter-row" style="margin-bottom:0;">
        ${categories.map((c) => `<button type="button" class="chip ${clientCategoryFilter === c ? "active" : ""}" onclick="window.setClientCategory(${jsAttr(c)})">${escapeHtml(c)}</button>`).join("")}
      </div>
    </div>

    <div class="client-product-grid">
      ${filtered.map((i) => {
        const qty = Number(i.quantity || 0);
        const availCls = qty <= 0 ? "status-crit" : qty <= 10 ? "status-warn" : "status-ok";
        const availTxt = qty <= 0 ? "Out of stock" : qty <= 10 ? `Only ${qty} left` : `In stock (${qty}u)`;
        const eta = qty <= 0 ? expectedRestockForSku(i.sku) : "Ready for dispatch";
        return `
          <div class="row-card">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
              <span class="info-tag">${escapeHtml(i.category)}</span>
              <span class="status-pill ${availCls}">${escapeHtml(availTxt)}</span>
            </div>
            <div>
              <strong style="font-size:0.94rem;">${escapeHtml(i.name)}</strong>
              <div class="small muted">${escapeHtml(i.sku)}${i.hsnCode ? ` &middot; HSN ${escapeHtml(i.hsnCode)}` : ""} &middot; GST ${i.gstRatePercent ?? 18}%</div>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-top:auto;padding-top:6px;">
              <div>
                <strong style="font-size:1.08rem;color:var(--mint);">${escapeHtml(formatInr(i.sellingPrice))}</strong>
                <div class="small muted">${escapeHtml(eta)}</div>
              </div>
              <button type="button" class="btn btn-primary btn-xs" onclick="window.addToClientCart(${jsAttr(i.docId)})" ${qty <= 0 ? "disabled" : ""}>${qty <= 0 ? "Unavailable" : "+ Add"}</button>
            </div>
          </div>`;
      }).join("") || `<div class="panel small muted">No products match your search.</div>`}
    </div>`;
}

function renderClientOrdersTab() {
  const stepNames = ["Placed", "Packed", "Out for delivery", "Delivered"];
  return `
    <div class="client-hero-banner">
      <div>
        <span class="status-pill status-info">Order Delivery Tracker</span>
        <h3 style="font-size:1.12rem;margin-top:6px;">My Orders (${clientOrders.length})</h3>
        <div class="small muted">Track order fulfillment progress from warehouse packing to doorstep POD</div>
      </div>
      <div class="row-actions">
        <button type="button" class="btn btn-secondary btn-sm" onclick="window.switchTab('client_catalog')">Browse Catalog</button>
        <button type="button" class="btn btn-primary btn-sm" onclick="window.toggleClientPreview()">Exit Client View</button>
      </div>
    </div>
    <div class="row-list">
      ${clientOrders.map((co) => {
        const st = Math.max(0, Math.min(3, Number(co.statusStep || 0)));
        return `
          <div class="row-card">
            <div class="row-top">
              <div>
                <strong>Order #${escapeHtml(co.docId.slice(-4).toUpperCase())}</strong> &middot; ${escapeHtml(co.customerName)}
                <div class="small muted">${escapeHtml(formatDateTime(co.placedAtMillis))} &middot; Total MRP: <strong>${escapeHtml(formatInr(co.totalAmount))}</strong></div>
              </div>
              <button type="button" class="btn btn-secondary btn-xs" onclick="window.orderAgainFromClientOrder(${jsAttr(co.docId)})">Order Again</button>
            </div>
            <div class="small muted">${co.items.map((it) => `${it.qty} &times; ${escapeHtml(it.name)} (${escapeHtml(formatInr(it.unitPrice))})`).join(" &middot; ")}</div>
            <div class="order-steps-bar">
              ${stepNames.map((lbl, idx) => `<div class="order-step-pill ${idx < st ? "done" : idx === st ? "current" : ""}">${lbl}</div>`).join("")}
            </div>
          </div>`;
      }).join("") || `<div class="panel small muted">No orders placed yet. Open Client Catalog to place your first order.</div>`}
    </div>`;
}

window.setClientSearch = (v) => { clientSearch = v; renderCurrentTab(); };
window.setClientCategory = (c) => { clientCategoryFilter = c; renderCurrentTab(); };
window.setClientBuyerName = (v) => { clientBuyerName = v; };
window.addToClientCart = (itemDocId) => {
  const item = liveItems.find((i) => i.docId === itemDocId);
  if (!item || Number(item.quantity || 0) <= 0) return;
  const ex = clientCart.find((c) => c.itemDocId === itemDocId);
  if (ex) {
    if (ex.qty >= item.quantity) {
      showToast(`Only ${item.quantity} units available right now.`);
      return;
    }
    clientCart = clientCart.map((c) => (c.itemDocId === itemDocId ? { ...c, qty: c.qty + 1 } : c));
  } else {
    clientCart = [...clientCart, { itemDocId: item.docId, sku: item.sku, name: item.name, unitPrice: Number(item.sellingPrice || 0), qty: 1 }];
  }
  renderAppShellChrome();
  renderCurrentTab();
  showToast(`Added ${item.name} to basket.`);
};
window.updateClientCartQty = (itemDocId, delta) => {
  const item = liveItems.find((i) => i.docId === itemDocId);
  const maxQ = Number(item?.quantity || 999);
  clientCart = clientCart
    .map((c) => (c.itemDocId === itemDocId ? { ...c, qty: Math.min(maxQ, c.qty + delta) } : c))
    .filter((c) => c.qty > 0);
  renderAppShellChrome();
  renderCurrentTab();
};
window.removeClientCartItem = (itemDocId) => {
  clientCart = clientCart.filter((c) => c.itemDocId !== itemDocId);
  renderAppShellChrome();
  renderCurrentTab();
};
window.clearClientCart = () => {
  clientCart = [];
  renderAppShellChrome();
  renderCurrentTab();
};
window.orderAgainFromClientOrder = (orderId) => {
  const co = clientOrders.find((o) => o.docId === orderId);
  if (!co) return;
  co.items.forEach((it) => {
    const live = liveItems.find((i) => i.docId === it.itemDocId || i.sku === it.sku);
    if (!live || Number(live.quantity || 0) <= 0) return;
    const qty = Math.min(live.quantity, Number(it.qty || 1));
    const ex = clientCart.find((c) => c.itemDocId === live.docId);
    if (ex) ex.qty = Math.min(live.quantity, ex.qty + qty);
    else clientCart.push({ itemDocId: live.docId, sku: live.sku, name: live.name, unitPrice: Number(live.sellingPrice || it.unitPrice), qty });
  });
  window.switchTab("client_catalog");
  showToast("Loaded previous items into your shopping basket.");
};
window.placeClientOrder = async () => {
  if (!clientCart.length) return;
  const itemsToOrder = [];
  for (const c of clientCart) {
    const live = liveItems.find((i) => i.docId === c.itemDocId);
    if (!live || live.quantity < c.qty) {
      showToast(`Insufficient stock for ${c.name}.`);
      return;
    }
    itemsToOrder.push({ live, cart: c });
  }
  const orderTotal = clientCart.reduce((s, c) => s + Number(c.unitPrice || 0) * Number(c.qty || 0), 0);
  const newOrder = {
    docId: `cord_${Date.now().toString().slice(-6)}`,
    customerName: (clientBuyerName || "Retail Partner Buyer").trim(),
    placedAtMillis: Date.now(),
    statusStep: 0,
    items: clientCart.map((c) => ({ ...c })),
    totalAmount: orderTotal,
    note: "Client storefront order",
  };
  for (const { live, cart } of itemsToOrder) {
    const wh = Object.keys(live.warehouseQuantities || {})[0] || "";
    const whMap = allocateQuantityDelta(live.warehouseQuantities, wh, -cart.qty);
    const nextQty = Math.max(0, live.quantity - cart.qty);
    if (isDemoSession()) {
      liveItems = liveItems.map((i) => (i.docId === live.docId ? { ...i, quantity: nextQty, warehouseQuantities: whMap, updatedAtMillis: Date.now() } : i));
      liveMovements = sortMovementsDesc([
        {
          docId: `mov_cli_${Date.now()}_${Math.random().toString(36).slice(2, 5)}`,
          itemDocId: live.docId,
          itemName: live.name,
          sku: live.sku,
          type: "Sale",
          delta: -cart.qty,
          resultingQuantity: nextQty,
          reason: `Client Order #${newOrder.docId.slice(-4).toUpperCase()} (${newOrder.customerName})`,
          actor: newOrder.customerName,
          warehouseName: wh,
          timestampMillis: Date.now(),
        },
        ...liveMovements,
      ]);
      const hasOpenPo = liveOrders.some((o) => o.itemDocId === live.docId && ["PENDING", "APPROVED", "SENT"].includes(o.status));
      if (live.autoReorderEnabled && nextQty <= live.reorderPoint && !hasOpenPo) {
        const rq = Math.max(1, live.reorderQuantity || 25);
        liveOrders = [
          {
            docId: `po_cli_${Date.now()}_${live.sku}`,
            itemDocId: live.docId,
            itemName: live.name,
            sku: live.sku,
            supplier: live.supplier,
            orderQuantity: rq,
            estimatedCost: rq * Number(live.unitCost || 0),
            status: "PENDING",
            autoGenerated: true,
            rationale: `Auto-triggered by client sale: ${live.sku} hit ${nextQty}u.`,
            createdAtMillis: Date.now(),
          },
          ...liveOrders,
        ];
      }
    } else if (actualRole === "OWNER" && currentUser) {
      // Live Owner preview uses allowed Firestore update fields
      try {
        const batch = writeBatch(db);
        batch.update(liveDocTarget("items", live.docId), {
          quantity: nextQty,
          warehouseQuantities: whMap,
          updatedAt: serverTimestamp(),
        });
        batch.set(doc(collection(db, "users", activeWorkspaceUid, "movements")), {
          itemDocId: live.docId,
          itemName: live.name,
          sku: live.sku,
          type: "Sale",
          delta: -cart.qty,
          resultingQuantity: nextQty,
          reason: `Client Order #${newOrder.docId.slice(-4).toUpperCase()} (${newOrder.customerName})`,
          actor: newOrder.customerName.slice(0, 100),
          warehouseName: wh.slice(0, 100),
          createdAt: serverTimestamp(),
        });
        await batch.commit();
      } catch (e) {
        console.warn("Live client preview stock update note:", e);
      }
    }
  }
  clientOrders = [newOrder, ...clientOrders];
  clientCart = [];
  if (isDemoSession()) persistDemo();
  else persistLiveClientOrders();
  window.switchTab("client_orders");
  showToast(`Order #${newOrder.docId.slice(-4).toUpperCase()} placed!`);
};

window.advanceClientOrder = (orderId) => {
  if (!requirePerm("canApproveOrders", "updating client order status")) return;
  clientOrders = clientOrders.map((co) =>
    co.docId === orderId ? { ...co, statusStep: Math.min(3, Number(co.statusStep || 0) + 1) } : co
  );
  if (isDemoSession()) persistDemo();
  else persistLiveClientOrders();
  renderAppShellChrome();
  renderCurrentTab();
  showToast("Client order status advanced.");
};

// Floating Ask-AI Mini Dock & Print
window.toggleAiMiniDock = (force = null) => {
  const dock = document.getElementById("ai-mini-dock");
  if (!dock) return;
  aiMiniOpen = force !== null ? Boolean(force) : !aiMiniOpen;
  dock.classList.toggle("open", aiMiniOpen);
};

function renderMiniAiMessages(out) {
  if (!out) return;
  out.innerHTML = miniAiMessages
    .map((m) => `
      <div class="ai-msg">
        <div class="ai-msg-head"><strong>${escapeHtml(m.q)}</strong></div>
        <div>${escapeHtml(m.a)}</div>
        ${renderCopilotActionButtons(m.actions)}
      </div>`)
    .join("");
}

window.askAiMiniDock = async (preset = null) => {
  const input = document.getElementById("ai-mini-input");
  const out = document.getElementById("ai-mini-output");
  const q = preset !== null ? preset : (input?.value || "");
  const check = validateAiPrompt(q);
  if (!check.ok) {
    showToast(check.error);
    return;
  }
  if (input && preset === null) input.value = "";
  const intent = resolveAiCopilotIntent(check.prompt, {
    items: liveItems,
    orders: liveOrders,
    movements: liveMovements,
    warehouses: liveHubs,
    batches: liveBatches,
    vehicles: liveVehicles,
    backups: liveBackups,
    whatIf: { demandShiftPct: whatIfDemandPct, leadShiftDays: whatIfLeadShift },
  });
  const formatted = isDemoSession() ? intent.answer : intent.answer.replaceAll("[Simulated Demo AI]", "[Built-in Action Copilot]");
  const key = getSessionGeminiKey();

  if (isDemoSession() || aiMode === "builtin_math" || !key) {
    miniAiMessages = [{ q: check.prompt, a: formatted, actions: intent.suggestedActions }, ...miniAiMessages].slice(0, 4);
    renderMiniAiMessages(out);
    return;
  }

  miniAiMessages = [{ q: check.prompt, a: "Querying Gemini with action context...", actions: intent.suggestedActions }, ...miniAiMessages].slice(0, 4);
  renderMiniAiMessages(out);
  try {
    const context = liveItems.slice(0, 20).map((i) => `- ${i.sku} (${i.name}): qty=${i.quantity}, min=${i.reorderPoint}, rate=${i.dailyUsageRate}/d`).join("\n");
    const res = await fetch(`${GEMINI_API_BASE}/${GEMINI_WEB_MODEL}:generateContent`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify({
        contents: [{ role: "user", parts: [{ text: `StockChest AI Copilot (India INR/GST). Answer concisely in <=3 sentences:\n${context}\nQuestion: ${check.prompt}` }] }],
      }),
    });
    const data = await res.json();
    const reply = data?.candidates?.[0]?.content?.parts?.[0]?.text || formatted;
    miniAiMessages = miniAiMessages.map((m, idx) => (idx === 0 ? { ...m, a: reply } : m));
  } catch {
    miniAiMessages = miniAiMessages.map((m, idx) => (idx === 0 ? { ...m, a: formatted } : m));
  }
  renderMiniAiMessages(out);
};

window.printWorkspaceReport = () => {
  window.print();
};

function computeGstBlockHtml(qty, unitCost, mrp, slab) {
  const baseTotal = qty * unitCost;
  const gstCredit = baseTotal * (slab / 100);
  const halfTax = gstCredit / 2;
  const invoiceTotal = baseTotal + gstCredit;
  const marginPct = computeMarginPercent({ unitCost, sellingPrice: mrp });
  const eWay = baseTotal >= 50_000;
  return `
    <div style="display:grid;gap:8px;">
      <div style="display:flex;justify-content:space-between;"><span class="muted">Taxable Value (${qty} &times; ${escapeHtml(formatInr(unitCost))})</span><strong>${escapeHtml(formatInr(baseTotal))}</strong></div>
      <div style="display:flex;justify-content:space-between;"><span class="muted">GST Input Tax Credit (${slab}% · CGST+SGST)</span><strong>${escapeHtml(formatInr(gstCredit))} (${escapeHtml(formatInr(halfTax))} + ${escapeHtml(formatInr(halfTax))})</strong></div>
      <div style="display:flex;justify-content:space-between;"><span class="muted">Gross Purchase Invoice</span><strong>${escapeHtml(formatInr(invoiceTotal))}</strong></div>
      <div style="display:flex;justify-content:space-between;"><span class="muted">Retail Margin @ MRP</span><strong>${marginPct}%</strong></div>
      <div style="margin-top:4px;"><span class="status-pill ${eWay ? "status-warn" : "status-ok"}">${eWay ? "GST e-Way Bill Required (>= ₹50,000)" : "Below ₹50,000 e-Way Bill Threshold"}</span></div>
    </div>`;
}

// Standalone & In-App GST Calculators
window.updateGstCalc = () => {
  const out = document.getElementById("gst-calc-output");
  if (!out) return;
  const qty = Math.max(0, Math.trunc(Number(document.getElementById("calc-qty")?.value || 0)));
  const unitCost = Math.max(0, Number(document.getElementById("calc-cost")?.value || 0));
  const mrp = Math.max(0, Number(document.getElementById("calc-mrp")?.value || 0));
  const slab = Number(document.getElementById("calc-gst")?.value ?? 18);
  out.innerHTML = computeGstBlockHtml(qty, unitCost, mrp, slab);
};

window.updateInAppGstCalc = () => {
  const out = document.getElementById("app-gst-calc-output");
  if (!out) return;
  const qty = Math.max(0, Math.trunc(Number(document.getElementById("app-calc-qty")?.value || 0)));
  const unitCost = Math.max(0, Number(document.getElementById("app-calc-cost")?.value || 0));
  const mrp = Math.max(0, Number(document.getElementById("app-calc-mrp")?.value || 0));
  const slab = Number(document.getElementById("app-calc-gst")?.value ?? 18);
  out.innerHTML = computeGstBlockHtml(qty, unitCost, mrp, slab);
};
window.updateGstCalc();
