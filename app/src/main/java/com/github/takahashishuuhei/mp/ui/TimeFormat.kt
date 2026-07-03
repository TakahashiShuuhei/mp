package com.github.takahashishuuhei.mp.ui

import java.util.Locale

fun formatMs(ms: Long): String {
    val totalTenths = ms.coerceAtLeast(0L) / 100
    val minutes = totalTenths / 600
    val seconds = (totalTenths / 10) % 60
    val tenths = totalTenths % 10
    return String.format(Locale.US, "%d:%02d.%d", minutes, seconds, tenths)
}
