package com.remotepad

import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.navigation.NavigationStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStackTest {

    @Test
    fun multiLevelPushAndPopPreservesCallerHistoryToRoot() {
        val custom = DefaultPresets.xboxStandard()
        var stack = NavigationStack.resetTo<ScreenRoute>(ScreenRoute.Home)
        assertFalse(NavigationStack.canPop(stack))

        stack = NavigationStack.push(stack, ScreenRoute.Layouts)
        stack = NavigationStack.push(stack, ScreenRoute.Play)
        stack = NavigationStack.push(stack, ScreenRoute.Editor(custom))

        assertTrue(NavigationStack.canPop(stack))
        assertEquals(4, stack.size)
        assertTrue(stack.last() is ScreenRoute.Editor)

        stack = NavigationStack.pop(stack)
        assertEquals(ScreenRoute.Play, stack.last())

        stack = NavigationStack.pop(stack)
        assertEquals(ScreenRoute.Layouts, stack.last())

        stack = NavigationStack.pop(stack)
        assertEquals(ScreenRoute.Home, stack.last())
        assertFalse(NavigationStack.canPop(stack))

        // Popping at root leaves root intact
        stack = NavigationStack.pop(stack)
        assertEquals(listOf<ScreenRoute>(ScreenRoute.Home), stack)
    }

    @Test
    fun replaceTopReplacesPairingModalSoBackReturnsDirectlyHome() {
        var stack = NavigationStack.resetTo<ScreenRoute>(ScreenRoute.Home)
        stack = NavigationStack.push(stack, ScreenRoute.ManualConnect(ip = "192.168.1.50"))
        assertEquals(2, stack.size)

        stack = NavigationStack.replaceTop(stack, ScreenRoute.Play)
        assertEquals(listOf<ScreenRoute>(ScreenRoute.Home, ScreenRoute.Play), stack)

        stack = NavigationStack.pop(stack)
        assertEquals(listOf<ScreenRoute>(ScreenRoute.Home), stack)
    }

    @Test
    fun pushDeduplicatesConsecutiveIdenticalRouteAndResetClearsHistory() {
        var stack = NavigationStack.resetTo<ScreenRoute>(ScreenRoute.Home)
        stack = NavigationStack.push(stack, ScreenRoute.Layouts)
        stack = NavigationStack.push(stack, ScreenRoute.Layouts)
        assertEquals(2, stack.size)

        stack = NavigationStack.push(stack, ScreenRoute.AppSettingsRoute)
        assertEquals(3, stack.size)

        stack = NavigationStack.resetTo(ScreenRoute.Home)
        assertEquals(listOf<ScreenRoute>(ScreenRoute.Home), stack)
    }
}
