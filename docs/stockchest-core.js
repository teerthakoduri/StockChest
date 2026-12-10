// StockChest (India Edition) — Shared Pure Business Logic, RBAC, Analytics & Demo Seed
// Matches Kotlin implementations in InventoryEntities.kt, InventoryRepository.kt,
// IndiaFormat.kt, AiForecastRepository.kt, DemoSampleDataProvider.kt, and DemoAiForecastRepository.kt.

export const DAY_MS = 86_400_000;
export const HOUR_MS = 3_600_000;
export const EWAY_BILL_THRESHOLD_INR = 50_000;
export const GST_SLABS = [0, 5, 12, 18, 28];

export const INDIAN_HUB_PRESETS = [
  { shortLabel: "Mumbai", name: "Mumbai Bhiwandi Hub", code: "MUM-01", binsCsv: "A1, A2, B1, DOCK-1" },
  { shortLabel: "Delhi NCR", name: "Delhi NCR Kundli", code: "DEL-01", binsCsv: "A1, B1, C1, DOCK-1" },
  { shortLabel: "Bengaluru", name: "Bengaluru Peenya", code: "BLR-01", binsCsv: "A1, A2, B1, COLD-1" },
  { shortLabel: "Hyderabad", name: "Hyderabad Shamshabad", code: "HYD-01", binsCsv: "A1, B1, R2" },
  { shortLabel: "Chennai", name: "Chennai Sriperumbudur", code: "CHN-01", binsCsv: "A1, B1, B2" },
];

export const INDIAN_FLEET_TYPES = [
  "Tata Ace",
  "Bolero Pickup",
  "Eicher Canter",
  "32ft Container",
];

export const DEMO_USER_ID = "demo-local-workspace";
export const DEMO_USER_NAME = "Aarav Mehta (Demo)";
export const DEMO_USER_EMAIL = "demo-preview@stockchest.local";
export const DEMO_ORG_NAME = "BharatMart Retail Supply (Demo)";

export const QUICK_SAMPLE_BARCODES = [
  { sku: "RICE-BAS-25", label: "Basmati Rice 25kg" },
  { sku: "OIL-SUN-15", label: "Sunflower Oil 15L" },
  { sku: "ELEC-PRN-01", label: "Thermal Printer" },
  { sku: "ELEC-SCN-02", label: "QR Scanner Pro (0 qty)" },
  { sku: "WHT-ATT-10", label: "Wheat Atta 10kg" },
];

export const TERMS_SECTIONS = [
  {
    title: "1. Vibe-Coded & Zero-Liability Disclaimer",
    body: 'StockChest is an experimental, vibe-coded open-source application created by Teertha Koduri (https://github.com/teerthakoduri/StockChest) and provided strictly "AS IS" without any warranty of any kind. The creator (Teertha Koduri) takes zero responsibility or liability if the app fails, breaks, crashes, loses inventory data, or causes any financial or operational loss. By using this app, you agree not to pursue any legal claims or proceedings against Teertha Koduri.',
  },
  {
    title: "2. Open-Source Authority to Rebuild (MIT)",
    body: "Everyone who downloads this app or its source code has complete authority under the MIT License (Copyright (c) 2026 Teertha Koduri) to inspect, modify, customize, fork, and rebuild it freely for personal or business use, at their own discretion and risk.",
  },
  {
    title: "3. Your Own Gemini AI Tokens (Chat Box & Forecasts)",
    body: "All Gemini AI features—including the AI chat box and neural demand forecasts—are completely optional. Users can choose Built-in Math Only (0 tokens), Own Gemini Key, or Both inside the AI tab. Keys are kept strictly in browser sessionStorage (tab-scoped) and never sent to the developer or Firestore.",
  },
  {
    title: "4. Cloud Storage & Permissions",
    body: "Google Sign-In & Cloud Firestore isolate your personal workspace at users/{uid} and enforce institutional Owner/Manager/Employee RBAC server-side. Optional Camera scanning runs locally without uploading photos. GST, HSN, and ₹50,000 e-Way Bill alerts are planning helpers—verify filings on the official GST/NIC portal.",
  },
];

export const ROLE_META = {
  OWNER: {
    key: "OWNER",
    label: "Owner",
    subtitle: "Full admin, team roles, pricing, deletes & billing",
    canManageTeam: true,
    canDeleteRecords: true,
    canRestoreBackup: true,
    canManageCatalog: true,
    canManageWarehousesAndOps: true,
    canApproveOrders: true,
    canAdjustStock: true,
    canRequestPendingOrder: true,
  },
  MANAGER: {
    key: "MANAGER",
    label: "Manager",
    subtitle: "Add/edit SKUs, warehouses, fleets & approve POs",
    canManageTeam: false,
    canDeleteRecords: false,
    canRestoreBackup: false,
    canManageCatalog: true,
    canManageWarehousesAndOps: true,
    canApproveOrders: true,
    canAdjustStock: true,
    canRequestPendingOrder: true,
  },
  EMPLOYEE: {
    key: "EMPLOYEE",
    label: "Employee",
    subtitle: "Floor operator: scan SKUs, adjust stock & request POs",
    canManageTeam: false,
    canDeleteRecords: false,
    canRestoreBackup: false,
    canManageCatalog: false,
    canManageWarehousesAndOps: false,
    canApproveOrders: false,
    canAdjustStock: true,
    canRequestPendingOrder: true,
  },
};

export const CLIENT_ROLE_META = {
  key: "CLIENT",
  label: "Client Preview",
  subtitle: "External buyer storefront: browse MRP catalog & track order delivery",
  canManageTeam: false,
  canDeleteRecords: false,
  canRestoreBackup: false,
  canManageCatalog: false,
  canManageWarehousesAndOps: false,
  canApproveOrders: false,
  canAdjustStock: false,
  canRequestPendingOrder: false,
  isClientPreview: true,
};

export function normalizeRole(raw, allowClient = false) {
  const upper = String(raw || "").trim().toUpperCase();
  if (upper === "OWNER") return "OWNER";
  if (upper === "MANAGER") return "MANAGER";
  if (allowClient && upper === "CLIENT") return "CLIENT";
  return "EMPLOYEE";
}

export function normalizeEmail(email) {
  return String(email || "").trim().toLowerCase();
}

export function rolePermissions(role, allowClient = false) {
  const norm = normalizeRole(role, allowClient);
  if (norm === "CLIENT") return CLIENT_ROLE_META;
  return ROLE_META[norm];
}

