package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.InventoryItem
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceRole
import com.example.ui.InventoryUiState
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.HtmlVisualShowcaseRow
import com.example.ui.components.StockPulseSplashScreen
import com.example.ui.components.WelcomeHeroBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.TermsConsentScreen
import com.example.ui.screens.WarehousesHubScreen
import com.example.ui.theme.StockPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `app_name matches StockChest`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("StockChest", context.getString(R.string.app_name))
  }

  @Test
  fun `firebase configuration resources and html drawables are present`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    assertTrue(context.getString(R.string.recaptcha_site_key).isNotBlank())

    val drawables =
      listOf(
        R.drawable.img_html_warehouse_banner,
        R.drawable.img_html_electronics,
        R.drawable.img_html_electronics_alt,
        R.drawable.img_html_stationery,
        R.drawable.img_stockchest_logo,
        R.drawable.img_forecast_clean_banner,
        R.drawable.img_hubs_clean_banner,
        R.drawable.img_empty_catalog_clean,
      )
    drawables.forEach { resId ->
      assertNotNull(context.getDrawable(resId))
    }
  }

  @Test
  fun `warehouse bins parse cleanly in Android runtime`() {
    val warehouse = WarehouseLocation(name = "Main Hub", code = "WH1", binsCsv = "A1, A2, B1")
    assertEquals(listOf("A1", "A2", "B1"), warehouse.parsedBins())
  }

  @Test
  fun `splash screen renders futuristic logo and status`() {
    composeTestRule.setContent {
      StockPulseTheme {
        StockPulseSplashScreen()
      }
    }
    composeTestRule.onNodeWithTag("stockpulse_splash_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("StockChest").assertIsDisplayed()
  }

  @Test
  fun `auth screen renders demo mode and google sign in buttons`() {
    var demoClicked = false
    composeTestRule.setContent {
      StockPulseTheme {
        AuthScreen(
          isLoading = false,
          errorMessage = null,
          onDemoModeClick = { demoClicked = true },
          onSignInClick = {},
          onOpenTerms = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("demo_mode_button").assertIsDisplayed().performClick()
    assertTrue(demoClicked)
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_view_terms_button").assertIsDisplayed()
  }

  @Test
  fun `demo mode banner displays badge and allows role switching`() {
    var selectedRole = WorkspaceRole.OWNER
    composeTestRule.setContent {
      StockPulseTheme {
        DemoModeBanner(
          activeRole = WorkspaceRole.OWNER,
          onSelectRole = { selectedRole = it },
          onResetDemo = {},
          onSignInGoogle = {},
          onExitDemo = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("demo_mode_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("demo_role_chip_MANAGER").assertIsDisplayed().performClick()
    assertEquals(WorkspaceRole.MANAGER, selectedRole)
  }

  @Test
  fun `terms consent screen requires both checkboxes before enabling accept`() {
    var accepted = false
    composeTestRule.setContent {
      StockPulseTheme {
        TermsConsentScreen(
          onAccept = { accepted = true },
          onDecline = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("accept_terms_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("consent_checkbox_terms").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("accept_terms_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("consent_checkbox_permissions").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("accept_terms_button").assertIsEnabled().performClick()
    assertTrue(accepted)
  }

  @Test
  fun `welcome hero and html visual showcase render cleanly`() {
    composeTestRule.setContent {
      StockPulseTheme {
        androidx.compose.foundation.layout.Column {
          WelcomeHeroBanner(
            userName = "Alex Mercer",
            warehouseCount = 1,
            skuCount = 1,
            totalUnits = 12,
            onScanClick = {},
            onOpenHubsClick = {},
            onAutoOrderClick = {},
          )
          HtmlVisualShowcaseRow(onSelectCategory = {}, onOpenHubs = {})
        }
      }
    }
    composeTestRule.onNodeWithTag("welcome_hero_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("Facility Racks").assertIsDisplayed()
  }

  @Test
  fun `warehouses hub screen displays network hero and hub card`() {
    val sampleState =
      InventoryUiState(
        userId = "uid-test-1234",
        userName = "Alex Mercer",
        userEmail = "alex@example.com",
        warehouses = listOf(WarehouseLocation(docId = "wh1", name = "North Hub", code = "WH1", binsCsv = "A1, B2")),
        items =
          listOf(
            InventoryItem(
              docId = "item1",
              sku = "EL-101",
              name = "Neural Router",
              category = "Electronics",
              supplier = "Apex",
              quantity = 12,
              warehouseQuantities = mapOf("North Hub" to 12),
            )
          ),
      )

    composeTestRule.setContent {
      StockPulseTheme {
        WarehousesHubScreen(
          uiState = sampleState,
          onOpenProfile = {},
          onSignOut = {},
          onOpenStockForWarehouse = {},
          onAddWarehouse = { _, _, _ -> },
          onUpdateWarehouseBins = { _, _ -> },
          onTransferStock = { _, _, _, _, _ -> },
          onAddBatch = { _, _, _, _ -> },
          onDraftSuggestedPo = {},
          onApplyClearance = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("multi_warehouse_hero").assertIsDisplayed()
    composeTestRule.onNodeWithTag("warehouses_hub_list").performScrollToNode(hasTestTag("warehouse_hub_card_North Hub"))
    composeTestRule.onNodeWithTag("warehouse_hub_card_North Hub").assertIsDisplayed()
  }
}
