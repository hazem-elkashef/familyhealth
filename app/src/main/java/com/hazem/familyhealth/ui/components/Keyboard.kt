package com.hazem.familyhealth.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

/*
 * Keyboard rules used on every screen of the app:
 *  - single-line fields: Enter is "Done ✓" and hides the keyboard
 *  - multi-line fields (notes…): Enter inserts a new line
 *  - tapping anywhere outside a field hides the keyboard
 */

/** Single-line field: the Enter key shows "Done ✓". Pair with [doneActions]. */
fun doneKeyboard(
    type: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
) = KeyboardOptions(capitalization = capitalization, keyboardType = type, imeAction = ImeAction.Done)

/** Multi-line field: the Enter key inserts a new line. */
fun multiLineKeyboard(type: KeyboardType = KeyboardType.Text) =
    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, keyboardType = type, imeAction = ImeAction.Default)

/** "Done ✓" runs [onDone] (if any), then leaves the field and hides the keyboard. */
@Composable
fun doneActions(onDone: () -> Unit = {}): KeyboardActions {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return KeyboardActions(onDone = {
        onDone()
        focus.clearFocus()
        keyboard?.hide()
    })
}

/**
 * A tap that no field, button or list item handled (an empty spot of the screen or
 * dialog) leaves the current field and hides the keyboard. Scrolling is not a tap.
 */
fun Modifier.hideKeyboardOnTapOutside(): Modifier = composed {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val up = waitForUpOrCancellation(pass = PointerEventPass.Final)
            if (up != null && !up.isConsumed) {
                focus.clearFocus()
                keyboard?.hide()
            }
        }
    }
}
