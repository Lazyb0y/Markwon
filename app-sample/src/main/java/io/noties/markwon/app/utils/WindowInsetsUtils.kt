package io.noties.markwon.app.utils

import android.os.Build
import android.view.View
import android.view.WindowInsets
import kotlin.math.max

// From targetSdk 35, Android 15 and later lay the app out edge-to-edge: the screens reach under the
// status bar, the navigation bar and the keyboard. These helpers keep the content clear of them.
// When the window keeps the content clear itself, the insets the views get are zero and nothing
// changes.

/**
 * Extends an app bar under the status bar: its top padding and its height grow by the status bar's
 * height, so the bar's background fills the space behind the status bar.
 */
fun View.applyStatusBarInset() {
    val initialPaddingTop = paddingTop
    val initialHeight = layoutParams.height
    doOnApplyWindowInsets { view, insets ->
        val top = insets.systemBars().top
        view.setPadding(view.paddingLeft, initialPaddingTop + top, view.paddingRight, view.paddingBottom)
        if (initialHeight > 0) {
            view.layoutParams = view.layoutParams.apply { height = initialHeight + top }
        }
    }
}

/**
 * Keeps a screen clear of the navigation bar and the keyboard: pads its sides by the system bars,
 * and its bottom by the navigation bar or the keyboard, whichever is taller.
 */
fun View.applyNavigationBarAndKeyboardInsets() {
    val initialPaddingLeft = paddingLeft
    val initialPaddingRight = paddingRight
    val initialPaddingBottom = paddingBottom
    doOnApplyWindowInsets { view, insets ->
        val bars = insets.systemBars()
        view.setPadding(
                initialPaddingLeft + bars.left,
                view.paddingTop,
                initialPaddingRight + bars.right,
                initialPaddingBottom + max(bars.bottom, insets.imeBottom())
        )
    }
}

private fun View.doOnApplyWindowInsets(action: (View, WindowInsets) -> Unit) {
    setOnApplyWindowInsetsListener { view, insets ->
        action(view, insets)
        insets
    }
    // a view gets its insets when they're dispatched, so ask for them once it's in the window
    if (isAttachedToWindow) {
        requestApplyInsets()
    } else {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.removeOnAttachStateChangeListener(this)
                v.requestApplyInsets()
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
    }
}

private class Sides(val left: Int, val top: Int, val right: Int, val bottom: Int)

private fun WindowInsets.systemBars(): Sides {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val insets = getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        Sides(insets.left, insets.top, insets.right, insets.bottom)
    } else {
        @Suppress("DEPRECATION")
        Sides(systemWindowInsetLeft, systemWindowInsetTop, systemWindowInsetRight, systemWindowInsetBottom)
    }
}

private fun WindowInsets.imeBottom(): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        getInsets(WindowInsets.Type.ime()).bottom
    } else {
        // the system window insets above already include the keyboard
        0
    }
}
