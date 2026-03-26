package com.thewalkersoft.routebuddy.ui.event

/**
 * One-shot UI events dispatched from ViewModel to Compose.
 * Consumed via SharedFlow — not redelivered on configuration change.
 *
 * Open/Closed: new event types can be added as new subclasses.
 */
sealed interface UiEvent {

    /** Show a Snackbar with [message]. */
    data class ShowSnackbar(val message: String) : UiEvent

    /** Show a short Toast with [message]. */
    data class ShowToast(val message: String) : UiEvent

    /** Navigate to a specific screen. */
    data class Navigate(val route: String) : UiEvent
}

