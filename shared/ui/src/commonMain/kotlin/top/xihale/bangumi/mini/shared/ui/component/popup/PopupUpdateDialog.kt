package top.xihale.bangumi.mini.shared.ui.component.popup

import androidx.compose.foundation.layout.heightIn
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.parseMarkdown
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_download
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.AlertDialogState
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

/**
 * 展示应用更新说明并提供下载入口。
 *
 * @param release 当前可用的应用发布信息。
 * @param state 弹窗的显示状态。
 * @param onDownload 点击下载后的回调。
 */
@Composable
fun PopupUpdateDialog(
    release: ComposeAppRelease,
    state: AlertDialogState,
    onDownload: (ComposeAppRelease) -> Unit,
) {
    val scope = rememberCoroutineScope()
    if (state.showing && release != ComposeAppRelease.Empty) {
        AlertDialog(
            onDismissRequest = { state.dismiss() },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            confirmButton = {
                HideDialogStatusBar()
                Button(
                    shape = MaterialTheme.shapes.small,
                    onClick = {
                        state.dismiss()
                        scope.launch {
                            delay(200.milliseconds)
                            onDownload(release)
                        }
                    },
                    content = { Text(stringResource(Res.string.global_download)) },
                )
            },
            dismissButton = {
                TextButton(
                    shape = MaterialTheme.shapes.small,
                    onClick = { state.dismiss() },
                    content = { Text(stringResource(Res.string.global_cancel)) },
                )
            },
            title = {
                Text(
                    text = release.tagName.uppercase(),
                    style = MaterialTheme.typography.titleLarge.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Markdown(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    state = remember(release.body) { parseMarkdown(release.body) },
                    typography = markdownTypography(
                        h1 = MaterialTheme.typography.headlineLarge,
                        h2 = MaterialTheme.typography.headlineMedium,
                        h3 = MaterialTheme.typography.headlineSmall,
                        h4 = MaterialTheme.typography.titleLarge,
                        h5 = MaterialTheme.typography.titleMedium,
                        h6 = MaterialTheme.typography.titleSmall,
                        textLink = TextLinkStyles(
                            style = MaterialTheme.typography.bodyLarge
                                .copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline,
                                    color = MaterialTheme.colorScheme.primary
                                ).toSpanStyle()
                        )
                    ),
                    colors = markdownColor(
                        text = MaterialTheme.colorScheme.onSurface,
                    )
                )
            },
            properties = state.properties,
        )
    }
}