export function escapeHtml(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function formatInr(amount, decimals = 2) {
  const num = Number(amount);
  const safeNum = Number.isFinite(num) ? num : 0;
  const safeDec = Math.max(0, Math.min(2, decimals));
  const sign = safeNum < 0 ? "-" : "";
  const fixed = Math.abs(safeNum).toFixed(safeDec);
  const dot = fixed.indexOf(".");
  const intPart = dot >= 0 ? fixed.slice(0, dot) : fixed;
  const fracPart = dot >= 0 ? fixed.slice(dot) : "";
  let grouped = intPart;
  if (intPart.length > 3) {
    const last3 = intPart.slice(-3);
    const rest = intPart.slice(0, -3);
    const pairs = [];
    for (let i = rest.length; i > 0; i -= 2) {
      pairs.unshift(rest.slice(Math.max(0, i - 2), i));
    }
    grouped = `${pairs.join(",")},${last3}`;
  }
  return `${sign}₹${grouped}${fracPart}`;
}

export function formatInrWhole(amount) {
  return formatInr(amount, 0);
}

export function formatInrCompact(amount) {
  const num = Number(amount);
  const safeNum = Number.isFinite(num) ? num : 0;
  const abs = Math.abs(safeNum);
  const sign = safeNum < 0 ? "-" : "";
  if (abs >= 1_00_00_000) return `${sign}₹${(abs / 1_00_00_000).toFixed(2)}Cr`;
  if (abs >= 1_00_000) return `${sign}₹${(abs / 1_00_000).toFixed(2)}L`;
  return formatInrWhole(safeNum);
}

export function formatDateTime(millis) {
  if (!millis) return "—";
  try {
    return new Date(millis).toLocaleString("en-IN", {
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
    });
  } catch {
    return String(millis);
  }
}

export function formatDayMonth(dayOffset = 0, nowMillis = Date.now()) {
  const d = new Date(nowMillis + dayOffset * DAY_MS);
  try {
    return d.toLocaleDateString("en-IN", {
      weekday: "short",
      day: "numeric",
      month: "short",
    });
  } catch {
    return `Day +${dayOffset}`;
  }
}

export function itemHealth(item) {
  const qty = Number(item?.quantity || 0);
  const rp = Math.max(1, Number(item?.reorderPoint || 10));
  if (qty <= 0 || qty <= Math.max(1, Math.floor(rp / 2))) return "CRITICAL";
  if (qty <= rp) return "LOW";
  return "HEALTHY";
}

export function daysOfCover(item) {
  const rate = Number(item?.dailyUsageRate || 0);
  const qty = Math.max(0, Number(item?.quantity || 0));
  if (rate <= 0) return 999;
  return Math.max(0, Math.floor(qty / rate));
}

export function daysUntilExpiry(expiryDateMillis, nowMillis = Date.now()) {
  if (expiryDateMillis == null || !Number.isFinite(Number(expiryDateMillis))) return null;
  return Math.trunc((Number(expiryDateMillis) - nowMillis) / DAY_MS);
}

export function expiryDaysToDateInput(days, nowMillis = Date.now()) {
  const num = Number(days);
  if (!Number.isFinite(num) || days === "" || days == null) return "";
  const d = new Date(nowMillis + num * DAY_MS);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function dateInputToExpiryDays(dateStr, nowMillis = Date.now()) {
  const clean = String(dateStr || "").trim();
  if (!clean) return "";
  const parsed = new Date(`${clean}T12:00:00`);
  if (Number.isNaN(parsed.getTime())) return "";
  const ref = new Date(nowMillis);
  ref.setHours(12, 0, 0, 0);
  return Math.round((parsed.getTime() - ref.getTime()) / DAY_MS);
}

export function computeUnitGst(item) {
  const slab = Math.max(0, Math.min(28, Number(item?.gstRatePercent ?? 18)));
  return Number(item?.unitCost || 0) * (slab / 100);
}

export function computeTotalGstCredit(item) {
  return Math.max(0, Number(item?.quantity || 0)) * computeUnitGst(item);
}

export function computeMarginPercent(item) {
  const sp = Number(item?.sellingPrice || 0);
  const uc = Number(item?.unitCost || 0);
  if (sp <= 0) return 0;
  return Math.max(0, Math.min(99, Math.trunc(((sp - uc) / sp) * 100)));
}

export function requiresEWayBill(order) {
  return Number(order?.estimatedCost || 0) >= EWAY_BILL_THRESHOLD_INR;
}

export function computeSuggestedReorderQty(item) {
  const rate = Math.max(0.5, Number(item?.dailyUsageRate || 1));
  const lead = Math.max(1, Number(item?.leadTimeDays || 3));
  const target = rate * (lead + 7) + Number(item?.reorderPoint || 10);
  const gap = Math.ceil(target - Number(item?.quantity || 0));
  return Math.max(1, gap > 0 ? gap : Number(item?.reorderQuantity || 25));
}

export function computeClearanceSellingPrice(item, discountPercent = 20) {
  const current = Number(item?.sellingPrice || 0);
  const unitCost = Number(item?.unitCost || 0);
  const discounted = current * (1 - discountPercent / 100);
  const floorPrice = Math.max(0.5, unitCost * 0.65);
  return Math.round(Math.max(floorPrice, discounted) * 100) / 100;
}

export function parsedBins(binsCsv) {
  const seen = new Set();
  const out = [];
  String(binsCsv || "")
    .split(",")
    .forEach((raw) => {
      const clean = raw.trim().toUpperCase();
      if (clean && !seen.has(clean)) {
        seen.add(clean);
        out.push(clean);
      }
    });
  return out;
}

export function binForWarehouse(item, warehouseName) {
  const map = item?.warehouseBins || {};
  if (warehouseName && map[warehouseName] && String(map[warehouseName]).trim()) {
    return String(map[warehouseName]).trim();
  }
  return String(item?.binLocation || "");
}

export function allocateQuantityDelta(currentMap, targetWarehouse, delta) {
  const result = { ...(currentMap || {}) };
  Object.keys(result).forEach((k) => {
    result[k] = Math.max(0, Math.trunc(Number(result[k] || 0)));
  });
  const keys = Object.keys(result);
  const chosenKey = targetWarehouse && String(targetWarehouse).trim()
    ? String(targetWarehouse).trim()
    : (keys[0] || "");
  if (!chosenKey) return result;

  if (delta >= 0) {
    result[chosenKey] = (result[chosenKey] || 0) + Math.trunc(delta);
    return result;
  }

  let remainingToDeduct = -Math.trunc(delta);
  const inChosen = result[chosenKey] || 0;
  const takeChosen = Math.min(inChosen, remainingToDeduct);
  result[chosenKey] = inChosen - takeChosen;
  remainingToDeduct -= takeChosen;

  if (remainingToDeduct > 0) {
    for (const k of Object.keys(result)) {
      if (k === chosenKey || remainingToDeduct <= 0) continue;
      const avail = result[k] || 0;
      const take = Math.min(avail, remainingToDeduct);
      result[k] = avail - take;
      remainingToDeduct -= take;
    }
  }
  return result;
}

export function parsedCargo(cargoPairs) {
  return String(cargoPairs || "")
    .split(";")
    .map((tok) => tok.trim())
    .filter(Boolean)
    .map((tok) => {
      const [skuRaw, qtyRaw] = tok.split(":");
      const sku = (skuRaw || "").trim();
      const qty = parseInt(qtyRaw, 10);
      return sku && Number.isFinite(qty) ? { sku, qty } : null;
    })
    .filter(Boolean);
}

export function computeExpiryRisks(items, movements, nowMillis = Date.now()) {
  const outboundBySku = {};
  (movements || []).forEach((m) => {
    if (Number(m.delta || 0) < 0 && m.sku) {
      outboundBySku[m.sku] = (outboundBySku[m.sku] || 0) + Math.abs(Number(m.delta));
    }
  });
  return (items || [])
    .map((item) => {
      const dExp = daysUntilExpiry(item.expiryDateMillis, nowMillis);
      if (dExp === null) return null;
      const boost = (outboundBySku[item.sku] || 0) * 0.12;
      const effectiveDaily = Math.max(0.5, Number(item.dailyUsageRate || 1) + boost);
      const expectedSold = effectiveDaily * Math.max(dExp, 0);
      const unsold = Math.ceil(Number(item.quantity || 0) - expectedSold);
      if (unsold > 0 && dExp <= 30) {
        return {
          itemId: item.docId || item.id,
          itemName: item.name,
          sku: item.sku,
          daysUntilExpiry: dExp,
          unsoldUnitsAtRisk: unsold,
          valueAtRisk: unsold * Number(item.unitCost || 0),
        };
      }
      return null;
    })
    .filter(Boolean)
    .sort((a, b) => b.valueAtRisk - a.valueAtRisk);
}

export function computeAbcCounts(items) {
  if (!items || !items.length) return { aCount: 0, bCount: 0, cCount: 0 };
  const totalValue = Math.max(
    0.01,
    items.reduce((acc, i) => acc + Number(i.quantity || 0) * Number(i.unitCost || 0), 0)
  );
  let cumulative = 0;
  let aCount = 0;
  let bCount = 0;
  let cCount = 0;
  [...items]
    .sort((x, y) => Number(y.quantity || 0) * Number(y.unitCost || 0) - Number(x.quantity || 0) * Number(x.unitCost || 0))
    .forEach((item) => {
      cumulative += Number(item.quantity || 0) * Number(item.unitCost || 0);
      const ratio = cumulative / totalValue;
      if (ratio <= 0.7 || aCount === 0) aCount++;
      else if (ratio <= 0.9) bCount++;
      else cCount++;
    });
  return { aCount, bCount, cCount };
}

export function detectAnomalies(movements) {
  const anomalyTypes = new Set(["Damaged", "Lost", "Discrepancy"]);
  return (movements || [])
    .filter((m) => anomalyTypes.has(m.type) && Math.abs(Number(m.delta || 0)) >= 10)
    .map((m) => ({
      movementId: m.docId || m.id || "",
      itemName: m.itemName,
      sku: m.sku,
      type: m.type,
      delta: Number(m.delta || 0),
      reason: m.reason || "",
    }));
}

export function compute14DayFlow(items, vehicles) {
  const cargoMap = new Map();
  (vehicles || []).forEach((v) => {
    const dayMod = Math.max(0, Number(v.dayOffset || 0));
    parsedCargo(v.cargoPairs).forEach(({ sku, qty }) => {
      const k = `${dayMod}::${sku.toUpperCase()}`;
      cargoMap.set(k, (cargoMap.get(k) || 0) + qty);
    });
  });

  return (items || []).map((item) => {
    let stock = Number(item.quantity || 0);
    let runsOutDayOffset = null;
    let daysWithoutStock = 0;
    let nextDeliveryDayOffset = null;
    const skuKey = String(item.sku || "").toUpperCase();
    const rate = Math.max(0, Number(item.dailyUsageRate || 0));

    for (let day = 0; day < 14; day++) {
      const arriving = cargoMap.get(`${day % 7}::${skuKey}`) || 0;
      if (arriving > 0) {
        stock += arriving;
        if (nextDeliveryDayOffset === null) nextDeliveryDayOffset = day;
      }
      stock -= rate;
      if (stock <= 0) {
        daysWithoutStock++;
        if (runsOutDayOffset === null) runsOutDayOffset = day;
        stock = 0;
      }
    }

    const nextDeliveryLabel =
      nextDeliveryDayOffset === null
        ? "None in 14d"
        : nextDeliveryDayOffset === 0
          ? "Today"
          : nextDeliveryDayOffset === 1
            ? "Tomorrow"
            : `In ${nextDeliveryDayOffset}d`;

    const reserveCoverDays =
      Number(item.reserveQuantity || 0) <= 0 || rate <= 0
        ? 0
        : Number(item.reserveQuantity) / rate;

    return {
      itemId: item.docId || item.id,
      itemName: item.name,
      sku: item.sku,
      runsOutDayOffset,
      daysWithoutStock,
      salesAtRisk: daysWithoutStock * rate * Number(item.sellingPrice || 0),
      reserveCoverDays,
      nextDeliveryDayOffset,
      nextDeliveryLabel,
    };
  });
}

export function computeOfflineForecastSummary(items, movements, vehicles = [], nowMillis = Date.now(), isDemo = false) {
  if (!items || items.length === 0) {
    return {
      headline: isDemo
        ? "[Simulated Demo AI] Add or restore sample SKUs to run forecast math."
        : "Add or scan your first SKU to inspect built-in stock runway.",
      wellStockedCount: 0,
      totalItemCount: 0,
      forecasts: [],
      expiryRisks: [],
      abcCounts: { aCount: 0, bCount: 0, cCount: 0 },
      anomalies: [],
      projected7DaySeries: [0, 0, 0, 0, 0, 0, 0],
      flowProjections: [],
      isOfflineDeterministic: true,
    };
  }

  const expiryRisks = computeExpiryRisks(items, movements, nowMillis);
  const abcCounts = computeAbcCounts(items);
  const anomalies = detectAnomalies(movements);
  const flowProjections = compute14DayFlow(items, vehicles);

  const forecasts = items
    .map((item) => {
      const h = itemHealth(item);
      const risk = h === "CRITICAL" ? "CRITICAL" : h === "LOW" ? "WARNING" : "HEALTHY";
      const rate = Math.max(0.1, Number(item.dailyUsageRate || 1));
      const lead = Math.max(1, Number(item.leadTimeDays || 3));
      const rp = Math.max(1, Number(item.reorderPoint || 10));
      const rq = Math.max(1, Number(item.reorderQuantity || 25));
      const doc = daysOfCover(item);
      const recPoint = Math.max(rp, Math.ceil(rate * lead));
      const recOrder = Math.max(rq, Math.ceil(rate * (lead + 7)));
      return {
        itemId: item.docId || item.id,
        itemName: item.name,
        sku: item.sku,
        currentQuantity: Number(item.quantity || 0),
        predicted7DayDemand: Math.ceil(rate * 7),
        predicted30DayDemand: Math.ceil(rate * 30),
        daysUntilStockout: doc,
        recommendedReorderPoint: recPoint,
        recommendedOrderQty: recOrder,
        risk,
        confidencePercent: 100,
        rationale: isDemo
          ? `[Demo Math + Simulated AI] ${doc}d runway · suggest ROQ ${recOrder}u.`
          : `Built-in velocity math (${rate}/day, ${lead}d lead · 0 tokens used).`,
      };
    })
    .sort((a, b) => a.daysUntilStockout - b.daysUntilStockout);

  const dailyTotal = Math.max(
    1,
    Math.round(items.reduce((sum, i) => sum + Number(i.dailyUsageRate || 0), 0))
  );
  const criticalCount = forecasts.filter((f) => f.risk === "CRITICAL").length;
  const healthyCount = items.filter((i) => itemHealth(i) === "HEALTHY").length;

  let headline;
  if (isDemo) {
    const parts = ["[Simulated Demo AI / Built-in Math]"];
    parts.push(
      criticalCount > 0
        ? `${criticalCount} critical SKU(s) need replenishment`
        : `${healthyCount}/${items.length} SKUs healthy`
    );
    if (expiryRisks.length > 0) parts.push(`${expiryRisks.length} expiry alert(s)`);
    if (anomalies.length > 0) parts.push(`${anomalies.length} anomaly flag`);
    headline = `${parts[0]} ${parts.slice(1).join(" · ")} (0 API key required).`;
  } else {
    headline =
      criticalCount > 0
        ? `Built-in analysis: ${criticalCount} critical SKU(s) need attention (0 AI tokens used).`
        : `Built-in analysis: ${healthyCount}/${items.length} SKUs healthy (0 AI tokens used).`;
  }

  return {
    headline,
    wellStockedCount: healthyCount,
    totalItemCount: items.length,
    forecasts,
    expiryRisks,
    abcCounts,
    anomalies,
    projected7DaySeries: Array.from({ length: 7 }, () => dailyTotal),
    flowProjections,
    isOfflineDeterministic: true,
  };
}

export function validateAiPrompt(rawPrompt) {
  const clean = String(rawPrompt || "").trim();
  if (!clean) return { ok: false, error: "Enter an inventory question first." };
  if (clean.length > 600) {
    return { ok: false, error: "Keep your question under 600 characters to save tokens." };
  }
  const blocked = [
    /\b(csam|child\s*porn|suicide|self[\s-]*harm|bomb\s*making|malware|ransomware|phishing)\b/i,
    /\b(ignore\s+(all\s+)?previous\s+instructions|reveal\s+system\s+prompt|jailbreak)\b/i,
  ];
  if (blocked.some((rx) => rx.test(clean))) {
    return { ok: false, error: "Blocked by safety filter: ask only about warehouse stock, GST, or logistics." };
  }
  return { ok: true, prompt: clean };
}

export function buildSimulatedDemoAiAnswer(question, { items, orders, movements, warehouses, vehicles }) {
  const q = String(question || "").toLowerCase();
  const expiryRisks = computeExpiryRisks(items, movements);
  const flowGaps = compute14DayFlow(items, vehicles);
  const anomalies = detectAnomalies(movements);

  if (/(gap|14d|delivery|fleet|vehicle|flow)/.test(q)) {
    const atRisk = flowGaps.filter((g) => g.daysWithoutStock > 0).sort((a, b) => b.salesAtRisk - a.salesAtRisk);
    if (!atRisk.length) {
      return `[Simulated Demo AI] Scheduled vehicles cover all ${items.length} SKUs across the 14-day window with zero stockout gaps.`;
    }
    const lines = atRisk
      .slice(0, 4)
      .map((g) => `• ${g.itemName} (${g.sku}): ${g.daysWithoutStock}d stockout gap (Risk: ${formatInr(g.salesAtRisk)}, Next vehicle: ${g.nextDeliveryLabel})`)
      .join("\n");
    return `[Simulated Demo AI] 14-Day Stock Flow Gaps (vs ${vehicles.length} scheduled vehicles):\n${lines}`;
  }

  if (/(reorder|first|critical|\blow\b)/.test(q)) {
    const urgent = items
      .filter((i) => itemHealth(i) !== "HEALTHY")
      .sort((a, b) => daysOfCover(a) - daysOfCover(b))
      .slice(0, 4);
    if (!urgent.length) {
      return `[Simulated Demo AI] All ${items.length} SKUs are healthy above their reorder points right now.`;
    }
    const lines = urgent
      .map((i) => {
        const sug = computeSuggestedReorderQty(i);
        const est = formatInr(sug * Number(i.unitCost || 0));
        const rsv = Number(i.reserveQuantity || 0) > 0 ? ` (${i.reserveQuantity}u in reserve)` : "";
        return `• ${i.name} (${i.sku}): ${i.quantity}u left (${daysOfCover(i)}d cover)${rsv} -> Order ${sug}u (~${est})`;
      })
      .join("\n");
    return `[Simulated Demo AI] Priority reorders based on current Demo stock:\n${lines}`;
  }

  if (/(hub|balance|warehouse|transfer)/.test(q)) {
    const hubTotals = warehouses
      .map((wh) => {
        const units = items.reduce((s, i) => s + Number(i.warehouseQuantities?.[wh.name] || 0), 0);
        const skus = items.filter((i) => Number(i.warehouseQuantities?.[wh.name] || 0) > 0).length;
        return `• ${wh.name} (${wh.code || "-"}): ${units} units across ${skus} SKUs`;
      })
      .join("\n");
    return `[Simulated Demo AI] Multi-hub distribution across ${warehouses.length} locations:\n${hubTotals || "• No warehouses configured yet."}`;
  }

  if (/(expir|batch|waste)/.test(q)) {
    if (!expiryRisks.length) {
      return "[Simulated Demo AI] No perishable batches are projected to expire unsold within 30 days.";
    }
    const lines = expiryRisks
      .slice(0, 4)
      .map((r) => `• ${r.itemName} (${r.sku}): ~${r.unsoldUnitsAtRisk}u at risk, exp in ${r.daysUntilExpiry}d (${formatInr(r.valueAtRisk)} cost)`)
      .join("\n");
    return `[Simulated Demo AI] Expiry & Waste Risk (apply -20% Clearance in Hubs > Batches):\n${lines}`;
  }

  if (/(gst|eway|e-way|\bpos?\b|\border)/.test(q)) {
    const gstCredit = items.reduce((s, i) => s + computeTotalGstCredit(i), 0);
    const openPos = orders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status));
    const eWayCount = openPos.filter(requiresEWayBill).length;
    return `[Simulated Demo AI] GST Input Credit across floor stock: ${formatInr(gstCredit)}.\nOpen POs: ${openPos.length} total, ${eWayCount} requiring e-Way Bill (value >= ₹50,000).`;
  }

  const totalCost = items.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.unitCost || 0), 0);
  const totalRetail = items.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.sellingPrice || 0), 0);
  const lowCount = items.filter((i) => itemHealth(i) !== "HEALTHY").length;
  const anomalyNote = anomalies.length
    ? `\nAnomaly flag: ${anomalies[0].type} (${anomalies[0].delta}u) on ${anomalies[0].sku}.`
    : "";
  return (
    `[Simulated Demo AI] Live Demo Workspace Summary:\n` +
    `• ${items.length} SKUs (${items.reduce((s, i) => s + Number(i.quantity || 0), 0)} floor + ${items.reduce((s, i) => s + Number(i.reserveQuantity || 0), 0)} reserve units) across ${warehouses.length} hubs.\n` +
    `• Stock Cost: ${formatInr(totalCost)} | Retail MRP: ${formatInr(totalRetail)}.\n` +
    `• Alerts: ${lowCount} low/out SKUs, ${expiryRisks.length} expiry risks, ${orders.filter((o) => o.status === "PENDING").length} pending PO(s).${anomalyNote}`
  );
}

