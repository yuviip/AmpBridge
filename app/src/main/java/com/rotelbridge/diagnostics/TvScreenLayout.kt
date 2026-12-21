package com.rotelbridge.diagnostics

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ScrollView
import android.widget.Switch

/** Keep platform D-pad navigation and scrolling; style only ordinary action buttons. */
internal object TvScreenLayout {
    private fun dp(view: View, value: Int): Int =
        (value * view.resources.displayMetrics.density + 0.5f).toInt()

    fun scroll(context: Context, content: ViewGroup): ScrollView {
        content.layoutDirection = View.LAYOUT_DIRECTION_LOCALE
        styleChildren(content)
        return ScrollView(context).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LOCALE
            isFillViewport = true
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            addView(content)
        }
    }

    private fun styleChildren(group: ViewGroup) {
        for (index in 0 until group.childCount) {
            val child = group.getChildAt(index)
            if (child is Button && child !is android.widget.CompoundButton) styleAction(child)
            if (child is Switch) child.minimumHeight = dp(child, 56)
            if (child is ViewGroup) styleChildren(child)
        }
    }

    fun styleAction(button: Button) {
        button.isFocusable = true
        button.minimumHeight = dp(button, 56)
        button.isAllCaps = false
        fun shape(fill: Int, stroke: Int) = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(button, 8).toFloat()
            setStroke(dp(button, 2), stroke)
        }
        button.background = StateListDrawable().apply {
            addState(intArrayOf(-android.R.attr.state_enabled), shape(0xff252a32.toInt(), 0xff454b54.toInt()))
            addState(intArrayOf(android.R.attr.state_pressed), shape(0xff174b91.toInt(), 0xffb4dcff.toInt()))
            addState(intArrayOf(android.R.attr.state_focused), shape(0xff214d80.toInt(), 0xff65b5ff.toInt()))
            addState(intArrayOf(), shape(0xff252f3d.toInt(), 0xff536274.toInt()))
        }
        button.setTextColor(ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(0xffa0a6ae.toInt(), Color.WHITE)))
    }
}
