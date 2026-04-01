package com.thewalkersoft.routebuddy.ui

/**
 * Centralized user-facing string constants (TASK-001, TASK-002).
 *
 * All fallback and action copy lives here — never inline.
 * Short, actionable one-liners only.
 */
object UiCopy {
    /** Button label used everywhere a start-point is set. */
    const val SET_START_LABEL = "Set Start"

    /** Shown when location permission is denied. */
    const val PERMISSION_DENIED_MSG = "Turn on location to set your start point."

    /** Shown when GPS / network location returns null. */
    const val LOCATION_UNAVAILABLE_MSG = "No location found. Try again."

    /** Shown when start-address geocoding fails; GPS fallback attempted automatically. */
    const val START_LOOKUP_FAILED_MSG = "Couldn't find that address. Using your current location."

    /** Shown after the origin is cleared (Clear All). */
    const val ORIGIN_CLEARED_MSG = "Start point cleared."

    /** Snackbar action label for undo operations. */
    const val UNDO_LABEL = "Undo"
}

