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

export function classifyIndianSkuWithAi({
  name = "",
  category = "",
  unitCost = 0,
  dailyUsageRate = 2,
  leadTimeDays = 3,
} = {}) {
  const txt = `${name} ${category}`.toLowerCase();
  const rules = [
    { rx: /(atta|wheat\s*flour|maida|besan|raw\s*grain|unbranded\s*grain)/, cat: "Groceries", hsn: "1101", gst: 0, margin: 22 },
    { rx: /(rice|basmati|sona\s*masoori|dal|pulses|sugar|cane|salt|spice|masala)/, cat: "Groceries", hsn: "1006", gst: 5, margin: 24 },
    { rx: /(oil|sunflower|mustard|groundnut|ghee|butter|dairy|paneer|milk)/, cat: "Edible Oils", hsn: "1512", gst: 5, margin: 21 },
    { rx: /(tea|coffee|biscuit|snack|noodle|jam|sauce|beverage)/, cat: "FMCG & Beverages", hsn: "2106", gst: 12, margin: 28 },
    { rx: /(polo|shirt|apparel|uniform|workwear|jacket|jeans|cotton|trouser|cloth)/, cat: "Apparel", hsn: "6105", gst: 12, margin: 40 },
    { rx: /(cleaner|detergent|lizol|phenyl|sanitizer|soap|shampoo|hygiene|surf)/, cat: "Home Care", hsn: "3402", gst: 18, margin: 32 },
    { rx: /(flask|thermos|bottle|steel|utensil|container|box|carton|tape|packaging)/, cat: "Home & Kitchen", hsn: "9617", gst: 18, margin: 36 },
    { rx: /(printer|thermal|pos|scanner|barcode|qr|laptop|monitor|mouse|keyboard)/, cat: "Electronics", hsn: "8443", gst: 18, margin: 35 },
    { rx: /(charger|cable|adapter|power\s*bank|battery|led|bulb|switch)/, cat: "Electronics", hsn: "8504", gst: 18, margin: 42 },
    { rx: /(air\s*condition|ac\b|chiller|freezer|fridge|compressor|cooler)/, cat: "Appliances", hsn: "8415", gst: 28, margin: 25 },
  ];

  const matched = rules.find((r) => r.rx.test(txt));
  const resolvedCat = matched ? matched.cat : (String(category || "").trim() || "General");
  const resolvedHsn = matched ? matched.hsn : "9999";
  const resolvedGst = matched ? matched.gst : 18;
  const suggestedMarginPct = matched ? matched.margin : 30;
  const cost = Math.max(0, Number(unitCost || 0));
  const suggestedSellingPrice = cost > 0 ? Math.round(cost * (1 + suggestedMarginPct / 100)) : 399;
  const rate = Math.max(0.5, Number(dailyUsageRate || 2));
  const lead = Math.max(1, Number(leadTimeDays || 3));
  const safetyBuffer = Math.max(4, Math.ceil(rate * 2));
  const suggestedReorderPoint = Math.ceil(rate * lead + safetyBuffer);
  const suggestedReorderQty = Math.max(12, Math.ceil(rate * (lead + 8)));

  return {
    category: resolvedCat,
    hsnCode: resolvedHsn,
    gstRatePercent: resolvedGst,
    suggestedMarginPct,
    suggestedSellingPrice,
    suggestedReorderPoint,
    suggestedReorderQty,
    confidenceNote: matched
      ? `AI matched Indian HSN ${resolvedHsn} (${resolvedGst}% GST) + ${lead}d lead safety buffer.`
      : `AI applied default general B2B HSN ${resolvedHsn} (${resolvedGst}% GST) & safety stock.`,
  };
}

