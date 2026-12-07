const test = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DB_ID = "ai-studio-android-stockpul-eecf6bc7-73ee-442c-9378-b23e705faac9";
const [EMULATOR_HOST, EMULATOR_PORT_STR] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const EMULATOR_PORT = parseInt(EMULATOR_PORT_STR, 10);

const OWNER_UID = "owner_alice";
const OTHER_OWNER_UID = "owner_vikram";
const MANAGER_UID = "manager_bob";
const EMPLOYEE_UID = "employee_raj";
const OUTSIDER_UID = "outsider_eve";

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("./firestore.rules", "utf8"),
      host: EMULATOR_HOST,
      port: EMULATOR_PORT,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

function nowTs() {
  return new Date(Date.now() - 1000);
}

function ctxDb(uid, email, emailVerified = true) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: emailVerified })
    .firestore(DB_ID);
}

function validItem() {
  const ts = nowTs();
  return {
    sku: "SKU-101",
    name: "Industrial Scanner",
    category: "Hardware",
    supplier: "TechSupply",
    quantity: 20,
    reorderPoint: 5,
    reorderQuantity: 15,
    dailyUsageRate: 2.5,
    leadTimeDays: 3,
    unitCost: 45.0,
    sellingPrice: 79.0,
    reserveQuantity: 4,
    batchCode: "B-01",
    expiryDateMillis: null,
    binLocation: "A1-02",
    warehouseQuantities: { "Main Hub": 20 },
    warehouseBins: { "Main Hub": "A1-02" },
    autoReorderEnabled: true,
    hsnCode: "8471",
    gstRatePercent: 18,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMemberDoc(emailLower, role, status = "ACTIVE") {
  const ts = nowTs();
  return {
    email: emailLower,
    displayName: emailLower.split("@")[0],
    role,
    status,
    ownerUid: OWNER_UID,
    ownerName: "Alice",
    organizationName: "Koduri Logistics",
    grantedByUid: OWNER_UID,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDirectoryDoc(emailLower, role, status = "ACTIVE") {
  const ts = nowTs();
  return {
    ownerUid: OWNER_UID,
    ownerName: "Alice",
    organizationName: "Koduri Logistics",
    memberEmail: emailLower,
    role,
    status,
    createdAt: ts,
    updatedAt: ts,
  };
}

async function seedWorkspaceWithRoles(ownerDb) {
  const created = nowTs();
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      organizationName: "Koduri Logistics",
      updatedAt: created,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").set(validItem())
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("bob@example.com").set(
      validMemberDoc("bob@example.com", "MANAGER")
    )
  );
  await assertSucceeds(
    ownerDb.collection("directory").doc("bob@example.com").collection("workspaces").doc(OWNER_UID).set(
      validDirectoryDoc("bob@example.com", "MANAGER")
    )
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").set(
      validMemberDoc("raj@example.com", "EMPLOYEE")
    )
  );
  await assertSucceeds(
    ownerDb.collection("directory").doc("raj@example.com").collection("workspaces").doc(OWNER_UID).set(
      validDirectoryDoc("raj@example.com", "EMPLOYEE")
    )
  );
}

test("denies unauthenticated access across workspace, directory, and unknown paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").set(validItem()));
  await assertFails(unauthDb.collection("directory").doc("raj@example.com").collection("workspaces").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("unknownTopLevel").doc("doc1").get());
});

