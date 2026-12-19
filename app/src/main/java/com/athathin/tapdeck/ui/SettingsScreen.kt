package com.athathin.tapdeck.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.runtime.Composable
import com.athathin.tapdeck.MainViewModel
import com.athathin.tapdeck.data.ScreenOn
import com.athathin.tapdeck.updates.DeckSettings
import com.athathin.tapdeck.updates.Kit
import com.athathin.tapdeck.updates.SettingsPage

/** TapDeck's settings, laid out like every Deck app's: its own Deck section, then Appearance, System and Support. */
@Composable
fun SettingsScreen(vm: MainViewModel) {
    DeckSettings(
        pages = listOf(SettingsPage("Deck", Icons.Filled.GridView, "Screen, clock, vibration") { DeckPage(vm) }),
        onClose = { vm.settingsOpen = false },
    )
}

@Composable
private fun DeckPage(vm: MainViewModel) {
    Kit.Heading("Keys")
    Kit.SwitchCard("Follow the app in front", "Show the page made for the app you're using on the PC.", vm.followFront) { vm.toggleFollowFront() }
    Kit.SwitchCard("Vibrate on press", null, vm.vibrate) { vm.toggleVibrate() }

    Kit.Heading("Screen")
    Kit.Card {
        Kit.Title("Keep the screen on")
        Kit.Choices(ScreenOn.entries, vm.screenOn, label = {
            when (it) {
                ScreenOn.Never -> "Never"
                ScreenOn.WhileCharging -> "While charging"
                ScreenOn.Always -> "Always"
            }
        }, onPick = vm::chooseScreenOn)
    }
    Kit.Card {
        Kit.Title("Dim it when nobody touches it")
        if (vm.screenOn == ScreenOn.Never) {
            Kit.Note("Only while the screen is kept on.")
        } else {
            Kit.Note("The first touch only wakes it up: no button is pressed.")
            Kit.Choices(listOf(0, 1, 5), vm.dimMinutes, label = ::afterLabel, onPick = vm::chooseDim)
        }
    }
    Kit.SwitchCard("Full screen", "Hide Android's bars. A swipe from the edge shows them for a moment.", vm.fullScreen) { vm.toggleFullScreen() }

    Kit.Heading("Clock screen")
    Kit.Card {
        Kit.Title("Show a big clock")
        Kit.Note("After a while without a touch (portrait or landscape). A touch goes back to the deck.")
        Kit.Choices(listOf(0, 1, 5, 10, 15, 30, 60), vm.clockMinutes, label = ::afterLabel, onPick = vm::chooseClock)
    }
    Kit.SwitchCard("OLED care", "The clock is dimmed and moves a few pixels every minute, so it can't burn in.", vm.oledCare) { vm.toggleOledCare() }
}

private fun afterLabel(minutes: Int) = when (minutes) {
    0 -> "Never"
    1 -> "After 1 minute"
    60 -> "After 1 hour"
    else -> "After $minutes minutes"
}