export function computeCrossHubRebalances(items, warehouses) {
  const hubNames = (warehouses || []).map((w) => w.name).filter(Boolean);
  if (hubNames.length < 2) return [];
  const proposals = [];

  (items || []).forEach((item) => {
    const whMap = item?.warehouseQuantities || {};
    const entries = hubNames.map((name) => ({
      name,
      qty: Math.max(0, Number(whMap[name] || 0)),
    }));
    const richest = entries.slice().sort((a, b) => b.qty - a.qty)[0];
    const starving = entries
      .filter((e) => e.name !== richest.name && e.qty <= 2)
      .sort((a, b) => a.qty - b.qty)[0];

    if (richest && starving && richest.qty >= 10) {
      const moveQty = Math.min(Math.floor(richest.qty * 0.35), Math.max(4, Math.ceil(Number(item.reorderPoint || 10) * 0.4)));
      if (moveQty >= 3 && richest.qty - moveQty >= 4) {
        const destHubObj = (warehouses || []).find((w) => w.name === starving.name);
        const destBin = binForWarehouse(item, starving.name) || parsedBins(destHubObj?.binsCsv || "A1")[0] || "A1";
        proposals.push({
          itemDocId: item.docId || item.id,
          sku: item.sku,
          itemName: item.name,
          fromHub: richest.name,
          toHub: starving.name,
          fromQty: richest.qty,
          toQty: starving.qty,
          qty: moveQty,
          destBin,
          savingEstimate: moveQty * Number(item.unitCost || 0),
        });
      }
    }
  });

  return proposals.sort((a, b) => b.savingEstimate - a.savingEstimate);
}

