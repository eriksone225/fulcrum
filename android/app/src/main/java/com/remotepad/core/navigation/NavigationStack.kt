package com.remotepad.core.navigation

/**
 * Pure immutable back-stack helpers so system Back / swipe-back walks step-by-step
 * through screens without losing the caller history or popping past the root screen.
 */
object NavigationStack {

    fun <T> push(stack: List<T>, route: T): List<T> =
        if (stack.lastOrNull() == route) stack else stack + route

    fun <T> pop(stack: List<T>): List<T> =
        if (stack.size > 1) stack.dropLast(1) else stack

    fun <T> replaceTop(stack: List<T>, route: T): List<T> =
        if (stack.isEmpty()) listOf(route) else stack.dropLast(1) + route

    fun <T> resetTo(root: T): List<T> = listOf(root)

    fun <T> canPop(stack: List<T>): Boolean = stack.size > 1
}
