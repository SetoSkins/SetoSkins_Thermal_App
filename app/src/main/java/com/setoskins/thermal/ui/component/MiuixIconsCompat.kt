package com.setoskins.thermal.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.toImageVector

object MiuixIconsCompat {
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector() }
    val Delete: ImageVector by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val ChevronBackward: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }

    val Home: ImageVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector() }
}