export function computeAiCommandCenter({
  items = [],
  orders = [],
  movements = [],
  warehouses = [],
  batches = [],
  vehicles = [],
  backups = [],
  whatIf = {},
} = {}, nowMillis = Date.now()) {
  const demandShiftPct = Math.max(-40, Math.min(150, Number(whatIf?.demandShiftPct || 0)));
  const leadShiftDays = Math.max(0, Math.min(10, Math.trunc(Number(whatIf?.leadShiftDays || 0))));
  const demandMult = 1 + demandShiftPct / 100;

  const openOrderItemIds = new Set(
    (orders || []).filter((o) => ["PENDING", "APPROVED", "SENT"].includes(o.status)).map((o) => o.itemDocId)
  );
  const expiryRisks = computeExpiryRisks(items, movements, nowMillis);
  const flowProjections = compute14DayFlow(items, vehicles);
  const anomalies = detectAnomalies(movements);
  const crossHubTransfers = computeCrossHubRebalances(items, warehouses);
  const backupBySupplier = new Map(
    (backups || []).map((b) => [String(b.mainSupplier || "").trim().toLowerCase(), b])
  );

  const simForecasts = (items || []).map((item) => {
    const qty = Math.max(0, Number(item.quantity || 0));
    const simRate = Math.max(0.1, Number(item.dailyUsageRate || 1) * demandMult);
    const simLead = Math.max(1, Number(item.leadTimeDays || 3) + leadShiftDays);
    const simDoc = Math.floor(qty / simRate);
    const simReorderPt = Math.max(Number(item.reorderPoint || 10), Math.ceil(simRate * (simLead + 2)));
    const simOrderQty = Math.max(Number(item.reorderQuantity || 20), Math.ceil(simRate * (simLead + 7)));
    const risk = qty <= 0 || simDoc <= simLead ? "CRITICAL" : qty <= simReorderPt ? "WARNING" : "HEALTHY";
    return {
      item,
      qty,
      simRate,
      simLead,
      simDoc,
      simReorderPt,
      simOrderQty,
      risk,
      estPoCost: simOrderQty * Number(item.unitCost || 0),
    };
  });

  const priorityActions = [];
  const skuInsights = {};

  simForecasts.forEach((f) => {
    const i = f.item;
    const hasOpenPo = openOrderItemIds.has(i.docId);
    const rsv = Number(i.reserveQuantity || 0);
    const exp = daysUntilExpiry(i.expiryDateMillis, nowMillis);

    if (rsv > 0 && f.risk === "CRITICAL") {
      priorityActions.push({
        id: `act_rsv_${i.docId}`,
        kind: "RELEASE_RESERVE",
        urgency: "CRITICAL",
        title: `Release ${rsv}u safety reserve for ${i.sku}`,
        detail: `${i.name} has ${f.qty}u on hand (${f.simDoc}d cover under sim) with ${rsv}u locked in reserve vault.`,
        impactInr: rsv * Number(i.sellingPrice || i.unitCost || 0),
        metricsLabel: `+${Math.round(rsv / f.simRate)}d instant runway`,
        payload: { itemDocId: i.docId },
      });
      skuInsights[i.docId] = {
        pillText: `AI: ${f.simDoc}d runway · Release ${rsv}u reserve`,
        tone: "crit",
        actionKind: "RELEASE_RESERVE",
        actionLabel: `Release ${rsv}u Reserve`,
        payload: { itemDocId: i.docId },
      };
      return;
    }

    if (f.risk !== "HEALTHY" && !hasOpenPo) {
      const eWay = f.estPoCost >= EWAY_BILL_THRESHOLD_INR;
      priorityActions.push({
        id: `act_po_${i.docId}`,
        kind: "REORDER",
        urgency: f.risk === "CRITICAL" ? "CRITICAL" : "HIGH",
        title: `Auto-PO +${f.simOrderQty}u for ${i.sku}`,
        detail: `Stock (${f.qty}u / ${f.simDoc}d cover) trails simulated ${f.simLead}d lead demand.${eWay ? " Triggers ₹50k+ e-Way Bill." : ""}`,
        impactInr: f.estPoCost,
        metricsLabel: `Reorder @ ${f.simReorderPt}u · ${formatInrCompact(f.estPoCost)}`,
        payload: { itemDocId: i.docId, orderQty: f.simOrderQty, reorderPoint: f.simReorderPt },
      });
      skuInsights[i.docId] = {
        pillText: `AI: ${f.simDoc}d cover · Queue +${f.simOrderQty}u PO`,
        tone: f.risk === "CRITICAL" ? "crit" : "warn",
        actionKind: "REORDER",
        actionLabel: `AI Queue +${f.simOrderQty}u`,
        payload: { itemDocId: i.docId, orderQty: f.simOrderQty, reorderPoint: f.simReorderPt },
      };
      return;
    }

    if (exp !== null && exp <= 12 && f.qty > 5) {
      const newMrp = computeClearanceSellingPrice(i, 20);
      priorityActions.push({
        id: `act_clr_${i.docId}`,
        kind: "CLEARANCE",
        urgency: "HIGH",
        title: `Apply -20% AI clearance on ${i.sku}`,
        detail: `Expires in ${exp}d. Dropping MRP to ${formatInr(newMrp)} accelerates burn before spoilage loss.`,
        impactInr: Math.round(f.qty * Number(i.unitCost || 0) * 0.7),
        metricsLabel: `${exp}d expiry · Recovery ${formatInrCompact(f.qty * newMrp)}`,
        payload: { itemDocId: i.docId, discountPercent: 20 },
      });
      skuInsights[i.docId] = {
        pillText: `AI: ${exp}d expiry risk · Drop MRP -20%`,
        tone: "warn",
        actionKind: "CLEARANCE",
        actionLabel: "Apply -20%",
        payload: { itemDocId: i.docId, discountPercent: 20 },
      };
      return;
    }

    if (hasOpenPo && f.risk === "CRITICAL") {
      const bak = backupBySupplier.get(String(i.supplier || "").trim().toLowerCase());
      if (bak && bak.leadTimeDays < f.simLead) {
        priorityActions.push({
          id: `act_bak_${i.docId}`,
          kind: "SWITCH_BACKUP",
          urgency: "HIGH",
          title: `Failover ${i.sku} PO to ${bak.backupName}`,
          detail: `Cuts supplier lead from ${f.simLead}d to ${bak.leadTimeDays}d (${bak.priceDeltaLabel}) to prevent stockout.`,
          impactInr: f.simRate * Math.max(1, f.simLead - bak.leadTimeDays) * Number(i.sellingPrice || 0),
          metricsLabel: `Saves ${f.simLead - bak.leadTimeDays}d lead`,
          payload: { backupDocId: bak.docId },
        });
      }
      skuInsights[i.docId] = {
        pillText: `AI: PO in flight (${f.simDoc}d runway left)`,
        tone: "info",
        actionKind: "NONE",
        actionLabel: "",
        payload: null,
      };
      return;
    }

    const marginPct = computeMarginPercent(i);
    if (f.simDoc > 45 && f.qty > 20) {
      skuInsights[i.docId] = {
        pillText: `AI: Overstocked (${f.simDoc}d cover) · Consider hub shift`,
        tone: "info",
        actionKind: "NONE",
        actionLabel: "",
        payload: null,
      };
    } else if (marginPct < 15) {
      skuInsights[i.docId] = {
        pillText: `AI: Thin ${marginPct}% margin · Review MRP`,
        tone: "warn",
        actionKind: "NONE",
        actionLabel: "",
        payload: null,
      };
    } else {
      skuInsights[i.docId] = {
        pillText: `AI Optimal: ${f.simDoc}d runway · ${marginPct}% margin`,
        tone: "ok",
        actionKind: "NONE",
        actionLabel: "",
        payload: null,
      };
    }
  });

  crossHubTransfers.forEach((tr) => {
    priorityActions.push({
      id: `act_xfer_${tr.itemDocId}`,
      kind: "REBALANCE",
      urgency: "MEDIUM",
      title: `Rebalance ${tr.qty}u ${tr.sku}: ${tr.fromHub.split(" ")[0]} → ${tr.toHub.split(" ")[0]}`,
      detail: `${tr.fromHub} holds ${tr.fromQty}u surplus while ${tr.toHub} has ${tr.toQty}u. Zero new PO cost.`,
      impactInr: tr.savingEstimate,
      metricsLabel: `Saves ${formatInrCompact(tr.savingEstimate)} purchase`,
      payload: tr,
    });
    if (skuInsights[tr.itemDocId]?.tone === "ok") {
      skuInsights[tr.itemDocId] = {
        pillText: `AI Rebalance: Move ${tr.qty}u to ${tr.toHub.split(" ")[0]}`,
        tone: "info",
        actionKind: "REBALANCE",
        actionLabel: `Transfer ${tr.qty}u`,
        payload: tr,
      };
    }
  });

  const urgencyRank = { CRITICAL: 0, HIGH: 1, MEDIUM: 2 };
  priorityActions.sort((a, b) => (urgencyRank[a.urgency] ?? 9) - (urgencyRank[b.urgency] ?? 9) || b.impactInr - a.impactInr);

  const pricingAlerts = (items || [])
    .map((i) => {
      const m = computeMarginPercent(i);
      const doc = daysOfCover(i);
      const exp = daysUntilExpiry(i.expiryDateMillis, nowMillis);
      if (exp !== null && exp <= 12) {
        return { itemDocId: i.docId, sku: i.sku, itemName: i.name, type: "EXPIRY_MARKDOWN", detail: `${exp}d to expiry · suggest -20% clearance (${formatInr(computeClearanceSellingPrice(i, 20))})` };
      }
      if (m < 18) {
        return { itemDocId: i.docId, sku: i.sku, itemName: i.name, type: "LOW_MARGIN", detail: `Margin ${m}% is below 18% target · suggest MRP ${formatInr(Math.round(Number(i.unitCost || 0) * 1.24))}` };
      }
      if (doc > 55 && Number(i.quantity || 0) >= 25) {
        return { itemDocId: i.docId, sku: i.sku, itemName: i.name, type: "SLOW_STOCK", detail: `${doc}d excess cover holding ${formatInr(Number(i.quantity || 0) * Number(i.unitCost || 0))} capital` };
      }
      return null;
    })
    .filter(Boolean);

  const totalCount = Math.max(1, items.length);
  const simCritCount = simForecasts.filter((f) => f.risk === "CRITICAL").length;
  const simWarnCount = simForecasts.filter((f) => f.risk === "WARNING").length;
  const gapSkus = flowProjections.filter((f) => f.daysWithoutStock > 0).length;
  const rawScore = 100 - simCritCount * 11 - simWarnCount * 4 - expiryRisks.length * 6 - anomalies.length * 5 - Math.min(18, gapSkus * 3);
  const healthScore = items.length ? Math.max(18, Math.min(99, Math.round(rawScore))) : 100;
  const statusLabel = healthScore >= 82 ? "Optimal" : healthScore >= 60 ? "Attention Needed" : "Action Critical";

  const sim7DayDemand = Math.round(simForecasts.reduce((s, f) => s + f.simRate * 7, 0));
  const simPoBudget = simForecasts
    .filter((f) => f.risk !== "HEALTHY" && !openOrderItemIds.has(f.item.docId))
    .reduce((s, f) => s + f.estPoCost, 0);
  const totalRevenueAtRisk = flowProjections.reduce((s, f) => s + Number(f.salesAtRisk || 0), 0);

  const executiveBrief = items.length
    ? `AI Score ${healthScore}/100 (${statusLabel}): ${priorityActions.length} autonomous optimization(s) ready · ${simCritCount} critical SKU(s), ${crossHubTransfers.length} zero-cost hub rebalance(s), ${expiryRisks.length} expiry alert(s).`
    : "Add or parse your first invoice/SKU to activate autonomous AI replenishment, hub balancing, and demand forecasting.";

  return {
    healthScore,
    statusLabel,
    executiveBrief,
    priorityActions,
    crossHubTransfers,
    pricingAlerts,
    anomalies,
    expiryRisks,
    skuInsights,
    whatIfSummary: {
      demandShiftPct,
      leadShiftDays,
      simCritCount,
      simWarnCount,
      sim7DayDemand,
      simPoBudget,
      totalRevenueAtRisk,
      simSeries: Array.from({ length: 7 }, (_, idx) => {
        const wave = [0.94, 1.0, 1.04, 0.97, 1.08, 1.15, 0.92][idx];
        return Math.max(1, Math.round((sim7DayDemand / 7) * wave));
      }),
    },
  };
}

