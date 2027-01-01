package com.setoskins.thermal.ui.screen

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.setoskins.thermal.R
import com.setoskins.thermal.data.ModuleDetector
import com.setoskins.thermal.ui.component.BlurredMaterialTopBar
import com.setoskins.thermal.ui.component.BlurredTopBar
import com.setoskins.thermal.ui.component.ThemedSwitch
import com.setoskins.thermal.ui.component.UpdateDialogHost
import com.setoskins.thermal.data.UpdateManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.setoskins.thermal.ui.component.effect.BgEffectBackground
import com.setoskins.thermal.ui.component.ThemedOptionCard
import com.setoskins.thermal.ui.component.Os4DialogHost
import com.setoskins.thermal.ui.component.rememberBlurBackdrop
import com.setoskins.thermal.ui.component.rememberMaterialBlurBackdrop
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.MaterialTheme
import com.setoskins.thermal.ui.component.IconTile
import com.setoskins.thermal.ui.component.MaterialChevron
import com.setoskins.thermal.ui.component.MaterialDropdownItem
import com.setoskins.thermal.ui.component.MaterialListItem
import com.setoskins.thermal.ui.component.MaterialSegmentedColumn
import com.setoskins.thermal.ui.component.MaterialSwitchItem
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import com.setoskins.thermal.ui.component.Os4GlassTopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val StyleSwitchDelayMillis = 360L

@OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)
@Composable
fun ProfileScreen(useMonet: Boolean, onUseMonetChange: (Boolean) -> Unit, miuixMonet: Boolean = false, onMiuixMonetChange: (Boolean) -> Unit = {}, floatingNavBar: Boolean, onFloatingNavBarChange: (Boolean) -> Unit, os4Style: Boolean = true, onOs4StyleChange: (Boolean) -> Unit = {}, onConfigImported: () -> Unit = {}, onNavigateToDonate: () -> Unit = {}, onNavigateToCredits: () -> Unit = {}, reduceEffects: Boolean = false, isPageActive: Boolean = true, onDialogVisibilityChange: (Boolean) -> Unit = {}, bottomContentInset: Dp = 0.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val repoUrl = "https://github.com/SetoSkins/SetoSkins_Thermal_App"
    val qqGroupUrl = "https://qun.qq.com/universal-share/share?ac=1&authKey=O%2BSsjfEd%2FWn%2Fp02ljmznLyTPAgZY3PXEAuyr4YRGPkE57GAuLf%2BGkGXzHn9pcvIV&busi_data=eyJncm91cENvZGUiOiIyMTYwMDczNDExIiwidG9rZW4iOiJibG9rclZpTG5TWHhXNHVpZG81NlRVUm01TCt6eUt1aDA3ZTUvV3NzZDZZZXpnZEkrUzFiUlVQRHBQcDlwWjI4IiwidWluIjoiMzIyMDU2NTc3NSJ9&data=FW1gO9YnAMIkULdZC5ZIHhstur_qn37ODAWYz4hRrlVLnpDqsSl6t07gCYw6_019gwgYQPsSJbR2jhEnfss_cQ&svctype=4&tempid=h5_group_info"
    val qqGroupCode = "2160073411"
    val openQqGroup: () -> Unit = {
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$qqGroupCode&card_type=group&source=qrcode")),
            Intent(Intent.ACTION_VIEW, Uri.parse(qqGroupUrl)).apply { setPackage("com.tencent.mobileqq") }
        )
        val openedInQq = intents.any { intent ->
            try {
                context.startActivity(intent)
                true
            } catch (e: Exception) {
                false
            }
        }
        if (!openedInQq) uriHandler.openUri(qqGroupUrl)
    }
    var versionName by remember { mutableStateOf("1.0") }
    var versionCode by remember { mutableStateOf(0L) }
    var appName by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        versionName = packageInfo.versionName ?: "1.0"
        versionCode = packageInfo.longVersionCode
        appName = context.applicationInfo.loadLabel(context.packageManager).toString()
    }
    val isZh = LocalConfiguration.current.locales.get(0).language == "zh"; val scope = rememberCoroutineScope(); val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateManager.UpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    UpdateDialogHost(
        show = showUpdateDialog,
        info = updateInfo,
        isZh = isZh,
        onCloseStart = { onDialogVisibilityChange(false) },
        onClose = { showUpdateDialog = false }
    )

    val exportLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.CreateDocument("text/plain"), onResult = { uri -> uri?.let { scope.launch { val content = ModuleDetector.readConfigRaw(); if (content.isNotEmpty()) { context.contentResolver.openOutputStream(it)?.use { s -> s.write(content.toByteArray()) }; Toast.makeText(context, if (isZh) "导出成功" else "Export Success", Toast.LENGTH_SHORT).show() } else { Toast.makeText(context, if (isZh) "导出失败：内容为空" else "Export Failed: Empty content", Toast.LENGTH_SHORT).show() } } } })
    val importLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument(), onResult = { uri -> uri?.let { scope.launch { try { val tempFile = java.io.File(context.cacheDir, "temp_config_import.prop"); context.contentResolver.openInputStream(it)?.use { input -> tempFile.outputStream().use { output -> input.copyTo(output) } }; val success = ModuleDetector.importConfigFile(tempFile.absolutePath); tempFile.delete(); if (success) { onConfigImported(); Toast.makeText(context, if (isZh) "导入成功，配置已重载" else "Import Success, Config reloaded", Toast.LENGTH_SHORT).show() } else { Toast.makeText(context, if (isZh) "导入失败" else "Import Failed", Toast.LENGTH_SHORT).show() } } catch (e: Exception) { Toast.makeText(context, if (isZh) "错误: ${e.message}" else "Error: ${e.message}", Toast.LENGTH_SHORT).show() } } } })

    var showResetDialog by remember { mutableStateOf(false) }
    var resetDismissStarted by remember { mutableStateOf(false) }
    LaunchedEffect(showResetDialog) {
        if (showResetDialog) {
            resetDismissStarted = false
            onDialogVisibilityChange(true)
        } else if (!resetDismissStarted) {
            onDialogVisibilityChange(false)
        }
    }
    var resetDialogInternalShow by remember { mutableStateOf(false) }
    var resetPendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(showResetDialog) { if (showResetDialog) { resetDialogInternalShow = true; resetPendingAction = null } }
    Os4DialogHost(show = resetDialogInternalShow, title = if (isZh) "重置模块配置" else "Reset Module Config", summary = if (isZh) "确定要重置模块配置吗？所有开关将被关闭。" else "Are you sure you want to reset the module config? All switches will be turned off.", onDismissRequest = { resetDismissStarted = true; onDialogVisibilityChange(false); resetDialogInternalShow = false }, onDismissFinished = { if (!resetDialogInternalShow) { resetPendingAction?.invoke(); showResetDialog = false } }, content = { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            resetDismissStarted = true; onDialogVisibilityChange(false); resetDialogInternalShow = false
        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors()) { Text(if (isZh) "取消" else "Cancel", fontWeight = FontWeight.Bold) };
        Button(onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            resetPendingAction = {
                scope.launch { val success = ModuleDetector.resetConfig(); if (success) { prefs.edit().clear().apply(); delay(200); onConfigImported(); Toast.makeText(context, if (isZh) "已重置并关闭所有开关" else "All configs reset and turned off", Toast.LENGTH_SHORT).show() } else { Toast.makeText(context, if (isZh) "重置失败" else "Reset Failed", Toast.LENGTH_SHORT).show() } }
            }
            resetDialogInternalShow = false
        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColorsPrimary()) { Text(if (isZh) "确定" else "Confirm", fontWeight = FontWeight.Bold) } } })
    val listState = rememberLazyListState(); val density = LocalDensity.current; var logoHeightDp by remember { mutableStateOf(300.dp) }; val fadeDistancePx = remember(density) { with(density) { 360.dp.toPx() } }
    val progress by remember { derivedStateOf { val idx = listState.firstVisibleItemIndex; val offset = listState.firstVisibleItemScrollOffset.toFloat(); val scrollPx = if (idx <= 0) offset else fadeDistancePx; (scrollPx / fadeDistancePx).coerceIn(0f, 1f) } }
    val shaderSupported = remember { isRuntimeShaderSupported() }; val backdrop = rememberBlurBackdrop(); val dynamicBackground = shaderSupported && !reduceEffects; val isInDark = isSystemInDarkTheme(); var noiseCoefficient by remember { mutableFloatStateOf(BlurDefaults.NoiseCoefficient) }
    val logoBlend = remember(isInDark) { if (isInDark) listOf(BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge), BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight), BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab)) else listOf(BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn), BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight), BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab)) }
    val blurEnabled = backdrop != null
    val cardBlend = remember(isInDark) { if (isInDark) listOf(BlendColorEntry(Color(0x4DA9A9A9), BlurBlendMode.Luminosity), BlendColorEntry(Color(0x1A9C9C9C), BlurBlendMode.PlusDarker)) else listOf(BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay), BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight)) }
    val aboutBlurModifier = if (backdrop != null) Modifier.textureBlur(backdrop = backdrop, shape = RoundedCornerShape(16.dp), blurRadius = 60f, noiseCoefficient = noiseCoefficient, colors = BlurDefaults.blurColors(blendColors = cardBlend)) else Modifier
    val aboutCardColor = if (blurEnabled) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer
    val aboutBarColor = if (useMonet) {
        MaterialTheme.colorScheme.surfaceContainer
    } else if (isInDark) {
        Color.Black
    } else {
        MiuixTheme.colorScheme.surface
    }
    val aboutBarBackdrop = if (!useMonet && shaderSupported && !reduceEffects) rememberBlurBackdrop(aboutBarColor) else null
    val materialAboutBarBackdrop = if (useMonet && shaderSupported && !reduceEffects) rememberMaterialBlurBackdrop() else null
    val appIconContext = LocalContext.current
    val logoMask = remember {
        val viewportSize = 108
        val maskSize = 360
        val scale = maskSize.toFloat() / viewportSize
        val bitmap = android.graphics.Bitmap.createBitmap(maskSize, maskSize, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val drawable = ContextCompat.getDrawable(appIconContext, R.drawable.ic_launcher_foreground)!!
        drawable.setBounds(0, 0, maskSize, maskSize)
        val minX = 36.934f * scale; val minY = 33.002f * scale; val maxX = 71.274f * scale; val maxY = 74.202f * scale
        val logoW = maxX - minX; val logoH = maxY - minY
        val zoom = minOf(maskSize.toFloat() / logoW, maskSize.toFloat() / logoH) * 0.70f
        val matrix = android.graphics.Matrix()
        matrix.setTranslate(-minX, -minY)
        matrix.postScale(zoom, zoom)
        matrix.postTranslate((maskSize - logoW * zoom) / 2f, (maskSize - logoH * zoom) / 2f)
        canvas.concat(matrix)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }
    BgEffectBackground(dynamicBackground = dynamicBackground, isOs3Effect = true, isFullSize = true, modifier = Modifier.fillMaxSize(), bgModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier, alpha = { 1f - progress }, playing = isPageActive) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 200.dp).onSizeChanged { size -> with(density) { logoHeightDp = size.height.toDp() } }, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(88.dp).graphicsLayer { val iconProgress = ((progress - 0.35f) / 0.15f).coerceIn(0f, 1f); alpha = 1 - iconProgress; scaleX = 1 - (iconProgress * 0.05f); scaleY = 1 - (iconProgress * 0.05f) }.then(if (backdrop != null) { Modifier.textureBlur(backdrop = backdrop, shape = RoundedCornerShape(28.dp), blurRadius = 96f, noiseCoefficient = noiseCoefficient, colors = BlurDefaults.blurColors(blendColors = logoBlend), contentBlendMode = ComposeBlendMode.DstIn) } else Modifier).clip(RoundedCornerShape(28.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { uriHandler.openUri(repoUrl) }) {
                val iconTileColor = MiuixTheme.colorScheme.onSurface
                Canvas(modifier = Modifier.matchParentSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                    drawRoundRect(color = iconTileColor, cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()))
                    drawImage(image = logoMask, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), blendMode = ComposeBlendMode.DstOut)
                }
            }
            Text(modifier = Modifier.padding(top = 12.dp).fillMaxWidth().graphicsLayer { val projectNameProgress = ((progress - 0.20f) / 0.15f).coerceIn(0f, 1f); alpha = 1 - projectNameProgress; scaleX = 1 - (projectNameProgress * 0.05f); scaleY = 1 - (projectNameProgress * 0.05f) }.then(if (backdrop != null) { Modifier.textureBlur(backdrop = backdrop, shape = RoundedCornerShape(16.dp), blurRadius = 96f, noiseCoefficient = noiseCoefficient, colors = BlurDefaults.blurColors(blendColors = logoBlend), contentBlendMode = ComposeBlendMode.DstIn) } else Modifier).clip(RoundedCornerShape(16.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { uriHandler.openUri(repoUrl) }, text = appName, color = MiuixTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, textAlign = TextAlign.Center)
            Text(modifier = Modifier.padding(top = 12.dp).fillMaxWidth().graphicsLayer { val versionCodeProgress = ((progress - 0.05f) / 0.15f).coerceIn(0f, 1f); alpha = 1 - versionCodeProgress; scaleX = 1 - (versionCodeProgress * 0.05f); scaleY = 1 - (versionCodeProgress * 0.05f) }, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, text = "$versionName ($versionCode) | release", fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(80.dp))
        }
        Box(modifier = modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize().then(if (!useMonet) Modifier.scrollEndHaptic() else Modifier).then(aboutBarBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier).then(materialAboutBarBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier), state = listState, horizontalAlignment = Alignment.CenterHorizontally, contentPadding = PaddingValues(top = 170.dp, bottom = 46.dp + bottomContentInset)) {
                    item(key = "logoSpacer") {
                        Box(Modifier.fillMaxWidth().height(logoHeightDp + 80.dp), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { uriHandler.openUri(repoUrl) }
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 12.dp)
                                        .fillMaxWidth(0.7f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { uriHandler.openUri(repoUrl) }
                                )
                            }
                        }
                    }
                    item(key = "setoskins_link") {
                        Spacer(modifier = Modifier.height(16.dp))
                        if (useMonet) {
                            MaterialSegmentedColumn(modifier = Modifier.padding(horizontal = 20.dp), items = listOf({
                                MaterialListItem(
                                    headline = "SetoSkins",
                                    leading = { Image(painter = painterResource(id = R.drawable.seto), contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape)) },
                                    trailing = { MaterialChevron() },
                                    onClick = { uriHandler.openUri("https://github.com/SetoSkins") }
                                )
                            }))
                        } else {
                            ThemedOptionCard(useMonet = useMonet, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(aboutBlurModifier), miuixColor = aboutCardColor, miuixGlass = false) { ArrowPreference(title = if (isZh) "SetoSkins" else "SetoSkins", startAction = { Box(modifier = Modifier.padding(end = 10.dp)) { Image(painter = painterResource(id = R.drawable.seto), contentDescription = null, modifier = Modifier.size(48.dp).clip(CircleShape)) } }, onClick = { uriHandler.openUri("https://github.com/SetoSkins") }) }
                        }
                    }
                    item(key = "ui_style") {
                        Spacer(modifier = Modifier.height(16.dp))
                        AnimatedContent(
                            targetState = useMonet,
                            transitionSpec = {
                                fadeIn(tween(220, easing = CubicBezierEasing(0.12f, 0.0f, 0.05f, 1.0f))) togetherWith
                                    fadeOut(tween(220, easing = CubicBezierEasing(0.12f, 0.0f, 0.05f, 1.0f)))
                            },
                            label = "ui_style_switch"
                        ) { monet ->
                            if (monet) {
                            MaterialSegmentedColumn(modifier = Modifier.padding(horizontal = 20.dp), items = listOf(
                                {
                                    MaterialDropdownItem(
                                        headline = if (isZh) "界面风格" else "UI Style",
                                        items = listOf("MiuiX", "Material"),
                                        selectedIndex = 1,
                                        onItemSelected = { onUseMonetChange(it == 1) },
                                        leading = { IconTile(Icons.Filled.DisplaySettings, contentDescription = if (isZh) "界面风格" else "UI Style") }
                                    )
                                },
                                {
                                    MaterialSwitchItem(
                                        headline = if (isZh) "启用悬浮底栏" else "Floating Nav Bar",
                                        supporting = if (isZh) "在屏幕底部使用悬浮样式的导航栏" else "Use floating-style navigation bar at the bottom of the screen",
                                        checked = floatingNavBar,
                                        onCheckedChange = { newVal ->
                                            onFloatingNavBarChange(newVal)
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        leading = { IconTile(Icons.Filled.Dock, contentDescription = null) }
                                    )
                                }
                            ))
                        } else {
                            ThemedOptionCard(useMonet = monet, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(aboutBlurModifier), miuixColor = aboutCardColor, miuixGlass = false) {
                                if (os4Style) {
                                    var styleDropdownExpanded by remember { mutableStateOf(false) }
                                    var versionDropdownExpanded by remember { mutableStateOf(false) }
                                    GlassDropdownPreference(onSelectedIndexChange = { index -> if (index == 1) onUseMonetChange(true) }, items = listOf("MiuiX", "Material"), selectedIndex = if (monet) 1 else 0, title = if (isZh) "界面风格" else "UI Style", backdrop = backdrop, renderInRootScaffold = false, enabled = isPageActive || !styleDropdownExpanded, onExpandedChange = { styleDropdownExpanded = it })

                                    GlassDropdownPreference(
                                        onSelectedIndexChange = { index ->
                                            val value = index == 0
                                            if (value == os4Style) return@GlassDropdownPreference
                                            scope.launch {
                                                delay(StyleSwitchDelayMillis)
                                                onOs4StyleChange(value)
                                            }
                                        },
                                        items = listOf("OS4", "OS3"),
                                        selectedIndex = if (os4Style) 0 else 1,
                                        title = if (isZh) "样式版本" else "Style Version",
                                        backdrop = backdrop,
                                        renderInRootScaffold = false,
                                        enabled = isPageActive || !versionDropdownExpanded,
                                        onExpandedChange = { versionDropdownExpanded = it },
                                    )
                                } else {
                                    WindowDropdownPreference(items = listOf("MiuiX", "Material"), selectedIndex = if (monet) 1 else 0, title = if (isZh) "界面风格" else "UI Style", onSelectedIndexChange = { index -> if (index == 1) onUseMonetChange(true) })
                                    WindowDropdownPreference(items = listOf("OS4", "OS3"), selectedIndex = if (os4Style) 0 else 1, title = if (isZh) "样式版本" else "Style Version", onSelectedIndexChange = { onOs4StyleChange(it == 0) })
                                }
                                AnimatedVisibility(
                                    visible = !monet,
                                    enter = expandVertically(animationSpec = tween(320, easing = CubicBezierEasing(0.12f, 0.0f, 0.05f, 1.0f))) + fadeIn(tween(200)),
                                    exit = shrinkVertically(animationSpec = tween(260, easing = CubicBezierEasing(0.12f, 0.0f, 0.05f, 1.0f))) + fadeOut(tween(160))
                                ) {
                                    BasicComponent(title = if (isZh) "启用Monet颜色" else "Enable Monet Colors", summary = if (isZh) "从壁纸提取颜色作为主题色" else "Derive theme colors from wallpaper", endActions = { ThemedSwitch(checked = miuixMonet, onCheckedChange = null, useMonet = monet) }, onClick = { onMiuixMonetChange(!miuixMonet); hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) })
                                }
                                BasicComponent(title = if (isZh) "启用悬浮底栏" else "Floating Nav Bar", summary = if (isZh) "在屏幕底部使用悬浮样式的导航栏" else "Use floating-style navigation bar at the bottom of the screen", endActions = { ThemedSwitch(checked = floatingNavBar, onCheckedChange = null, useMonet = monet) }, onClick = { onFloatingNavBarChange(!floatingNavBar); hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) })
                            }
                        }
                        }
                    }
                    item(key = "config_io") {
                        Spacer(modifier = Modifier.height(16.dp))
                        if (useMonet) {
                            MaterialSegmentedColumn(modifier = Modifier.padding(horizontal = 20.dp), items = listOf(
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "导出软件配置" else "Export App Config",
                                        leading = { IconTile(Icons.Filled.Upload, contentDescription = if (isZh) "导出软件配置" else "Export App Config") },
                                        trailing = { MaterialChevron() },
                                        onClick = {
                                            scope.launch {
                                                if (!ModuleDetector.requestRoot()) {
                                                    Toast.makeText(context, if (isZh) "需要 Root 权限" else "Root access required", Toast.LENGTH_SHORT).show()
                                                    return@launch
                                                }
                                                exportLauncher.launch(if (isZh) "SetoSkins_配置_备份.prop" else "SetoSkins_Config_Backup.prop")
                                            }
                                        }
                                    )
                                },
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "导入软件配置" else "Import App Config",
                                        leading = { IconTile(Icons.Filled.Download, contentDescription = if (isZh) "导入软件配置" else "Import App Config") },
                                        trailing = { MaterialChevron() },
                                        onClick = {
                                            scope.launch {
                                                if (!ModuleDetector.requestRoot()) {
                                                    Toast.makeText(context, if (isZh) "需要 Root 权限" else "Root access required", Toast.LENGTH_SHORT).show()
                                                    return@launch
                                                }
                                                importLauncher.launch(arrayOf("*/*"))
                                            }
                                        }
                                    )
                                },
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "重置模块配置" else "Reset Module Config",
                                        leading = { IconTile(Icons.Filled.RestartAlt, contentDescription = if (isZh) "重置模块配置" else "Reset Module Config") },
                                        trailing = { MaterialChevron() },
                                        onClick = { showResetDialog = true }
                                    )
                                }
                            ))
                        } else {
                            ThemedOptionCard(useMonet = useMonet, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(aboutBlurModifier), miuixColor = aboutCardColor, miuixGlass = false) {
                                ArrowPreference(title = if (isZh) "导出软件配置" else "Export App Config", onClick = {
                                    scope.launch {
                                        if (!ModuleDetector.requestRoot()) {
                                            Toast.makeText(context, if (isZh) "需要 Root 权限" else "Root access required", Toast.LENGTH_SHORT).show()
                                            return@launch
                                        }
                                        exportLauncher.launch(if (isZh) "SetoSkins_配置_备份.prop" else "SetoSkins_Config_Backup.prop")
                                    }
                                })
                                ArrowPreference(title = if (isZh) "导入软件配置" else "Import App Config", onClick = {
                                    scope.launch {
                                        if (!ModuleDetector.requestRoot()) {
                                            Toast.makeText(context, if (isZh) "需要 Root 权限" else "Root access required", Toast.LENGTH_SHORT).show()
                                            return@launch
                                        }
                                        importLauncher.launch(arrayOf("*/*"))
                                    }
                                })
                                ArrowPreference(title = if (isZh) "重置模块配置" else "Reset Module Config", onClick = { showResetDialog = true })
                            }
                        }
                    }
                    item(key = "support") {
                        Spacer(modifier = Modifier.height(16.dp))
                        if (useMonet) {
                            MaterialSegmentedColumn(modifier = Modifier.padding(horizontal = 20.dp), items = listOf(
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "致谢" else "Credits",
                                        leading = { IconTile(Icons.Filled.Info, contentDescription = if (isZh) "致谢" else "Credits") },
                                        trailing = { MaterialChevron() },
                                        onClick = onNavigateToCredits
                                    )
                                },
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "捐赠" else "Donate",
                                        leading = { IconTile(Icons.Filled.Favorite, contentDescription = if (isZh) "捐赠" else "Donate") },
                                        trailing = { MaterialChevron() },
                                        onClick = onNavigateToDonate
                                    )
                                },
                                {
                                    MaterialListItem(
                                        headline = if (isZh) "QQ群组" else "QQ Group",
                                        leading = { IconTile(Icons.Filled.Groups, contentDescription = if (isZh) "QQ群组" else "QQ Group") },
                                        trailing = { MaterialChevron() },
                                        onClick = { openQqGroup() }
                                    )
                                }
                            ))
                        } else {
                            ThemedOptionCard(useMonet = useMonet, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(aboutBlurModifier), miuixColor = aboutCardColor, miuixGlass = false) {
                                ArrowPreference(title = if (isZh) "致谢" else "Credits", onClick = onNavigateToCredits)
                                ArrowPreference(title = if (isZh) "捐赠" else "Donate", onClick = onNavigateToDonate)
                                ArrowPreference(title = if (isZh) "QQ群组" else "QQ Group", onClick = { openQqGroup() })
                            }
                        }
                    }
                    item(key = "check_update") {
                        Spacer(modifier = Modifier.height(16.dp))
                        val checkUpdate: () -> Unit = {
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                Toast.makeText(context, if (isZh) "正在检查更新..." else "Checking for updates...", Toast.LENGTH_SHORT).show()
                                scope.launch {
                                    val info = UpdateManager.checkAppUpdate(context)
                                    isCheckingUpdate = false
                                    if (info.hasUpdate) {
                                        updateInfo = info
                                        showUpdateDialog = true
                                        onDialogVisibilityChange(true)
                                    } else {
                                        Toast.makeText(context, if (isZh) "已是最新版本" else "Already up to date", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        if (useMonet) {
                            MaterialSegmentedColumn(modifier = Modifier.padding(horizontal = 20.dp), items = listOf({
                                MaterialListItem(
                                    headline = if (isZh) "检查更新" else "Check Update",
                                    leading = { IconTile(Icons.Filled.SystemUpdate, contentDescription = if (isZh) "检查更新" else "Check Update") },
                                    trailing = { MaterialChevron() },
                                    onClick = checkUpdate
                                )
                            }))
                        } else {
                            ThemedOptionCard(
                                useMonet = useMonet,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(aboutBlurModifier),
                                miuixColor = aboutCardColor,
                                miuixGlass = false,
                            ) {
                                Box(modifier = Modifier.clickable { checkUpdate() }) {
                                    ArrowPreference(
                                        title = if (isZh) "检查更新" else "Check Update",
                                        onClick = null
                                    )
                                }
                            }
                        }
                    }
                    if (floatingNavBar) {
                        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(60.dp)) }
                    }
                }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        val aboutBarFadeDistancePx = remember(density) { with(density) { 72.dp.toPx() } }
        val aboutBarAlpha by remember {
            derivedStateOf {
                if (!listState.canScrollForward) {
                    1f
                } else {
                    when (listState.firstVisibleItemIndex) {
                        0 -> 0f
                        1 -> (listState.firstVisibleItemScrollOffset.toFloat() / aboutBarFadeDistancePx).coerceIn(0f, 1f)
                        else -> 1f
                    }
                }
            }
        }
        if (useMonet) {
            if (materialAboutBarBackdrop != null) {
                BlurredMaterialTopBar(
                    backdrop = materialAboutBarBackdrop,
                    blurEnabled = true,
                    modifier = Modifier.align(Alignment.TopCenter),
                    alpha = { aboutBarAlpha },
                ) {
                    TopAppBar(
                        title = {
                            MaterialText(
                                text = "关于",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            titleContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = aboutBarAlpha),
                        ),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                    )
                }
            } else {
                TopAppBar(
                    title = {
                        MaterialText(
                            text = "关于",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = aboutBarColor.copy(alpha = aboutBarAlpha),
                        scrolledContainerColor = aboutBarColor.copy(alpha = aboutBarAlpha),
                        titleContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = aboutBarAlpha),
                    ),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                )
            }
        } else if (os4Style && aboutBarBackdrop != null) {
            Os4GlassTopAppBar(
                title = "关于",
                backdrop = aboutBarBackdrop,
                expandable = false,
                modifier = Modifier.align(Alignment.TopCenter),
                titleAlpha = { aboutBarAlpha },
                backgroundAlpha = { aboutBarAlpha },
            )
        } else if (aboutBarBackdrop != null) {
            BlurredTopBar(
                backdrop = aboutBarBackdrop,
                blurEnabled = true,
                alpha = { aboutBarAlpha },
            ) {
                Os3AboutBar(aboutBarAlpha = aboutBarAlpha)
            }
        } else {
            Column(modifier = Modifier.background(aboutBarColor.copy(alpha = aboutBarAlpha))) {
                Os3AboutBar(aboutBarAlpha = aboutBarAlpha)
            }
        }
    }
}

@Composable
private fun Os3AboutBar(aboutBarAlpha: Float) {
    SmallTopAppBar(
        title = "关于",
        color = Color.Transparent,
        titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = aboutBarAlpha),
    )
}
