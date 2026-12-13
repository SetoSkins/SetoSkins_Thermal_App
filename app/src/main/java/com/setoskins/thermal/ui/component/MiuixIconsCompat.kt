package com.setoskins.thermal.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.MiHome
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * miuix 0.9.5-rc03 起移除了 `miuix-icons` / `miuix-glass-icons`，
 * 图标统一改为 `MiuixIcons.Symbol.*`（VariableSymbol，支持连续字重 150..700）。
 *
 * 项目里大量组件的图标参数仍是 `ImageVector`（TopAppBar、NavigationBarItem、Image 等），
 * 这里用官方提供的 [toImageVector] 一次性转换并缓存，避免每个调用点改签名。
 * 想换成可变字重的写法时，可直接用 `Symbol(MiuixIcons.Symbol.X, ...)`。
 */
object MiuixIconsCompat {
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector() }
    val Delete: ImageVector by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val ChevronBackward: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }

    // 新版符号集里没有与旧 `MiuixIcons.Home` 完全对应的房子图标，
    // 这里取最接近的 MiHome；也可换成 HomeButton / HomeScreen。
    val Home: ImageVector by lazy { MiuixIcons.Symbol.MiHome.toImageVector() }
}