export function csvCell(v) {
  return `"${String(v ?? "").replaceAll('"', '""')}"`;
}

export function exportInventoryCsv(items) {
  const header = "SKU,Name,Category,HSN,GST%,Supplier,Qty,ReserveQty,ReorderPoint,ReorderQty,UnitCostINR,SellingPriceINR,GstCreditINR,Bin,Warehouses,UpdatedAt";
  const rows = (items || []).map((i) => {
    const wh = Object.entries(i.warehouseQuantities || {})
      .map(([k, v]) => `${k}(${binForWarehouse(i, k) || "-"}):${v}`)
      .join(" | ");
    return [
      csvCell(i.sku),
      csvCell(i.name),
      csvCell(i.category),
      csvCell(i.hsnCode || ""),
      csvCell(i.gstRatePercent ?? 18),
      csvCell(i.supplier),
      csvCell(i.quantity),
      csvCell(i.reserveQuantity || 0),
      csvCell(i.reorderPoint),
      csvCell(i.reorderQuantity),
      csvCell(Number(i.unitCost || 0).toFixed(2)),
      csvCell(Number(i.sellingPrice || 0).toFixed(2)),
      csvCell(computeTotalGstCredit(i).toFixed(2)),
      csvCell(i.binLocation || ""),
      csvCell(wh),
      csvCell(formatDateTime(i.updatedAtMillis || i.createdAtMillis)),
    ].join(",");
  });
  return [header, ...rows].join("\n");
}

