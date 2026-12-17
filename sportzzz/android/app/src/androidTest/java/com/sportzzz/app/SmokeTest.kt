package com.sportzzz.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.sportzzz.app.data.model.*
import com.sportzzz.app.data.repository.Repository
import com.sportzzz.app.ui.components.*
import com.sportzzz.app.ui.navigation.SportApp
import com.sportzzz.app.ui.theme.SportTheme
import com.sportzzz.app.viewmodel.SportsVM
import kotlinx.coroutines.flow.flowOf
import org.junit.*

class SmokeTest {
    @get:Rule val ui=createComposeRule()
    @Test fun tabs() {
        lateinit var vm:SportsVM
        ui.runOnIdle {vm=SportsVM(Repository(fixture={"[]"}),flowOf(Preferences(demo=true)),{})}
        ui.setContent {SportTheme {SportApp(vm)}}
        ui.waitUntil(5000){!vm.state.value.loading}
        ui.onNodeWithText("DEMO").assertExists()
        ui.onNodeWithText("Live").performClick()
        ui.onNodeWithText("Nothing live right now.").assertExists()
        ui.onNodeWithText("Calendar").performClick()
        ui.onNodeWithText("Today").assertExists()
        ui.onNodeWithText("Results").performClick()
        ui.onNodeWithText("No recent results.").assertExists()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("SETTINGS").assertExists()
    }
    @Test fun retry() {
        var pressed=false
        ui.setContent {SportTheme {ErrorState("Disconnected"){pressed=true}}}
        ui.onNodeWithText("Retry").performClick()
        Assert.assertTrue(pressed)
    }
}