test("allows AuthViewModel merge profile payload without organizationName and isolates workspaces", async () => {
  const aliceDb = ctxDb(OWNER_UID, "alice@example.com");
  const vikramDb = ctxDb(OTHER_OWNER_UID, "vikram@example.com");

  // AuthViewModel.ensureUserProfileDoc omits organizationName
  await assertSucceeds(
    aliceDb.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").set(validItem())
  );

  // Another workspace owner cannot list users or read/write Alice's workspace
  await assertFails(vikramDb.collection("users").get());
  await assertFails(vikramDb.collection("users").doc(OWNER_UID).get());
  await assertFails(vikramDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertFails(vikramDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").delete());
  // Unauthorized /directory injection by non-owner fails
  await assertFails(
    vikramDb.collection("directory").doc("raj@example.com").collection("workspaces").doc(OWNER_UID).set(
      validDirectoryDoc("raj@example.com", "MANAGER")
    )
  );
});

test("denies unverified email accounts from team membership access", async () => {
  const ownerDb = ctxDb(OWNER_UID, "alice@example.com");
  await seedWorkspaceWithRoles(ownerDb);

  const unverifiedRajDb = ctxDb(EMPLOYEE_UID, "raj@example.com", false);
  await assertFails(unverifiedRajDb.collection("directory").doc("raj@example.com").collection("workspaces").get());
  await assertFails(unverifiedRajDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertFails(
    unverifiedRajDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      quantity: 19,
      warehouseQuantities: { "Main Hub": 19 },
      updatedAt: nowTs(),
    })
  );
});

test("enforces Owner -> Manager -> Employee RBAC across items, hubs, batches, vehicles, POs, and team", async () => {
  const ownerDb = ctxDb(OWNER_UID, "alice@example.com");
  const managerDb = ctxDb(MANAGER_UID, "Bob@Example.com"); // Mixed-case email verifies .lower() normalization
  const employeeDb = ctxDb(EMPLOYEE_UID, "raj@example.com");
  const outsiderDb = ctxDb(OUTSIDER_UID, "eve@example.com");

  await seedWorkspaceWithRoles(ownerDb);

  // Outsider cannot read items, orders, members, or directory
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertFails(outsiderDb.collection("directory").doc("raj@example.com").collection("workspaces").get());

  // Employee can read directory, own member doc, profile, & items, adjust stock, log movements, request PENDING PO
  await assertSucceeds(employeeDb.collection("directory").doc("raj@example.com").collection("workspaces").get());
  await assertSucceeds(employeeDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").get());
  await assertSucceeds(employeeDb.collection("users").doc(OWNER_UID).get());
  await assertSucceeds(employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertSucceeds(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      quantity: 18,
      warehouseQuantities: { "Main Hub": 18 },
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(
    employeeDb.collection("users").doc(OWNER_UID).collection("movements").doc("mov_emp").set({
      itemDocId: "item1",
      itemName: "Industrial Scanner",
      sku: "SKU-101",
      type: "Sale",
      delta: -2,
      resultingQuantity: 18,
      reason: "Floor sale",
      actor: "Raj",
      warehouseName: "Main Hub",
      createdAt: nowTs(),
    })
  );
  await assertSucceeds(
    employeeDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp").set({
      itemDocId: "item1",
      itemName: "Industrial Scanner",
      sku: "SKU-101",
      supplier: "TechSupply",
      orderQuantity: 10,
      estimatedCost: 450,
      status: "PENDING",
      autoGenerated: true,
      rationale: "Auto-triggered floor restock",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Employee CANNOT list team roster, tamper movements, edit prices/reserve/SKU, create non-PENDING POs, or add hubs/batches/vehicles/backups
  await assertFails(employeeDb.collection("users").doc(OWNER_UID).collection("members").get());
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("movements").doc("mov_emp").update({
      delta: -1,
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      sellingPrice: 1.0,
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      reserveQuantity: 0,
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item2").set(validItem())
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").delete()
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp_bad").set({
      itemDocId: "item1",
      itemName: "Industrial Scanner",
      sku: "SKU-101",
      supplier: "TechSupply",
      orderQuantity: 10,
      estimatedCost: 450,
      status: "APPROVED",
      autoGenerated: false,
      rationale: "Bypass approval",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp").update({
      status: "APPROVED",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("warehouses").doc("wh_emp").set({
      name: "Rogue Hub",
      code: "RH",
      binsCsv: "A1",
      primaryLocation: false,
      createdAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("batches").doc("bat_emp").set({
      itemDocId: "item1",
      sku: "SKU-101",
      itemName: "Industrial Scanner",
      code: "B-02",
      quantity: 5,
      expiryDateMillis: null,
      createdAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("vehicles").doc("veh_emp").set({
      plate: "MH12AB1234",
      vehicleType: "Truck",
      supplier: "TechSupply",
      dayOffset: 0,
      hour: 10,
      minute: 0,
      dock: "D1",
      cargoSummary: "Scanners",
      cargoPairs: "SKU-101:5",
      createdAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("backupSuppliers").doc("bk_emp").set({
      mainSupplier: "TechSupply",
      backupName: "BackupCo",
      leadTimeDays: 2,
      priceDeltaLabel: "+2%",
      createdAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").update({
      role: "MANAGER",
      updatedAt: nowTs(),
    })
  );

  // Manager CAN create/update SKUs, add/update warehouses, add batches/vehicles/backups, view team roster, and approve/receive POs
  await assertSucceeds(managerDb.collection("users").doc(OWNER_UID).collection("members").get());
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("items").doc("item2").set({
      ...validItem(),
      sku: "SKU-202",
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("warehouses").doc("wh_mgr").set({
      name: "Pune Hub",
      code: "PNQ",
      binsCsv: "A1, B1",
      primaryLocation: false,
      createdAt: nowTs(),
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("warehouses").doc("wh_mgr").update({
      binsCsv: "A1, B1, C2",
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("batches").doc("bat_mgr").set({
      itemDocId: "item1",
      sku: "SKU-101",
      itemName: "Industrial Scanner",
      code: "B-02",
      quantity: 5,
      expiryDateMillis: null,
      createdAt: nowTs(),
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("batches").doc("bat_mgr").update({
      quantity: 3,
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp").update({
      status: "APPROVED",
      updatedAt: nowTs(),
    })
  );

  // Manager CANNOT delete any records, rename organization, or grant/modify team roles
  await assertFails(managerDb.collection("users").doc(OWNER_UID).collection("items").doc("item2").delete());
  await assertFails(managerDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp").delete());
  await assertFails(managerDb.collection("users").doc(OWNER_UID).collection("warehouses").doc("wh_mgr").delete());
  await assertFails(managerDb.collection("users").doc(OWNER_UID).collection("batches").doc("bat_mgr").delete());
  await assertFails(
    managerDb.collection("users").doc(OWNER_UID).update({
      organizationName: "Hijacked Org",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    managerDb.collection("users").doc(OWNER_UID).collection("members").doc("eve@example.com").set(
      validMemberDoc("eve@example.com", "EMPLOYEE")
    )
  );

  // Owner CAN revoke Employee access -> Employee immediately denied; Owner CAN delete SKUs/POs/member/directory
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").update({
      status: "REVOKED",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    employeeDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      quantity: 17,
      warehouseQuantities: { "Main Hub": 17 },
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("item2").delete());
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord_emp").delete());
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").delete());
  await assertSucceeds(ownerDb.collection("directory").doc("raj@example.com").collection("workspaces").doc(OWNER_UID).delete());
});

test("rejects negative quantity, invalid GST slab, forged timestamps, and immutable createdAt mutations", async () => {
  const ownerDb = ctxDb(OWNER_UID, "alice@example.com");
  const future = new Date(Date.now() + 60000);

  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("bad").set({
      ...validItem(),
      quantity: -5,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("badGst").set({
      ...validItem(),
      gstRatePercent: 45,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("badGstMid").set({
      ...validItem(),
      gstRatePercent: 10,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("badTs").set({
      ...validItem(),
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").set(validItem())
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
});

test("rejects malformed membership docs (ownerUid mismatch, invalid role, unknown status) even if present", async () => {
  await testEnv.withSecurityRulesDisabled(async (adminCtx) => {
    const adminDb = adminCtx.firestore(DB_ID);
    const ts = nowTs();
    await adminDb.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      organizationName: "Koduri Logistics",
      updatedAt: ts,
    });
    await adminDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").set(validItem());

    // Malformed member 1: ownerUid points to another workspace
    await adminDb.collection("users").doc(OWNER_UID).collection("members").doc("bob@example.com").set({
      email: "bob@example.com",
      displayName: "Bob",
      role: "MANAGER",
      status: "ACTIVE",
      ownerUid: OTHER_OWNER_UID,
      ownerName: "Alice",
      organizationName: "Koduri Logistics",
      grantedByUid: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    });

    // Malformed member 2: role corrupted to 'OWNER' instead of MANAGER/EMPLOYEE
    await adminDb.collection("users").doc(OWNER_UID).collection("members").doc("raj@example.com").set({
      email: "raj@example.com",
      displayName: "Raj",
      role: "OWNER",
      status: "ACTIVE",
      ownerUid: OWNER_UID,
      ownerName: "Alice",
      organizationName: "Koduri Logistics",
      grantedByUid: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    });

    // Malformed member 3: status is neither ACTIVE nor REVOKED
    await adminDb.collection("users").doc(OWNER_UID).collection("members").doc("eve@example.com").set({
      email: "eve@example.com",
      displayName: "Eve",
      role: "EMPLOYEE",
      status: "PENDING",
      ownerUid: OWNER_UID,
      ownerName: "Alice",
      organizationName: "Koduri Logistics",
      grantedByUid: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = ctxDb(MANAGER_UID, "bob@example.com");
  const rajDb = ctxDb(EMPLOYEE_UID, "raj@example.com");
  const eveDb = ctxDb(OUTSIDER_UID, "eve@example.com");

  // Bob fails ownerUid mismatch check
  await assertFails(bobDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  // Raj with forged role='OWNER' cannot update catalog/orders/profile or read workspace items
  await assertFails(
    rajDb.collection("users").doc(OWNER_UID).collection("items").doc("item2").set(validItem())
  );
  await assertFails(
    rajDb.collection("users").doc(OWNER_UID).update({ organizationName: "Takeover", updatedAt: nowTs() })
  );
  // Eve with status='PENDING' cannot read or adjust items
  await assertFails(eveDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").get());
  await assertFails(
    eveDb.collection("users").doc(OWNER_UID).collection("items").doc("item1").update({
      quantity: 1,
      warehouseQuantities: { "Main Hub": 1 },
      updatedAt: nowTs(),
    })
  );
});