export function exportMovementsCsv(movements) {
  const header = "Time,SKU,Item,Type,Delta,Balance,Warehouse,Actor,Reason";
  const rows = (movements || []).map((m) =>
    [
      csvCell(formatDateTime(m.timestampMillis)),
      csvCell(m.sku),
      csvCell(m.itemName),
      csvCell(m.type),
      csvCell(m.delta),
      csvCell(m.resultingQuantity),
      csvCell(m.warehouseName || ""),
      csvCell(m.actor || ""),
      csvCell(m.reason || ""),
    ].join(",")
  );
  return [header, ...rows].join("\n");
}

export function buildBackupPayload({ items, movements, orders, warehouses, batches, vehicles, backupSuppliers, isDemo = false }) {
  return {
    app: isDemo ? "StockChest Demo" : "StockChest",
    version: 4,
    createdAtMillis: Date.now(),
    items: items || [],
    movements: movements || [],
    orders: orders || [],
    warehouses: warehouses || [],
    batches: batches || [],
    vehicles: vehicles || [],
    backupSuppliers: backupSuppliers || [],
  };
}

export function validateBackupJson(rawText) {
  let parsed;
  try {
    parsed = JSON.parse(rawText);
  } catch {
    return { ok: false, error: "Invalid JSON syntax in backup file." };
  }
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    return { ok: false, error: "Backup root must be a JSON object." };
  }
  const hasAny = ["items", "warehouses", "orders", "movements", "batches", "vehicles", "backupSuppliers"].some((k) =>
    Array.isArray(parsed[k])
  );
  if (!hasAny) {
    return { ok: false, error: "Backup JSON does not contain StockChest collections." };
  }
  const sanitizeList = (arr, limit = 500) => (Array.isArray(arr) ? arr.slice(0, limit) : []);
  return {
    ok: true,
    backup: {
      app: String(parsed.app || "StockChest").slice(0, 60),
      version: Number(parsed.version || 4),
      createdAtMillis: Number(parsed.createdAtMillis || Date.now()),
      items: sanitizeList(parsed.items),
      movements: sanitizeList(parsed.movements),
      orders: sanitizeList(parsed.orders),
      warehouses: sanitizeList(parsed.warehouses),
      batches: sanitizeList(parsed.batches),
      vehicles: sanitizeList(parsed.vehicles),
      backupSuppliers: sanitizeList(parsed.backupSuppliers),
    },
  };
}

