package com.example.miuix.todo.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import component.effect.BgEffectBackground
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class AboutLink(
    val title: String,
    val summary: String,
    val value: String,
    val uri: String?,
)

@Composable
fun AboutScreen(
    appName: String,
    versionName: String,
    versionCode: Int,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
    val scrollProgress by remember {
        derivedStateOf {
            val identity = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "identity" }
            if (identity == null) {
                if (listState.firstVisibleItemIndex > 0) 1f else 0f
            } else {
                (-identity.offset.toFloat() / identity.size.coerceAtLeast(1)).coerceIn(0f, 1f)
            }
        }
    }
    val appBarProgress = ((scrollProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
    val collapsed = scrollProgress >= 1f
    val blurActive = shaderSupported && collapsed
    val links = remember {
        listOf(
            AboutLink("Miuix 项目", "", "GitHub", "https://github.com/compose-miuix-ui/miuix"),
            AboutLink("许可证", "", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
        )
    }
    Scaffold(
        containerColor = surfaceColor,
        topBar = {
            Box(
                modifier = if (blurActive) {
                    Modifier.textureBlur(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(0.dp),
                        blurRadius = 25f,
                        colors = BlurDefaults.blurColors(
                            blendColors = listOf(BlendColorEntry(surfaceColor.copy(alpha = 0.82f))),
                        ),
                    )
                } else {
                    Modifier
                },
            ) {
                TodoTopAppBar(
                    title = "关于",
                    largeTitle = "",
                    color = if (blurActive) Color.Transparent else surfaceColor.copy(alpha = 0f),
                    titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = appBarProgress),
                    navigationIcon = { BackNavigationButton(onBack) },
                    scrollBehavior = scrollBehavior,
                    defaultWindowInsetsPadding = false,
                )
            }
        },
    ) { padding ->
        BgEffectBackground(
            dynamicBackground = shaderSupported,
            isFullSize = true,
            isOs3Effect = true,
            modifier = Modifier.fillMaxSize(),
            bgModifier = if (shaderSupported) Modifier.layerBackdrop(backdrop) else Modifier,
            alpha = { (1f - scrollProgress).coerceIn(0f, 1f) },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "identity") {
                    AboutIdentity(
                        appName = appName,
                        versionName = versionName,
                        versionCode = versionCode,
                        scrollProgress = scrollProgress,
                        backdrop = backdrop,
                        blurEnabled = shaderSupported,
                    )
                }
                item(key = "project") {
                    AboutCard(backdrop = backdrop, blurEnabled = shaderSupported) {
                        links.forEach { link ->
                            ArrowPreference(
                                title = link.title,
                                summary = link.summary,
                                endActions = { Text(link.value, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) },
                                onClick = {
                                    link.uri?.let { uri -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
                                },
                            )
                        }
                    }
                }
                item(key = "credits") {
                    AboutCard(backdrop = backdrop, blurEnabled = shaderSupported) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("界面采用 Miuix Compose 组件构建。", color = MiuixTheme.colorScheme.onSurface)
                            Text("感谢所有开源项目与贡献者。", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutIdentity(
    appName: String,
    versionName: String,
    versionCode: Int,
    scrollProgress: Float,
    backdrop: LayerBackdrop,
    blurEnabled: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .graphicsLayer { alpha = 1f - (scrollProgress * 0.85f) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.96f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MiuixTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Checklist,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
            Text(
                text = appName,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .then(
                        if (blurEnabled) {
                            Modifier.textureBlur(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(16.dp),
                                blurRadius = 80f,
                                colors = BlurDefaults.blurColors(
                                    blendColors = listOf(
                                        BlendColorEntry(MiuixTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                    ),
                                ),
                                contentBlendMode = ComposeBlendMode.DstIn,
                            )
                        } else {
                            Modifier
                        },
                    ),
                fontSize = 35.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.primary,
            )
            Text(
                text = "v$versionName ($versionCode)",
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun AboutCard(
    backdrop: LayerBackdrop,
    blurEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val modifier = Modifier
        .padding(horizontal = 12.dp)
        .then(
            if (blurEnabled) {
                Modifier.textureBlur(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(16.dp),
                    blurRadius = 28f,
                    colors = BlurDefaults.blurColors(
                        blendColors = listOf(
                            BlendColorEntry(MiuixTheme.colorScheme.surface.copy(alpha = 0.76f)),
                        ),
                    ),
                )
            } else {
                Modifier
            },
        )
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(
            color = if (blurEnabled) {
                Color.Transparent
            } else {
                MiuixTheme.colorScheme.surface.copy(alpha = 0.28f)
            },
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
        content = content,
    )
}
