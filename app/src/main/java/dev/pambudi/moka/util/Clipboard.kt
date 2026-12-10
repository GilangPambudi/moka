package dev.pambudi.moka.util

import android.content.ClipboardManager
import android.content.Context

/** Text on the clipboard, or null. Only call this from a visible activity (Android 10+ blocks background reads). */
fun readClipboard(context: Context): String? {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}