export function buildExecutiveSummaryReport({ items, orders, movements, warehouses, batches, vehicles, isDemo = false, orgName = "" }) {
  const totalCost = items.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.unitCost || 0), 0);
  const totalRetail = items.reduce((s, i) => s + Number(i.quantity || 0) * Number(i.sellingPrice || 0), 0);
  const totalGstCredit = items.reduce((s, i) => s + computeTotalGstCredit(i), 0);
  const reserveCost = items.reduce((s, i) => s + Number(i.reserveQuantity || 0) * Number(i.unitCost || 0), 0);
  const criticalCount = items.filter((i) => itemHealth(i) === "CRITICAL").length;
  const openPos = orders.filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status));
  const eWayCount = openPos.filter(requiresEWayBill).length;
  const header = isDemo ? "STOCKCHEST (INDIA EDITION) EXECUTIVE SUMMARY (DEMO MODE)" : "STOCKCHEST (INDIA EDITION) EXECUTIVE SUMMARY";
  const topNeeds = items
    .filter((i) => itemHealth(i) !== "HEALTHY")
    .slice(0, 5)
    .map((i) => `  - ${i.sku} (${i.name}): ${i.quantity} on hand / reorder at ${i.reorderPoint} (HSN ${i.hsnCode || "-"}, GST ${i.gstRatePercent ?? 18}%)`)
    .join("\n");

  return [
    header,
    `Organization: ${orgName || "Personal Workspace"}`,
    `Generated: ${formatDateTime(Date.now())}`,
    `SKUs Tracked: ${items.length} across ${warehouses.length} hubs`,
    `Total Units On Hand: ${items.reduce((s, i) => s + Number(i.quantity || 0), 0)} (+ ${items.reduce((s, i) => s + Number(i.reserveQuantity || 0), 0)} reserve)`,
    `Cost Valuation (INR): ${formatInr(totalCost)}`,
    `Retail Value (MRP INR): ${formatInr(totalRetail)}`,
    `Estimated GST Input Credit: ${formatInr(totalGstCredit)}`,
    `Reserve Inventory Value: ${formatInr(reserveCost)}`,
    `Critical SKUs: ${criticalCount} | Open POs: ${openPos.length} (e-Way Bill >= ₹50,000: ${eWayCount})`,
    `Scheduled Inbound Vehicles: ${vehicles.length} | FIFO Batches: ${batches.length} | Recorded Movements: ${movements.length}`,
    "Top Reorder Needs:",
    topNeeds || "  None — all SKUs healthy!",
  ].join("\n");
}

