package com.example.data.demo

import com.example.data.local.BackupSupplier
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ProductBatch
import com.example.data.local.ReorderOrder
import com.example.data.local.ReorderStatus
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceMembership
import com.example.data.local.WorkspaceRole
import com.example.data.repository.StockPulseBackup

data class DemoSeedBundle(
  val organizationName: String,
  val ownerDisplayName: String,
  val backup: StockPulseBackup,
  val teamMembers: List<WorkspaceMembership>,
)

object DemoSampleDataProvider {
  private const val DAY_MS = 86_400_000L
  private const val HOUR_MS = 3_600_000L

  const val DEMO_USER_ID = "demo-local-workspace"
  const val DEMO_USER_NAME = "Aarav Mehta (Demo)"
  const val DEMO_USER_EMAIL = "demo-preview@stockchest.local"
  const val DEMO_ORG_NAME = "BharatMart Retail Supply (Demo)"

  val quickSampleBarcodes: List<Pair<String, String>> =
    listOf(
      "RICE-BAS-25" to "Basmati Rice 25kg",
      "OIL-SUN-15" to "Sunflower Oil 15L",
      "ELEC-PRN-01" to "Thermal Printer",
      "ELEC-SCN-02" to "QR Scanner Pro (0 qty)",
      "WHT-ATT-10" to "Wheat Atta 10kg",
    )