export function parseInvoiceOrManifestText(rawText, items = []) {
  const lines = String(rawText || "")
    .split(/\r?\n|;/)
    .map((l) => l.trim())
    .filter(Boolean);
  const bySku = new Map((items || []).map((i) => [String(i.sku || "").toUpperCase(), i]));
  const results = [];

  lines.forEach((line) => {
    const skuMatch = line.match(/\b([A-Z]{2,8}-[A-Z0-9-]{2,14})\b/i);
    const qtyMatch =
      line.match(/\b(\d{1,5})\s*(?:x|pcs|units?|u\b|bags?|tins?|cans?|packs?)/i) ||
      line.match(/(?:qty|quantity)\s*[:=]?\s*(\d{1,5})/i) ||
      line.match(/(?:^|\s)\+?(\d{1,5})(?:\s+|$)/);
    const costMatch = line.match(/(?:@|rs\.?|inr|₹)\s*(\d+(?:\.\d{1,2})?)/i);
    const batchMatch = line.match(/(?:lot|batch)\s*[:#-]?\s*([A-Z0-9-]{3,16})/i);

    const qty = Math.max(1, Math.trunc(Number(qtyMatch ? qtyMatch[1] : 1)));
    const sku = skuMatch ? skuMatch[1].toUpperCase() : "";
    let matched = sku ? bySku.get(sku) : null;

    if (!matched) {
      const cleaned = line
        .replace(/\b\d+\s*(?:x|pcs|units?|u|bags?|tins?|cans?|packs?)\b/gi, "")
        .replace(/(?:@|rs\.?|inr|₹)\s*\d+(?:\.\d{1,2})?/gi, "")
        .replace(/(?:lot|batch)\s*[:#-]?\s*[A-Z0-9-]+/gi, "")
        .trim()
        .toLowerCase();
      const tokens = cleaned.split(/\s+/).filter((t) => t.length >= 3);
      if (tokens.length) {
        let best = null;
        let bestHits = 0;
        const needed = tokens.length >= 2 ? 2 : 1;
        (items || []).forEach((i) => {
          const nm = String(i.name || "").toLowerCase();
          if (nm.includes(cleaned) && cleaned.length >= 4) {
            best = i;
            bestHits = 99;
            return;
          }
          const hits = tokens.filter((t) => nm.includes(t)).length;
          if (hits >= needed && hits > bestHits) {
            best = i;
            bestHits = hits;
          }
        });
        matched = best;
      }
    }

    const guessedName = matched
      ? matched.name
      : line
          .replace(skuMatch?.[0] || "", "")
          .replace(/(?:@|rs\.?|inr|₹)\s*\d+(?:\.\d{1,2})?/gi, "")
          .replace(/(?:lot|batch)\s*[:#-]?\s*[A-Z0-9-]+/gi, "")
          .replace(/\b\d+\s*(?:x|pcs|units?|u|bags?|tins?|cans?|packs?)\b/gi, "")
          .replace(/^[\s,:-]+|[\s,:-]+$/g, "") || "Parsed Inventory Item";
    const cls = classifyIndianSkuWithAi({ name: guessedName, unitCost: costMatch ? Number(costMatch[1]) : 250 });

    results.push({
      rawLine: line,
      matched: Boolean(matched),
      matchedItemDocId: matched ? matched.docId : null,
      sku: matched ? matched.sku : (sku || `SKU-${Math.floor(100 + Math.random() * 899)}`),
      name: guessedName.slice(0, 120),
      qty,
      unitCost: costMatch ? Number(costMatch[1]) : Number(matched?.unitCost || 250),
      batchCode: batchMatch ? batchMatch[1].toUpperCase() : "",
      category: matched?.category || cls.category,
      hsnCode: matched?.hsnCode || cls.hsnCode,
      gstRatePercent: matched?.gstRatePercent ?? cls.gstRatePercent,
      sellingPrice: matched?.sellingPrice || cls.suggestedSellingPrice,
      action: matched ? "RECEIVE_EXISTING" : "CREATE_SKU",
    });
  });

  return results;
}

export function computeClientSmartBasket(items = [], vehicles = []) {
  const inStock = (items || []).filter((i) => Number(i.quantity || 0) > 0);
  if (!inStock.length) {
    return { headline: "Catalog restocking soon — check back once inbound dock vehicles arrive.", totalMrp: 0, lines: [] };
  }
  const scored = inStock
    .map((i) => {
      const rate = Number(i.dailyUsageRate || 1);
      const doc = daysOfCover(i);
      const urgencyBoost = doc <= 7 ? 20 : 0;
      const incoming = (vehicles || []).some((v) => parsedCargo(v.cargoPairs).some((c) => c.sku === i.sku)) ? 8 : 0;
      const score = rate * 4 + urgencyBoost + incoming;
      const suggestedQty = Math.max(1, Math.min(Number(i.quantity || 1), Math.min(5, Math.ceil(rate * 1.5))));
      return { item: i, score, suggestedQty, reason: doc <= 7 ? `Fast-moving (${i.quantity}u left)` : "Popular wholesale staple" };
    })
    .sort((a, b) => b.score - a.score)
    .slice(0, 3);

  const lines = scored.map((s) => ({
    itemDocId: s.item.docId,
    sku: s.item.sku,
    name: s.item.name,
    qty: s.suggestedQty,
    unitPrice: Number(s.item.sellingPrice || 0),
    reason: s.reason,
  }));
  const totalMrp = lines.reduce((sum, l) => sum + l.qty * l.unitPrice, 0);
  return {
    headline: `AI curated a ${lines.length}-SKU fast-moving B2B restock bundle (${formatInr(totalMrp)} MRP) prioritized by stock availability.`,
    totalMrp,
    lines,
  };
}

export function resolveAiCopilotIntent(question, ctx) {
  const q = String(question || "").toLowerCase();
  const baseAnswer = buildSimulatedDemoAiAnswer(question, ctx);
  const cmd = computeAiCommandCenter(ctx);
  const suggestedActions = [];

  if (/(reorder|first|critical|\blow\b|order|buy)/.test(q)) {
    const firstPo = cmd.priorityActions.find((a) => a.kind === "REORDER" || a.kind === "RELEASE_RESERVE");
    if (firstPo) suggestedActions.push({ label: firstPo.title, kind: firstPo.kind, payload: firstPo.payload });
    suggestedActions.push({ label: "Run Full Auto-PO Sweep", kind: "AUTO_REORDER_SWEEP", payload: {} });
  } else if (/(hub|balance|warehouse|transfer)/.test(q)) {
    const firstXfer = cmd.crossHubTransfers[0];
    if (firstXfer) {
      suggestedActions.push({
        label: `Execute Transfer: ${firstXfer.qty}u ${firstXfer.sku} (${firstXfer.fromHub.split(" ")[0]} → ${firstXfer.toHub.split(" ")[0]})`,
        kind: "REBALANCE",
        payload: firstXfer,
      });
    }
    suggestedActions.push({ label: "Open Hubs & Transfers", kind: "NAVIGATE", payload: { tab: "hubs" } });
  } else if (/(expir|batch|waste|clearance)/.test(q)) {
    const clr = cmd.priorityActions.find((a) => a.kind === "CLEARANCE");
    if (clr) suggestedActions.push({ label: clr.title, kind: "CLEARANCE", payload: clr.payload });
    suggestedActions.push({ label: "Open Batches & Clearance", kind: "NAVIGATE", payload: { tab: "hubs" } });
  } else if (/(festive|surge|diwali|delay|simulat|what-if)/.test(q)) {
    suggestedActions.push({ label: "Simulate +40% Festive Surge", kind: "SIMULATE_WHATIF", payload: { demandShiftPct: 40, leadShiftDays: 2 } });
  } else if (/(gst|eway|e-way|tax|margin)/.test(q)) {
    suggestedActions.push({ label: "Open In-App GST Calculator", kind: "NAVIGATE", payload: { tab: "gst" } });
  } else if (cmd.priorityActions[0]) {
    suggestedActions.push({
      label: cmd.priorityActions[0].title,
      kind: cmd.priorityActions[0].kind,
      payload: cmd.priorityActions[0].payload,
    });
  }

  return { answer: baseAnswer, suggestedActions };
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