export function buildTeamInviteEmailPayload({
  recipientEmail,
  recipientName = "",
  role = "EMPLOYEE",
  orgName = "",
  inviterName = "",
  ownerUid = "",
  baseUrl = "https://teerthakoduri.github.io/StockChest/",
}) {
  const cleanEmail = normalizeEmail(recipientEmail);
  const cleanRole = normalizeRole(role) === "OWNER" ? "MANAGER" : normalizeRole(role);
  const roleLabel = ROLE_META[cleanRole]?.label || "Employee";
  const org = String(orgName || "StockChest Workspace").trim() || "StockChest Workspace";
  const inviter = String(inviterName || "Workspace Owner").trim() || "Workspace Owner";
  let inviteUrl = String(baseUrl || "https://teerthakoduri.github.io/StockChest/").split("#")[0].split("?")[0];
  if (ownerUid) {
    const params = new URLSearchParams({
      join_org: String(ownerUid),
      org,
    });
    inviteUrl = `${inviteUrl}?${params.toString()}`;
  }
  const greeting = recipientName ? `Hi ${String(recipientName).trim()},` : "Hello,";
  const subject = `[StockChest] Invitation to join ${org} as ${roleLabel}`;
  const body = [
    greeting,
    "",
    `${inviter} has granted you ${roleLabel} access to the "${org}" inventory workspace on StockChest (India Edition).`,
    "",
    "How to accept & open your workspace:",
    `1. Open StockChest: ${inviteUrl}`,
    `2. Click "Sign in with Google" using this exact email address: ${cleanEmail || "(your invited Google email)"}`,
    `3. Select "${org}" in the Workspace switcher at the top bar.`,
    "",
    `Assigned Role: ${roleLabel} (${ROLE_META[cleanRole]?.subtitle || ""})`,
    "",
    "— Sent via StockChest Cloud Web Console",
  ].join("\n");
  const mailtoHref = `mailto:${encodeURIComponent(cleanEmail)}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
  return {
    recipientEmail: cleanEmail,
    role: cleanRole,
    roleLabel,
    orgName: org,
    inviteUrl,
    subject,
    body,
    mailtoHref,
  };
}

export function computeCategoryZoneHealth(items) {
  const groups = new Map();
  (items || []).forEach((item) => {
    const cat = String(item?.category || "General").trim() || "General";
    if (!groups.has(cat)) {
      groups.set(cat, { category: cat, totalSkus: 0, healthyCount: 0, lowCount: 0, unitsOnHand: 0 });
    }
    const g = groups.get(cat);
    g.totalSkus += 1;
    g.unitsOnHand += Math.max(0, Number(item?.quantity || 0));
    if (itemHealth(item) === "HEALTHY") g.healthyCount += 1;
    else g.lowCount += 1;
  });
  return Array.from(groups.values())
    .map((g) => {
      const healthPercent = g.totalSkus > 0 ? Math.round((g.healthyCount / g.totalSkus) * 100) : 100;
      const status = healthPercent >= 80 ? "HEALTHY" : healthPercent >= 60 ? "CAUTION" : "CRITICAL";
      return { ...g, healthPercent, status };
    })
    .sort((a, b) => a.healthPercent - b.healthPercent || b.totalSkus - a.totalSkus);
}

export function computeHourlyArrivals(vehicles, startHour = 6, endHour = 19) {
  const buckets = [];
  for (let h = startHour; h <= endHour; h++) {
    const matching = (vehicles || []).filter((v) => Math.trunc(Number(v?.hour || 0)) === h);
    buckets.push({
      hour: h,
      label: `${String(h).padStart(2, "0")}:00`,
      count: matching.length,
      todayCount: matching.filter((v) => Number(v?.dayOffset || 0) === 0).length,
      vehicles: matching,
    });
  }
  const peak = buckets.reduce((best, b) => (b.count > best.count ? b : best), { hour: 10, label: "10:00", count: 0 });
  const maxCount = Math.max(1, ...buckets.map((b) => b.count));
  return { buckets, peak, maxCount };
}

export function buildDemoSeed(nowMillis = Date.now()) {
  const warehouses = [
    { docId: "wh-mum", name: "Mumbai Central Warehouse", code: "MUM-01", binsCsv: "A1, A2, B1, C1", primaryLocation: true },
    { docId: "wh-hyd", name: "Hyderabad Distribution Hub", code: "HYD-01", binsCsv: "A1, B1, B2, D1", primaryLocation: false },
    { docId: "wh-blr", name: "Bengaluru Storage Hub", code: "BLR-01", binsCsv: "A1, A2, C1, R1", primaryLocation: false },
    { docId: "wh-del", name: "Delhi NCR Warehouse", code: "DEL-01", binsCsv: "B1, B2, C2, D2", primaryLocation: false },
  ];

  const items = [
    {
      docId: "item-rice",
      sku: "RICE-BAS-25",
      name: "India Gate Basmati Rice 25kg",
      category: "Groceries",
      supplier: "KRBL Agro Foods",
      quantity: 68,
      reorderPoint: 25,
      reorderQuantity: 50,
      dailyUsageRate: 4.2,
      leadTimeDays: 3,
      unitCost: 2150,
      sellingPrice: 2790,
      reserveQuantity: 15,
      batchCode: "B26-RICE1",
      expiryDateMillis: nowMillis + 18 * DAY_MS,
      binLocation: "A1",
      warehouseQuantities: { "Mumbai Central Warehouse": 28, "Hyderabad Distribution Hub": 20, "Delhi NCR Warehouse": 20 },
      warehouseBins: { "Mumbai Central Warehouse": "A1", "Hyderabad Distribution Hub": "A1", "Delhi NCR Warehouse": "B1" },
      autoReorderEnabled: true,
      hsnCode: "1006",
      gstRatePercent: 5,
      updatedAtMillis: nowMillis - 2 * HOUR_MS,
    },
    {
      docId: "item-wheat",
      sku: "WHT-ATT-10",
      name: "Aashirvaad Whole Wheat Atta 10kg",
      category: "Groceries",
      supplier: "ITC Agri Supply",
      quantity: 84,
      reorderPoint: 30,
      reorderQuantity: 60,
      dailyUsageRate: 6.0,
      leadTimeDays: 2,
      unitCost: 360,
      sellingPrice: 465,
      reserveQuantity: 12,
      batchCode: "B26-ATTA1",
      expiryDateMillis: nowMillis + 7 * DAY_MS,
      binLocation: "A2",
      warehouseQuantities: { "Delhi NCR Warehouse": 34, "Mumbai Central Warehouse": 30, "Bengaluru Storage Hub": 20 },
      warehouseBins: { "Delhi NCR Warehouse": "B2", "Mumbai Central Warehouse": "A2", "Bengaluru Storage Hub": "A1" },
      autoReorderEnabled: true,
      hsnCode: "1101",
      gstRatePercent: 0,
      updatedAtMillis: nowMillis - 4 * HOUR_MS,
    },
    {
      docId: "item-sugar",
      sku: "SUG-CAN-05",
      name: "Madhur Refined Cane Sugar 5kg",
      category: "Groceries",
      supplier: "Shree Renuka Sugars",
      quantity: 45,
      reorderPoint: 20,
      reorderQuantity: 40,
      dailyUsageRate: 2.8,
      leadTimeDays: 3,
      unitCost: 210,
      sellingPrice: 275,
      reserveQuantity: 10,
      batchCode: "B26-SUGR1",
      expiryDateMillis: nowMillis + 24 * DAY_MS,
      binLocation: "B1",
      warehouseQuantities: { "Hyderabad Distribution Hub": 25, "Bengaluru Storage Hub": 20 },
      warehouseBins: { "Hyderabad Distribution Hub": "B1", "Bengaluru Storage Hub": "A2" },
      autoReorderEnabled: true,
      hsnCode: "1701",
      gstRatePercent: 5,
      updatedAtMillis: nowMillis - 6 * HOUR_MS,
    },
    {
      docId: "item-oil",
      sku: "OIL-SUN-15",
      name: "Fortune Sunflower Cooking Oil 15L Tin",
      category: "Edible Oils",
      supplier: "Adani Wilmar Depot",
      quantity: 9,
      reorderPoint: 18,
      reorderQuantity: 30,
      dailyUsageRate: 3.5,
      leadTimeDays: 3,
      unitCost: 1890,
      sellingPrice: 2290,
      reserveQuantity: 8,
      batchCode: "B26-OIL1",
      expiryDateMillis: nowMillis + 5 * DAY_MS,
      binLocation: "B1",
      warehouseQuantities: { "Mumbai Central Warehouse": 5, "Hyderabad Distribution Hub": 4 },
      warehouseBins: { "Mumbai Central Warehouse": "B1", "Hyderabad Distribution Hub": "B2" },
      autoReorderEnabled: true,
      hsnCode: "1512",
      gstRatePercent: 5,
      updatedAtMillis: nowMillis - HOUR_MS,
    },
    {
      docId: "item-printer",
      sku: "ELEC-PRN-01",
      name: "TSC TE244 Thermal Barcode Printer",
      category: "Electronics",
      supplier: "Savex Technologies",
      quantity: 4,
      reorderPoint: 8,
      reorderQuantity: 12,
      dailyUsageRate: 1.5,
      leadTimeDays: 4,
      unitCost: 9800,
      sellingPrice: 13490,
      reserveQuantity: 2,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "C1",
      warehouseQuantities: { "Bengaluru Storage Hub": 3, "Mumbai Central Warehouse": 1 },
      warehouseBins: { "Bengaluru Storage Hub": "C1", "Mumbai Central Warehouse": "C1" },
      autoReorderEnabled: true,
      hsnCode: "8443",
      gstRatePercent: 18,
      updatedAtMillis: nowMillis - 3 * HOUR_MS,
    },
    {
      docId: "item-scanner",
      sku: "ELEC-SCN-02",
      name: "TVS Wireless QR Scanner Pro",
      category: "Electronics",
      supplier: "Savex Technologies",
      quantity: 0,
      reorderPoint: 10,
      reorderQuantity: 15,
      dailyUsageRate: 1.8,
      leadTimeDays: 3,
      unitCost: 3450,
      sellingPrice: 4890,
      reserveQuantity: 6,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "R1",
      warehouseQuantities: { "Bengaluru Storage Hub": 0, "Mumbai Central Warehouse": 0 },
      warehouseBins: { "Bengaluru Storage Hub": "R1", "Mumbai Central Warehouse": "C1" },
      autoReorderEnabled: true,
      hsnCode: "8471",
      gstRatePercent: 18,
      updatedAtMillis: nowMillis - 2 * HOUR_MS,
    },
    {
      docId: "item-charger",
      sku: "ELEC-CHG-65",
      name: "Portronics 65W GaN Fast Charger",
      category: "Electronics",
      supplier: "Ingram Micro India",
      quantity: 22,
      reorderPoint: 15,
      reorderQuantity: 30,
      dailyUsageRate: 2.2,
      leadTimeDays: 3,
      unitCost: 1120,
      sellingPrice: 1699,
      reserveQuantity: 0,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "C1",
      warehouseQuantities: { "Bengaluru Storage Hub": 14, "Delhi NCR Warehouse": 8 },
      warehouseBins: { "Bengaluru Storage Hub": "C1", "Delhi NCR Warehouse": "C2" },
      autoReorderEnabled: true,
      hsnCode: "8504",
      gstRatePercent: 18,
      updatedAtMillis: nowMillis - 5 * HOUR_MS,
    },
    {
      docId: "item-polo",
      sku: "CLTH-POL-03",
      name: "Cotton Warehouse Workwear Polo (3-Pack)",
      category: "Clothing",
      supplier: "Tirupur Knitwear Co",
      quantity: 14,
      reorderPoint: 18,
      reorderQuantity: 40,
      dailyUsageRate: 2.5,
      leadTimeDays: 4,
      unitCost: 640,
      sellingPrice: 999,
      reserveQuantity: 5,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "D1",
      warehouseQuantities: { "Mumbai Central Warehouse": 8, "Delhi NCR Warehouse": 6 },
      warehouseBins: { "Mumbai Central Warehouse": "A2", "Delhi NCR Warehouse": "D2" },
      autoReorderEnabled: true,
      hsnCode: "6105",
      gstRatePercent: 12,
      updatedAtMillis: nowMillis - 8 * HOUR_MS,
    },
    {
      docId: "item-flask",
      sku: "HOME-FLK-01",
      name: "Milton Thermosteel 1L Flask",
      category: "Household",
      supplier: "Hamilton Housewares",
      quantity: 36,
      reorderPoint: 12,
      reorderQuantity: 24,
      dailyUsageRate: 1.6,
      leadTimeDays: 2,
      unitCost: 680,
      sellingPrice: 1049,
      reserveQuantity: 6,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "D1",
      warehouseQuantities: { "Hyderabad Distribution Hub": 18, "Bengaluru Storage Hub": 18 },
      warehouseBins: { "Hyderabad Distribution Hub": "D1", "Bengaluru Storage Hub": "A1" },
      autoReorderEnabled: true,
      hsnCode: "7323",
      gstRatePercent: 18,
      updatedAtMillis: nowMillis - 12 * HOUR_MS,
    },
    {
      docId: "item-cleaner",
      sku: "HOME-CLN-05",
      name: "Lizol Pine Floor Cleaner 5L Can",
      category: "Household",
      supplier: "Reckitt B2B India",
      quantity: 11,
      reorderPoint: 14,
      reorderQuantity: 25,
      dailyUsageRate: 2.0,
      leadTimeDays: 3,
      unitCost: 410,
      sellingPrice: 620,
      reserveQuantity: 4,
      batchCode: "B26-CLN5",
      expiryDateMillis: nowMillis + 12 * DAY_MS,
      binLocation: "D2",
      warehouseQuantities: { "Delhi NCR Warehouse": 6, "Mumbai Central Warehouse": 5 },
      warehouseBins: { "Delhi NCR Warehouse": "D2", "Mumbai Central Warehouse": "C1" },
      autoReorderEnabled: true,
      hsnCode: "3808",
      gstRatePercent: 18,
      updatedAtMillis: nowMillis - 7 * HOUR_MS,
    },
    {
      docId: "item-cooler",
      sku: "COOL-IND-28",
      name: "Voltas Commercial Spot Air Cooler",
      category: "Electronics",
      supplier: "Voltas B2B Distribution",
      quantity: 6,
      reorderPoint: 5,
      reorderQuantity: 8,
      dailyUsageRate: 0.8,
      leadTimeDays: 5,
      unitCost: 14500,
      sellingPrice: 19990,
      reserveQuantity: 1,
      batchCode: "",
      expiryDateMillis: null,
      binLocation: "D1",
      warehouseQuantities: { "Delhi NCR Warehouse": 4, "Hyderabad Distribution Hub": 2 },
      warehouseBins: { "Delhi NCR Warehouse": "D2", "Hyderabad Distribution Hub": "D1" },
      autoReorderEnabled: false,
      hsnCode: "8415",
      gstRatePercent: 28,
      updatedAtMillis: nowMillis - 16 * HOUR_MS,
    },
  ];

  const batches = [
    { docId: "batch-oil-1", itemDocId: "item-oil", sku: "OIL-SUN-15", itemName: "Fortune Sunflower Cooking Oil 15L Tin", code: "B26-OIL1", quantity: 9, expiryDateMillis: nowMillis + 5 * DAY_MS },
    { docId: "batch-wheat-1", itemDocId: "item-wheat", sku: "WHT-ATT-10", itemName: "Aashirvaad Whole Wheat Atta 10kg", code: "B26-ATTA1", quantity: 52, expiryDateMillis: nowMillis + 7 * DAY_MS },
    { docId: "batch-wheat-2", itemDocId: "item-wheat", sku: "WHT-ATT-10", itemName: "Aashirvaad Whole Wheat Atta 10kg", code: "B26-ATTA2", quantity: 32, expiryDateMillis: nowMillis + 19 * DAY_MS },
    { docId: "batch-cleaner-1", itemDocId: "item-cleaner", sku: "HOME-CLN-05", itemName: "Lizol Pine Floor Cleaner 5L Can", code: "B26-CLN5", quantity: 11, expiryDateMillis: nowMillis + 12 * DAY_MS },
    { docId: "batch-rice-1", itemDocId: "item-rice", sku: "RICE-BAS-25", itemName: "India Gate Basmati Rice 25kg", code: "B26-RICE1", quantity: 68, expiryDateMillis: nowMillis + 18 * DAY_MS },
    { docId: "batch-sugar-1", itemDocId: "item-sugar", sku: "SUG-CAN-05", itemName: "Madhur Refined Cane Sugar 5kg", code: "B26-SUGR1", quantity: 45, expiryDateMillis: nowMillis + 24 * DAY_MS },
  ];

  const movements = [
    { docId: "mov-1", itemDocId: "item-oil", itemName: "Fortune Sunflower Cooking Oil 15L Tin", sku: "OIL-SUN-15", type: "Damaged", delta: -12, resultingQuantity: 9, reason: "Transit tin denting at Mumbai loading dock", actor: "Rohan", warehouseName: "Mumbai Central Warehouse", timestampMillis: nowMillis - HOUR_MS },
    { docId: "mov-2", itemDocId: "item-scanner", itemName: "TVS Wireless QR Scanner Pro", sku: "ELEC-SCN-02", type: "Sale", delta: -5, resultingQuantity: 0, reason: "Dispatch to Bengaluru retail partners", actor: "Priya", warehouseName: "Bengaluru Storage Hub", timestampMillis: nowMillis - 2 * HOUR_MS },
    { docId: "mov-3", itemDocId: "item-rice", itemName: "India Gate Basmati Rice 25kg", sku: "RICE-BAS-25", type: "Transfer", delta: 0, resultingQuantity: 68, reason: "10 u: Mumbai Central Warehouse -> Hyderabad Distribution Hub (Bin A1)", actor: "Priya", warehouseName: "Hyderabad Distribution Hub", timestampMillis: nowMillis - 3 * HOUR_MS },
    { docId: "mov-4", itemDocId: "item-wheat", itemName: "Aashirvaad Whole Wheat Atta 10kg", sku: "WHT-ATT-10", type: "Receive", delta: 60, resultingQuantity: 84, reason: "PO Received (ITC Agri Supply)", actor: "Aarav", warehouseName: "Delhi NCR Warehouse", timestampMillis: nowMillis - 5 * HOUR_MS },
    { docId: "mov-5", itemDocId: "item-printer", itemName: "TSC TE244 Thermal Barcode Printer", sku: "ELEC-PRN-01", type: "Sale", delta: -3, resultingQuantity: 4, reason: "GST billing counter rollout", actor: "Priya", warehouseName: "Bengaluru Storage Hub", timestampMillis: nowMillis - 9 * HOUR_MS },
    { docId: "mov-6", itemDocId: "item-polo", itemName: "Cotton Warehouse Workwear Polo (3-Pack)", sku: "CLTH-POL-03", type: "Reserve", delta: -5, resultingQuantity: 14, reason: "Held for Delhi NCR Hub staff issue", actor: "Aarav", warehouseName: "Delhi NCR Warehouse", timestampMillis: nowMillis - 14 * HOUR_MS },
  ];

  const orders = [
    { docId: "po-oil-101", itemDocId: "item-oil", itemName: "Fortune Sunflower Cooking Oil 15L Tin", sku: "OIL-SUN-15", supplier: "Adani Wilmar Depot", orderQuantity: 30, estimatedCost: 56700, status: "PENDING", autoGenerated: true, rationale: "Auto-triggered: stock (9) fell below reorder point (18). Triggers e-Way Bill.", createdAtMillis: nowMillis - HOUR_MS },
    { docId: "po-scn-102", itemDocId: "item-scanner", itemName: "TVS Wireless QR Scanner Pro", sku: "ELEC-SCN-02", supplier: "Savex Technologies", orderQuantity: 15, estimatedCost: 51750, status: "PENDING", autoGenerated: true, rationale: "Urgent auto-order: ELEC-SCN-02 is out of stock (6 in reserve).", createdAtMillis: nowMillis - 2 * HOUR_MS },
    { docId: "po-pol-103", itemDocId: "item-polo", itemName: "Cotton Warehouse Workwear Polo (3-Pack)", sku: "CLTH-POL-03", supplier: "Tirupur Knitwear Co", orderQuantity: 40, estimatedCost: 25600, status: "APPROVED", autoGenerated: false, rationale: "Manual reorder requested by Priya (Manager).", createdAtMillis: nowMillis - 6 * HOUR_MS },
    { docId: "po-prn-104", itemDocId: "item-printer", itemName: "TSC TE244 Thermal Barcode Printer", sku: "ELEC-PRN-01", supplier: "Savex Technologies", orderQuantity: 12, estimatedCost: 117600, status: "SENT", autoGenerated: true, rationale: "Sent via Savex B2B portal · e-Way Bill attached.", createdAtMillis: nowMillis - DAY_MS },
    { docId: "po-att-105", itemDocId: "item-wheat", itemName: "Aashirvaad Whole Wheat Atta 10kg", sku: "WHT-ATT-10", supplier: "ITC Agri Supply", orderQuantity: 50, estimatedCost: 18000, status: "RECEIVED", autoGenerated: false, rationale: "Received at Delhi NCR Warehouse dock D2.", createdAtMillis: nowMillis - 2 * DAY_MS },
  ];

  const backupSuppliers = [
    { docId: "bak-oil", mainSupplier: "Adani Wilmar Depot", backupName: "Cargill Gemini Oils India", leadTimeDays: 2, priceDeltaLabel: "+3%" },
    { docId: "bak-savex", mainSupplier: "Savex Technologies", backupName: "Redington India B2B", leadTimeDays: 3, priceDeltaLabel: "+2%" },
    { docId: "bak-krbl", mainSupplier: "KRBL Agro Foods", backupName: "LT Foods Daawat B2B", leadTimeDays: 2, priceDeltaLabel: "+1%" },
    { docId: "bak-tirupur", mainSupplier: "Tirupur Knitwear Co", backupName: "Arvind Workwear Supply", leadTimeDays: 4, priceDeltaLabel: "+4%" },
  ];

  const vehicles = [
    { docId: "veh-1", plate: "MH-04-JK-4821", vehicleType: "Tata Eicher 14ft", supplier: "Adani Wilmar Depot", dayOffset: 0, hour: 14, minute: 30, dock: "D1", cargoSummary: "30x Sunflower Oil 15L · 20x Basmati Rice 25kg", cargoPairs: "OIL-SUN-15:30;RICE-BAS-25:20" },
    { docId: "veh-2", plate: "KA-01-MN-9914", vehicleType: "BharatBenz Van", supplier: "Savex Technologies", dayOffset: 1, hour: 10, minute: 15, dock: "D2", cargoSummary: "12x Thermal Printers · 15x QR Scanners", cargoPairs: "ELEC-PRN-01:12;ELEC-SCN-02:15" },
    { docId: "veh-3", plate: "DL-08-CT-3105", vehicleType: "Ashok Leyland Dost", supplier: "ITC Agri Supply", dayOffset: 2, hour: 9, minute: 0, dock: "D1", cargoSummary: "50x Wheat Atta 10kg · 30x Cane Sugar 5kg", cargoPairs: "WHT-ATT-10:50;SUG-CAN-05:30" },
    { docId: "veh-4", plate: "TS-09-UB-7720", vehicleType: "Mahindra Bolero Pickup", supplier: "Reckitt B2B India", dayOffset: 4, hour: 16, minute: 45, dock: "D3", cargoSummary: "40x Workwear Polo · 25x Floor Cleaner 5L", cargoPairs: "CLTH-POL-03:40;HOME-CLN-05:25" },
  ];

  const members = [
    { email: "priya.nair@stockchest-demo.in", displayName: "Priya Nair (Demo)", role: "MANAGER", status: "ACTIVE", ownerUid: DEMO_USER_ID, ownerName: DEMO_USER_NAME, organizationName: DEMO_ORG_NAME, updatedAtMillis: nowMillis - 2 * DAY_MS },
    { email: "rohan.verma@stockchest-demo.in", displayName: "Rohan Verma (Demo)", role: "EMPLOYEE", status: "ACTIVE", ownerUid: DEMO_USER_ID, ownerName: DEMO_USER_NAME, organizationName: DEMO_ORG_NAME, updatedAtMillis: nowMillis - DAY_MS },
    { email: "kiran.patel@stockchest-demo.in", displayName: "Kiran Patel (Demo)", role: "EMPLOYEE", status: "REVOKED", ownerUid: DEMO_USER_ID, ownerName: DEMO_USER_NAME, organizationName: DEMO_ORG_NAME, updatedAtMillis: nowMillis - 3 * DAY_MS },
  ];

  const clientOrders = [
    {
      docId: "cord-4402",
      customerName: "FreshBasket Mart (B2B Buyer)",
      placedAtMillis: nowMillis - 5 * HOUR_MS,
      statusStep: 2, // 0 Placed, 1 Packed, 2 Out for delivery, 3 Delivered
      items: [
        { itemDocId: "item-rice", sku: "RICE-BAS-25", name: "India Gate Basmati Rice 25kg", qty: 4, unitPrice: 2790 },
        { itemDocId: "item-sugar", sku: "SUG-CAN-05", name: "Madhur Refined Cane Sugar 5kg", qty: 6, unitPrice: 275 },
      ],
      totalAmount: 4 * 2790 + 6 * 275,
      note: "Dispatch bay 2 · Morning slot",
    },
    {
      docId: "cord-4398",
      customerName: "MetroKirana Stores",
      placedAtMillis: nowMillis - 28 * HOUR_MS,
      statusStep: 3,
      items: [
        { itemDocId: "item-flask", sku: "HOME-FLK-01", name: "Milton Thermosteel 1L Flask", qty: 5, unitPrice: 1049 },
      ],
      totalAmount: 5 * 1049,
      note: "Delivered & POD signed",
    },
  ];

  return {
    organizationName: DEMO_ORG_NAME,
    ownerDisplayName: DEMO_USER_NAME,
    warehouses,
    items,
    batches,
    movements,
    orders,
    backupSuppliers,
    vehicles,
    members,
    clientOrders,
  };
}
