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

    /**
     * Show a Snackbar with an action button (TASK-016).
     *
     * @param message     Body text for the snackbar.
     * @param actionLabel Text for the action button (e.g. "Undo").
     * @param onAction    Invoked when the user taps the action.
     */
    data class ShowSnackbarWithAction(
        val message: String,
        val actionLabel: String,
        val onAction: () -> Unit
    ) : UiEvent
}

