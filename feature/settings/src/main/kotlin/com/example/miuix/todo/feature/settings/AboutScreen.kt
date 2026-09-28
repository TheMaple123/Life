package com.example.miuix.todo.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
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
    val context = LocalContext.current
    val links = listOf(
        AboutLink("Miuix 项目", "查看界面组件的源码与文档", "GitHub", "https://github.com/compose-miuix-ui/miuix"),
        AboutLink("许可证", "查看 Apache 2.0 许可证", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = "关于",
                largeTitle = "",
                navigationIcon = { BackNavigationButton(onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "identity") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 28.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(88.dp).clip(RoundedCornerShape(24.dp)).background(MiuixTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MiuixTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp))
                    }
                    Text(text = appName, modifier = Modifier.padding(top = 14.dp), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface)
                    Text(text = "v$versionName ($versionCode)", modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center, fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
            item(key = "project") {
                SmallTitle("项目")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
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
                SmallTitle("致谢")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("界面采用 Miuix Compose 组件构建。", color = MiuixTheme.colorScheme.onSurface)
                        Text("感谢所有开源项目与贡献者。", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
        }
    }
}