  fun buildDefaultSeed(nowMillis: Long = System.currentTimeMillis()): DemoSeedBundle {
    val warehouses =
      listOf(
        WarehouseLocation(
          docId = "wh-mum",
          name = "Mumbai Central Warehouse",
          code = "MUM-01",
          binsCsv = "A1, A2, B1, C1",
          primaryLocation = true,
        ),
        WarehouseLocation(
          docId = "wh-hyd",
          name = "Hyderabad Distribution Hub",
          code = "HYD-01",
          binsCsv = "A1, B1, B2, D1",
          primaryLocation = false,
        ),
        WarehouseLocation(
          docId = "wh-blr",
          name = "Bengaluru Storage Hub",
          code = "BLR-01",
          binsCsv = "A1, A2, C1, R1",
          primaryLocation = false,
        ),
        WarehouseLocation(
          docId = "wh-del",
          name = "Delhi NCR Warehouse",
          code = "DEL-01",
          binsCsv = "B1, B2, C2, D2",
          primaryLocation = false,
        ),
      )

    val items =
      listOf(
        InventoryItem(
          docId = "item-rice",
          sku = "RICE-BAS-25",
          name = "India Gate Basmati Rice 25kg",
          category = "Groceries",
          supplier = "KRBL Agro Foods",
          quantity = 68,
          reorderPoint = 25,
          reorderQuantity = 50,
          dailyUsageRate = 4.2,
          leadTimeDays = 3,
          unitCost = 2_150.0,
          sellingPrice = 2_790.0,
          reserveQuantity = 15,
          batchCode = "B26-RICE1",
          expiryDateMillis = nowMillis + 18 * DAY_MS,
          binLocation = "A1",
          warehouseQuantities =
            mapOf(
              "Mumbai Central Warehouse" to 28,
              "Hyderabad Distribution Hub" to 20,
              "Delhi NCR Warehouse" to 20,
            ),
          warehouseBins =
            mapOf(
              "Mumbai Central Warehouse" to "A1",
              "Hyderabad Distribution Hub" to "A1",
              "Delhi NCR Warehouse" to "B1",
            ),
          autoReorderEnabled = true,
          hsnCode = "1006",
          gstRatePercent = 5,
          updatedAtMillis = nowMillis - 2 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-wheat",
          sku = "WHT-ATT-10",
          name = "Aashirvaad Whole Wheat Atta 10kg",
          category = "Groceries",
          supplier = "ITC Agri Supply",
          quantity = 84,
          reorderPoint = 30,
          reorderQuantity = 60,
          dailyUsageRate = 6.0,
          leadTimeDays = 2,
          unitCost = 360.0,
          sellingPrice = 465.0,
          reserveQuantity = 12,
          batchCode = "B26-ATTA1",
          expiryDateMillis = nowMillis + 7 * DAY_MS,
          binLocation = "A2",
          warehouseQuantities =
            mapOf(
              "Delhi NCR Warehouse" to 34,
              "Mumbai Central Warehouse" to 30,
              "Bengaluru Storage Hub" to 20,
            ),
          warehouseBins =
            mapOf(
              "Delhi NCR Warehouse" to "B2",
              "Mumbai Central Warehouse" to "A2",
              "Bengaluru Storage Hub" to "A1",
            ),
          autoReorderEnabled = true,
          hsnCode = "1101",
          gstRatePercent = 0,
          updatedAtMillis = nowMillis - 4 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-sugar",
          sku = "SUG-CAN-05",
          name = "Madhur Refined Cane Sugar 5kg",
          category = "Groceries",
          supplier = "Shree Renuka Sugars",
          quantity = 45,
          reorderPoint = 20,
          reorderQuantity = 40,
          dailyUsageRate = 2.8,
          leadTimeDays = 3,
          unitCost = 210.0,
          sellingPrice = 275.0,
          reserveQuantity = 10,
          batchCode = "B26-SUGR1",
          expiryDateMillis = nowMillis + 24 * DAY_MS,
          binLocation = "B1",
          warehouseQuantities =
            mapOf(
              "Hyderabad Distribution Hub" to 25,
              "Bengaluru Storage Hub" to 20,
            ),
          warehouseBins =
            mapOf(
              "Hyderabad Distribution Hub" to "B1",
              "Bengaluru Storage Hub" to "A2",
            ),
          autoReorderEnabled = true,
          hsnCode = "1701",
          gstRatePercent = 5,
          updatedAtMillis = nowMillis - 6 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-oil",
          sku = "OIL-SUN-15",
          name = "Fortune Sunflower Cooking Oil 15L Tin",
          category = "Edible Oils",
          supplier = "Adani Wilmar Depot",
          quantity = 9,
          reorderPoint = 18,
          reorderQuantity = 30,
          dailyUsageRate = 3.5,
          leadTimeDays = 3,
          unitCost = 1_890.0,
          sellingPrice = 2_290.0,
          reserveQuantity = 8,
          batchCode = "B26-OIL1",
          expiryDateMillis = nowMillis + 5 * DAY_MS,
          binLocation = "B1",
          warehouseQuantities =
            mapOf(
              "Mumbai Central Warehouse" to 5,
              "Hyderabad Distribution Hub" to 4,
            ),
          warehouseBins =
            mapOf(
              "Mumbai Central Warehouse" to "B1",
              "Hyderabad Distribution Hub" to "B2",
            ),
          autoReorderEnabled = true,
          hsnCode = "1512",
          gstRatePercent = 5,
          updatedAtMillis = nowMillis - 1 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-printer",
          sku = "ELEC-PRN-01",
          name = "TSC TE244 Thermal Barcode Printer",
          category = "Electronics",
          supplier = "Savex Technologies",
          quantity = 4,
          reorderPoint = 8,
          reorderQuantity = 12,
          dailyUsageRate = 1.5,
          leadTimeDays = 4,
          unitCost = 9_800.0,
          sellingPrice = 13_490.0,
          reserveQuantity = 2,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "C1",
          warehouseQuantities =
            mapOf(
              "Bengaluru Storage Hub" to 3,
              "Mumbai Central Warehouse" to 1,
            ),
          warehouseBins =
            mapOf(
              "Bengaluru Storage Hub" to "C1",
              "Mumbai Central Warehouse" to "C1",
            ),
          autoReorderEnabled = true,
          hsnCode = "8443",
          gstRatePercent = 18,
          updatedAtMillis = nowMillis - 3 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-scanner",
          sku = "ELEC-SCN-02",
          name = "TVS Wireless QR Scanner Pro",
          category = "Electronics",
          supplier = "Savex Technologies",
          quantity = 0,
          reorderPoint = 10,
          reorderQuantity = 15,
          dailyUsageRate = 1.8,
          leadTimeDays = 3,
          unitCost = 3_450.0,
          sellingPrice = 4_890.0,
          reserveQuantity = 6,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "R1",
          warehouseQuantities =
            mapOf(
              "Bengaluru Storage Hub" to 0,
              "Mumbai Central Warehouse" to 0,
            ),
          warehouseBins =
            mapOf(
              "Bengaluru Storage Hub" to "R1",
              "Mumbai Central Warehouse" to "C1",
            ),
          autoReorderEnabled = true,
          hsnCode = "8471",
          gstRatePercent = 18,
          updatedAtMillis = nowMillis - 2 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-charger",
          sku = "ELEC-CHG-65",
          name = "Portronics 65W GaN Fast Charger",
          category = "Electronics",
          supplier = "Ingram Micro India",
          quantity = 22,
          reorderPoint = 15,
          reorderQuantity = 30,
          dailyUsageRate = 2.2,
          leadTimeDays = 3,
          unitCost = 1_120.0,
          sellingPrice = 1_699.0,
          reserveQuantity = 0,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "C1",
          warehouseQuantities =
            mapOf(
              "Bengaluru Storage Hub" to 14,
              "Delhi NCR Warehouse" to 8,
            ),
          warehouseBins =
            mapOf(
              "Bengaluru Storage Hub" to "C1",
              "Delhi NCR Warehouse" to "C2",
            ),
          autoReorderEnabled = true,
          hsnCode = "8504",
          gstRatePercent = 18,
          updatedAtMillis = nowMillis - 5 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-polo",
          sku = "CLTH-POL-03",
          name = "Cotton Warehouse Workwear Polo (3-Pack)",
          category = "Clothing",
          supplier = "Tirupur Knitwear Co",
          quantity = 14,
          reorderPoint = 18,
          reorderQuantity = 40,
          dailyUsageRate = 2.5,
          leadTimeDays = 4,
          unitCost = 640.0,
          sellingPrice = 999.0,
          reserveQuantity = 5,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "D1",
          warehouseQuantities =
            mapOf(
              "Mumbai Central Warehouse" to 8,
              "Delhi NCR Warehouse" to 6,
            ),
          warehouseBins =
            mapOf(
              "Mumbai Central Warehouse" to "A2",
              "Delhi NCR Warehouse" to "D2",
            ),
          autoReorderEnabled = true,
          hsnCode = "6105",
          gstRatePercent = 12,
          updatedAtMillis = nowMillis - 8 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-flask",
          sku = "HOME-FLK-01",
          name = "Milton Thermosteel 1L Flask",
          category = "Household",
          supplier = "Hamilton Housewares",
          quantity = 36,
          reorderPoint = 12,
          reorderQuantity = 24,
          dailyUsageRate = 1.6,
          leadTimeDays = 2,
          unitCost = 680.0,
          sellingPrice = 1_049.0,
          reserveQuantity = 6,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "D1",
          warehouseQuantities =
            mapOf(
              "Hyderabad Distribution Hub" to 18,
              "Bengaluru Storage Hub" to 18,
            ),
          warehouseBins =
            mapOf(
              "Hyderabad Distribution Hub" to "D1",
              "Bengaluru Storage Hub" to "A1",
            ),
          autoReorderEnabled = true,
          hsnCode = "7323",
          gstRatePercent = 18,
          updatedAtMillis = nowMillis - 12 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-cleaner",
          sku = "HOME-CLN-05",
          name = "Lizol Pine Floor Cleaner 5L Can",
          category = "Household",
          supplier = "Reckitt B2B India",
          quantity = 11,
          reorderPoint = 14,
          reorderQuantity = 25,
          dailyUsageRate = 2.0,
          leadTimeDays = 3,
          unitCost = 410.0,
          sellingPrice = 620.0,
          reserveQuantity = 4,
          batchCode = "B26-CLN5",
          expiryDateMillis = nowMillis + 12 * DAY_MS,
          binLocation = "D2",
          warehouseQuantities =
            mapOf(
              "Delhi NCR Warehouse" to 6,
              "Mumbai Central Warehouse" to 5,
            ),
          warehouseBins =
            mapOf(
              "Delhi NCR Warehouse" to "D2",
              "Mumbai Central Warehouse" to "C1",
            ),
          autoReorderEnabled = true,
          hsnCode = "3808",
          gstRatePercent = 18,
          updatedAtMillis = nowMillis - 7 * HOUR_MS,
        ),
        InventoryItem(
          docId = "item-cooler",
          sku = "COOL-IND-28",
          name = "Voltas Commercial Spot Air Cooler",
          category = "Electronics",
          supplier = "Voltas B2B Distribution",
          quantity = 6,
          reorderPoint = 5,
          reorderQuantity = 8,
          dailyUsageRate = 0.8,
          leadTimeDays = 5,
          unitCost = 14_500.0,
          sellingPrice = 19_990.0,
          reserveQuantity = 1,
          batchCode = "",
          expiryDateMillis = null,
          binLocation = "D1",
          warehouseQuantities =
            mapOf(
              "Delhi NCR Warehouse" to 4,
              "Hyderabad Distribution Hub" to 2,
            ),
          warehouseBins =
            mapOf(
              "Delhi NCR Warehouse" to "D2",
              "Hyderabad Distribution Hub" to "D1",
            ),
          autoReorderEnabled = false,
          hsnCode = "8415",
          gstRatePercent = 28,
          updatedAtMillis = nowMillis - 16 * HOUR_MS,
        ),
      )

    val batches =
      listOf(
        ProductBatch(
          docId = "batch-oil-1",
          itemDocId = "item-oil",
          sku = "OIL-SUN-15",
          itemName = "Fortune Sunflower Cooking Oil 15L Tin",
          code = "B26-OIL1",
          quantity = 9,
          expiryDateMillis = nowMillis + 5 * DAY_MS,
        ),
        ProductBatch(
          docId = "batch-wheat-1",
          itemDocId = "item-wheat",
          sku = "WHT-ATT-10",
          itemName = "Aashirvaad Whole Wheat Atta 10kg",
          code = "B26-ATTA1",
          quantity = 52,
          expiryDateMillis = nowMillis + 7 * DAY_MS,
        ),
        ProductBatch(
          docId = "batch-wheat-2",
          itemDocId = "item-wheat",
          sku = "WHT-ATT-10",
          itemName = "Aashirvaad Whole Wheat Atta 10kg",
          code = "B26-ATTA2",
          quantity = 32,
          expiryDateMillis = nowMillis + 19 * DAY_MS,
        ),
        ProductBatch(
          docId = "batch-cleaner-1",
          itemDocId = "item-cleaner",
          sku = "HOME-CLN-05",
          itemName = "Lizol Pine Floor Cleaner 5L Can",
          code = "B26-CLN5",
          quantity = 11,
          expiryDateMillis = nowMillis + 12 * DAY_MS,
        ),
        ProductBatch(
          docId = "batch-rice-1",
          itemDocId = "item-rice",
          sku = "RICE-BAS-25",
          itemName = "India Gate Basmati Rice 25kg",
          code = "B26-RICE1",
          quantity = 68,
          expiryDateMillis = nowMillis + 18 * DAY_MS,
        ),
        ProductBatch(
          docId = "batch-sugar-1",
          itemDocId = "item-sugar",
          sku = "SUG-CAN-05",
          itemName = "Madhur Refined Cane Sugar 5kg",
          code = "B26-SUGR1",
          quantity = 45,
          expiryDateMillis = nowMillis + 24 * DAY_MS,
        ),
      )

    val movements =
      listOf(
        StockMovement(
          docId = "mov-1",
          itemDocId = "item-oil",
          itemName = "Fortune Sunflower Cooking Oil 15L Tin",
          sku = "OIL-SUN-15",
          type = MovementType.DAMAGED.label,
          delta = -12,
          resultingQuantity = 9,
          reason = "Transit tin denting at Mumbai loading dock",
          actor = "Rohan",
          warehouseName = "Mumbai Central Warehouse",
          timestampMillis = nowMillis - 1 * HOUR_MS,
        ),
        StockMovement(
          docId = "mov-2",
          itemDocId = "item-scanner",
          itemName = "TVS Wireless QR Scanner Pro",
          sku = "ELEC-SCN-02",
          type = MovementType.SALE.label,
          delta = -5,
          resultingQuantity = 0,
          reason = "Dispatch to Bengaluru retail partners",
          actor = "Priya",
          warehouseName = "Bengaluru Storage Hub",
          timestampMillis = nowMillis - 2 * HOUR_MS,
        ),
        StockMovement(
          docId = "mov-3",
          itemDocId = "item-rice",
          itemName = "India Gate Basmati Rice 25kg",
          sku = "RICE-BAS-25",
          type = MovementType.TRANSFER.label,
          delta = 0,
          resultingQuantity = 68,
          reason = "10 u: Mumbai Central Warehouse -> Hyderabad Distribution Hub (Bin A1)",
          actor = "Priya",
          warehouseName = "Hyderabad Distribution Hub",
          timestampMillis = nowMillis - 3 * HOUR_MS,
        ),
        StockMovement(
          docId = "mov-4",
          itemDocId = "item-wheat",
          itemName = "Aashirvaad Whole Wheat Atta 10kg",
          sku = "WHT-ATT-10",
          type = MovementType.RECEIVE.label,
          delta = 60,
          resultingQuantity = 84,
          reason = "PO Received (ITC Agri Supply)",
          actor = "Aarav",
          warehouseName = "Delhi NCR Warehouse",
          timestampMillis = nowMillis - 5 * HOUR_MS,
        ),
        StockMovement(
          docId = "mov-5",
          itemDocId = "item-printer",
          itemName = "TSC TE244 Thermal Barcode Printer",
          sku = "ELEC-PRN-01",
          type = MovementType.SALE.label,
          delta = -3,
          resultingQuantity = 4,
          reason = "GST billing counter rollout",
          actor = "Priya",
          warehouseName = "Bengaluru Storage Hub",
          timestampMillis = nowMillis - 9 * HOUR_MS,
        ),
        StockMovement(
          docId = "mov-6",
          itemDocId = "item-polo",
          itemName = "Cotton Warehouse Workwear Polo (3-Pack)",
          sku = "CLTH-POL-03",
          type = MovementType.RESERVE.label,
          delta = -5,
          resultingQuantity = 14,
          reason = "Held for Delhi NCR Hub staff issue",
          actor = "Aarav",
          warehouseName = "Delhi NCR Warehouse",
          timestampMillis = nowMillis - 14 * HOUR_MS,
        ),
      )

    val orders =
      listOf(
        ReorderOrder(
          docId = "po-oil-101",
          itemDocId = "item-oil",
          itemName = "Fortune Sunflower Cooking Oil 15L Tin",
          sku = "OIL-SUN-15",
          supplier = "Adani Wilmar Depot",
          orderQuantity = 30,
          estimatedCost = 56_700.0,
          status = ReorderStatus.PENDING.name,
          autoGenerated = true,
          rationale = "Auto-triggered: stock (9) fell below reorder point (18). Triggers e-Way Bill.",
          createdAtMillis = nowMillis - 1 * HOUR_MS,
        ),
        ReorderOrder(
          docId = "po-scn-102",
          itemDocId = "item-scanner",
          itemName = "TVS Wireless QR Scanner Pro",
          sku = "ELEC-SCN-02",
          supplier = "Savex Technologies",
          orderQuantity = 15,
          estimatedCost = 51_750.0,
          status = ReorderStatus.PENDING.name,
          autoGenerated = true,
          rationale = "Urgent auto-order: ELEC-SCN-02 is out of stock (6 in reserve).",
          createdAtMillis = nowMillis - 2 * HOUR_MS,
        ),
        ReorderOrder(
          docId = "po-pol-103",
          itemDocId = "item-polo",
          itemName = "Cotton Warehouse Workwear Polo (3-Pack)",
          sku = "CLTH-POL-03",
          supplier = "Tirupur Knitwear Co",
          orderQuantity = 40,
          estimatedCost = 25_600.0,
          status = ReorderStatus.APPROVED.name,
          autoGenerated = false,
          rationale = "Manual reorder requested by Priya (Manager).",
          createdAtMillis = nowMillis - 6 * HOUR_MS,
        ),
        ReorderOrder(
          docId = "po-prn-104",
          itemDocId = "item-printer",
          itemName = "TSC TE244 Thermal Barcode Printer",
          sku = "ELEC-PRN-01",
          supplier = "Savex Technologies",
          orderQuantity = 12,
          estimatedCost = 117_600.0,
          status = ReorderStatus.SENT.name,
          autoGenerated = true,
          rationale = "Sent via Savex B2B portal · e-Way Bill attached.",
          createdAtMillis = nowMillis - 1 * DAY_MS,
        ),
        ReorderOrder(
          docId = "po-att-105",
          itemDocId = "item-wheat",
          itemName = "Aashirvaad Whole Wheat Atta 10kg",
          sku = "WHT-ATT-10",
          supplier = "ITC Agri Supply",
          orderQuantity = 50,
          estimatedCost = 18_000.0,
          status = ReorderStatus.RECEIVED.name,
          autoGenerated = false,
          rationale = "Received at Delhi NCR Warehouse dock D2.",
          createdAtMillis = nowMillis - 2 * DAY_MS,
        ),
      )

    val backupSuppliers =
      listOf(
        BackupSupplier(
          docId = "bak-oil",
          mainSupplier = "Adani Wilmar Depot",
          backupName = "Cargill Gemini Oils India",
          leadTimeDays = 2,
          priceDeltaLabel = "+3%",
        ),
        BackupSupplier(
          docId = "bak-savex",
          mainSupplier = "Savex Technologies",
          backupName = "Redington India B2B",
          leadTimeDays = 3,
          priceDeltaLabel = "+2%",
        ),
        BackupSupplier(
          docId = "bak-krbl",
          mainSupplier = "KRBL Agro Foods",
          backupName = "LT Foods Daawat B2B",
          leadTimeDays = 2,
          priceDeltaLabel = "+1%",
        ),
        BackupSupplier(
          docId = "bak-tirupur",
          mainSupplier = "Tirupur Knitwear Co",
          backupName = "Arvind Workwear Supply",
          leadTimeDays = 4,
          priceDeltaLabel = "+4%",
        ),
      )

    val vehicles =
      listOf(
        DeliveryVehicle(
          docId = "veh-1",
          plate = "MH-04-JK-4821",
          vehicleType = "Tata Eicher 14ft",
          supplier = "Adani Wilmar Depot",
          dayOffset = 0,
          hour = 14,
          minute = 30,
          dock = "D1",
          cargoSummary = "30x Sunflower Oil 15L · 20x Basmati Rice 25kg",
          cargoPairs = "OIL-SUN-15:30;RICE-BAS-25:20",
        ),
        DeliveryVehicle(
          docId = "veh-2",
          plate = "KA-01-MN-9914",
          vehicleType = "BharatBenz Van",
          supplier = "Savex Technologies",
          dayOffset = 1,
          hour = 10,
          minute = 15,
          dock = "D2",
          cargoSummary = "12x Thermal Printers · 15x QR Scanners",
          cargoPairs = "ELEC-PRN-01:12;ELEC-SCN-02:15",
        ),
        DeliveryVehicle(
          docId = "veh-3",
          plate = "DL-08-CT-3105",
          vehicleType = "Ashok Leyland Dost",
          supplier = "ITC Agri Supply",
          dayOffset = 2,
          hour = 9,
          minute = 0,
          dock = "D1",
          cargoSummary = "50x Wheat Atta 10kg · 30x Cane Sugar 5kg",
          cargoPairs = "WHT-ATT-10:50;SUG-CAN-05:30",
        ),
        DeliveryVehicle(
          docId = "veh-4",
          plate = "TS-09-UB-7720",
          vehicleType = "Mahinda Bolero Pickup",
          supplier = "Reckitt B2B India",
          dayOffset = 4,
          hour = 16,
          minute = 45,
          dock = "D3",
          cargoSummary = "40x Workwear Polo · 25x Floor Cleaner 5L",
          cargoPairs = "CLTH-POL-03:40;HOME-CLN-05:25",
        ),
      )

    val teamMembers =
      listOf(
        WorkspaceMembership(
          email = "priya.nair@stockchest-demo.in",
          displayName = "Priya Nair (Demo)",
          role = WorkspaceRole.MANAGER,
          status = "ACTIVE",
          ownerUid = DEMO_USER_ID,
          ownerName = DEMO_USER_NAME,
          organizationName = DEMO_ORG_NAME,
          updatedAtMillis = nowMillis - 2 * DAY_MS,
        ),
        WorkspaceMembership(
          email = "rohan.verma@stockchest-demo.in",
          displayName = "Rohan Verma (Demo)",
          role = WorkspaceRole.EMPLOYEE,
          status = "ACTIVE",
          ownerUid = DEMO_USER_ID,
          ownerName = DEMO_USER_NAME,
          organizationName = DEMO_ORG_NAME,
          updatedAtMillis = nowMillis - 1 * DAY_MS,
        ),
        WorkspaceMembership(
          email = "kiran.patel@stockchest-demo.in",
          displayName = "Kiran Patel (Demo)",
          role = WorkspaceRole.EMPLOYEE,
          status = "REVOKED",
          ownerUid = DEMO_USER_ID,
          ownerName = DEMO_USER_NAME,
          organizationName = DEMO_ORG_NAME,
          updatedAtMillis = nowMillis - 3 * DAY_MS,
        ),
      )

    return DemoSeedBundle(
      organizationName = DEMO_ORG_NAME,
      ownerDisplayName = DEMO_USER_NAME,
      backup =
        StockPulseBackup(
          app = "StockChest Demo",
          version = 4,
          createdAtMillis = nowMillis,
          items = items,
          movements = movements,
          orders = orders,
          warehouses = warehouses,
          batches = batches,
          vehicles = vehicles,
          backupSuppliers = backupSuppliers,
        ),
      teamMembers = teamMembers,
    )
  }
}
