package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState as rememberHorizontalScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_bold
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_code
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_font_color
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_font_size
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_italic
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_link
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_mask
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_quote
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_strikethrough
import top.xihale.bangumi.mini.core_resource.resources.bbcode_action_underline
import top.xihale.bangumi.mini.core_resource.resources.comment_error_dismiss
import top.xihale.bangumi.mini.core_resource.resources.composer_action_emoji
import top.xihale.bangumi.mini.core_resource.resources.composer_action_keyboard
import top.xihale.bangumi.mini.core_resource.resources.composer_emoji_item_cd
import top.xihale.bangumi.mini.core_resource.resources.emoji_bgm
import top.xihale.bangumi.mini.core_resource.resources.emoji_blake
import top.xihale.bangumi.mini.core_resource.resources.emoji_musume
import top.xihale.bangumi.mini.core_resource.resources.emoji_tv
import top.xihale.bangumi.mini.core_resource.resources.emoji_tv_1
import top.xihale.bangumi.mini.core_resource.resources.emoji_tv_2
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.global_preview
import top.xihale.bangumi.mini.core_resource.resources.ic_action_add_link
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_code
import top.xihale.bangumi.mini.core_resource.resources.ic_action_emoji_emotions
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_bold
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_color_text
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_italic
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_quote
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_size
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_strikethrough
import top.xihale.bangumi.mini.core_resource.resources.ic_action_format_underlined
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_keyboard
import top.xihale.bangumi.mini.core_resource.resources.ic_action_preview
import top.xihale.bangumi.mini.core_resource.resources.ic_action_visibility_off
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.core_resource.resources.reply_comment_hint
import top.xihale.bangumi.mini.core_resource.resources.reply_comment_send
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.BBCode
import top.xihale.bangumi.mini.shared.core.utils.ImePanelColumn
import top.xihale.bangumi.mini.shared.core.utils.bbcodeBold
import top.xihale.bangumi.mini.shared.core.utils.bbcodeCode
import top.xihale.bangumi.mini.shared.core.utils.bbcodeEmpty
import top.xihale.bangumi.mini.shared.core.utils.bbcodeFontColor
import top.xihale.bangumi.mini.shared.core.utils.bbcodeFontSize
import top.xihale.bangumi.mini.shared.core.utils.bbcodeItalic
import top.xihale.bangumi.mini.shared.core.utils.bbcodeLink
import top.xihale.bangumi.mini.shared.core.utils.bbcodeMask
import top.xihale.bangumi.mini.shared.core.utils.bbcodeQuote
import top.xihale.bangumi.mini.shared.core.utils.bbcodeStrikethrough
import top.xihale.bangumi.mini.shared.core.utils.bbcodeUnderline
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.insertBBCode
import top.xihale.bangumi.mini.shared.core.utils.insertEmoji
import top.xihale.bangumi.mini.shared.core.utils.parseAsHtml
import top.xihale.bangumi.mini.shared.core.utils.rememberBgmEmojis
import top.xihale.bangumi.mini.shared.core.utils.rememberBlakeEmojis
import top.xihale.bangumi.mini.shared.core.utils.rememberImePanelState
import top.xihale.bangumi.mini.shared.core.utils.rememberMusumeEmojis
import top.xihale.bangumi.mini.shared.core.utils.rememberTvEmojis
import top.xihale.bangumi.mini.shared.core.utils.rememberTvExtend1Emojis
import top.xihale.bangumi.mini.shared.core.utils.rememberTvExtend2Emojis
import top.xihale.bangumi.mini.shared.core.utils.resetSize
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.AlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberUnsavedChangesDismissGuard
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.component.turnstile.BgmTurnstile
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.comment.TransparentDialog
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.comment.commentDialogProperties
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun CommentDialog(
    dialogState: AlertDialogState,
    anchor: CommentDialogAnchor,
    onSendCommentSuccess: (Long) -> Unit = { },
) {
    if (dialogState.showing) {
        val viewModel = koinViewModel<CommentViewModel>(
            key = anchor.key,
            parameters = { parametersOf(anchor) }
        )
        val state by viewModel.collectAsState()
        val requestDismiss = rememberUnsavedChangesDismissGuard(
            hasUnsavedChanges = state.hasUnsavedDraft,
            onDiscard = {
                viewModel.onEvent(CommentEvent.OnTextChange(TextFieldValue()))
                dialogState.dismiss()
            },
        )

        viewModel.collectSideEffect {
            when (it) {
                is CommentSideEffect.OnSendCommentSuccess -> {
                    onSendCommentSuccess(it.replyId)
                    dialogState.dismiss()
                }
            }
        }

        TransparentDialog(
            onDismissRequest = requestDismiss,
            properties = commentDialogProperties,
            content = {
                CommentDialogContent(
                    state = state,
                    dialogState = dialogState,
                    onDismissRequest = requestDismiss,
                    onEvent = viewModel::onEvent
                )
            }
        )
    }
}

@Composable
fun CommentDialogContent(
    state: CommentState,
    dialogState: AlertDialogState,
    onDismissRequest: () -> Unit = { dialogState.dismiss() },
    onEvent: (CommentEvent) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .weight(1f)
                .clickWithoutRipped { onDismissRequest() }
        )

        BgmHorizontalDivider()

        var showEmojiPanel by remember { mutableStateOf(false) }
        var showPreviewPanel by remember { mutableStateOf(false) }

        val panelState = rememberImePanelState(
            onResetPanel = {
                showEmojiPanel = false
                showPreviewPanel = false
            }
        )

        ImePanelColumn(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface),
            state = panelState,
            panelContent = {
                CommentDialogPanel(
                    modifier = Modifier.fillMaxSize(),
                    showEmojiPanel = showEmojiPanel,
                    showPreviewPanel = showPreviewPanel,
                    value = state.comment,
                    onValueChange = { onEvent(CommentEvent.OnTextChange(it)) }
                )
            }
        ) {
            val focusRequester = remember { FocusRequester() }
            val launcher = rememberFilePickerLauncher(FileKitType.Image) {
                if (it == null) {
                    focusRequester.requestFocus()
                } else {
                    onEvent(CommentEvent.OnImagePickResult(it))
                }
            }

            InputActionBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ContentMarginHalf),
                value = state.comment,
                onValueChange = { onEvent(CommentEvent.OnTextChange(it)) },
                onPickImage = { launcher.launch() },
                showEmojiPanel = panelState.showPanel && showEmojiPanel,
                onToggleEmojiPanel = {
                    panelState.togglePanel(it) {
                        showEmojiPanel = it
                        showPreviewPanel = false
                    }
                },
                showPreviewPanel = panelState.showPanel && showPreviewPanel,
                onTogglePreviewPanel = {
                    panelState.togglePanel(it) {
                        showEmojiPanel = false
                        showPreviewPanel = it
                    }
                }
            )

            val errorMessage = state.errorMessage
            if (!errorMessage.isNullOrBlank()) {
                CommentErrorBanner(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMarginHalf)
                        .padding(bottom = ContentMarginHalf),
                    message = errorMessage,
                    onDismiss = { onEvent(CommentEvent.DismissError) },
                )
            }

            if (state.comment.text.isNotBlank()) {
                BgmTurnstile(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMarginHalf),
                    refreshKey = state.turnstileRefreshKey,
                    onToken = {
                        onEvent(CommentEvent.OnReceiveTurnstileToken(it))
                    }
                )
            }

            Row(
                modifier = Modifier
                    .padding(horizontal = ContentMarginHalf)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                BmgTextField(
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    contentPadding = PaddingValues(ContentMarginHalf),
                    value = state.comment,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    onValueChange = { onEvent(CommentEvent.OnTextChange(it)) },
                    shape = MaterialTheme.shapes.small,
                    autoFocus = true,
                    maxLines = 6,
                    minLines = 3,
                    placeholder = {
                        if (state.anchor.reply != ComposeReply.Empty) {
                            val primary = MaterialTheme.colorScheme.primary
                            val hint by produceState(AnnotatedString(""), primary) {
                                value = buildAnnotatedString {
                                    pushStyle(SpanStyle(fontWeight = FontWeight.Medium, color = primary))
                                    append(state.anchor.reply.user.nickname)
                                    pop()
                                    append(": ")
                                    append(state.anchor.reply.content.parseAsHtml(primary))
                                }
                            }
                            Text(
                                text = hint,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = LocalTextStyle.current
                            )
                        } else {
                            Text(text = stringResource(Res.string.reply_comment_hint))
                        }
                    },
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                Button(
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .padding(bottom = ContentMarginHalf, end = ContentMarginHalf)
                        .resetSize(),
                    enabled = state.comment.text.isNotBlank() && !state.sending && state.turnstile.isNotBlank(),
                    onClick = {
                        onEvent(CommentEvent.SendComment(state.comment.text))
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            modifier = Modifier.alpha(if (state.sending) 0f else 1f),
                            text = if (state.anchor.reply == ComposeReply.Empty) {
                                stringResource(Res.string.reply_comment_send)
                            } else {
                                stringResource(Res.string.reply_comment)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )

                        if (state.sending) CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}


/**
 * 评论弹窗内联错误提示条，展示发送或上传失败原因并支持手动关闭。
 *
 * @param message 错误信息文案
 * @param onDismiss 关闭错误提示条的回调
 * @param modifier 修饰符
 */
@Composable
private fun CommentErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ContentMarginHalf, top = ContentMarginHalf / 2, end = ContentMarginHalf / 2, bottom = ContentMarginHalf / 2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            IconButton(
                modifier = Modifier.size(28.dp),
                onClick = onDismiss,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_close),
                    contentDescription = stringResource(Res.string.comment_error_dismiss),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
fun InputActionBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    showEmojiPanel: Boolean = false,
    onToggleEmojiPanel: (Boolean) -> Unit = {},
    showPreviewPanel: Boolean = false,
    onTogglePreviewPanel: (Boolean) -> Unit = {},
    onPickImage: () -> Unit = {},
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
        Row(
            modifier = modifier.horizontalScroll(rememberHorizontalScrollState()),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_bold),
                contentDescription = stringResource(Res.string.bbcode_action_bold),
                size = 24.dp,
                bbCode = bbcodeBold,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_italic),
                contentDescription = stringResource(Res.string.bbcode_action_italic),
                size = 22.dp,
                bbCode = bbcodeItalic,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_underlined),
                contentDescription = stringResource(Res.string.bbcode_action_underline),
                bbCode = bbcodeUnderline,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_strikethrough),
                contentDescription = stringResource(Res.string.bbcode_action_strikethrough),
                bbCode = bbcodeStrikethrough,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_size),
                contentDescription = stringResource(Res.string.bbcode_action_font_size),
                bbCode = bbcodeFontSize,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_visibility_off),
                contentDescription = stringResource(Res.string.bbcode_action_mask),
                bbCode = bbcodeMask,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_color_text),
                contentDescription = stringResource(Res.string.bbcode_action_font_color),
                bbCode = bbcodeFontColor,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_add_link),
                contentDescription = stringResource(Res.string.bbcode_action_link),
                bbCode = bbcodeLink,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_code),
                contentDescription = stringResource(Res.string.bbcode_action_code),
                bbCode = bbcodeCode,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_format_quote),
                contentDescription = stringResource(Res.string.bbcode_action_quote),
                bbCode = bbcodeQuote,
            ) {
                onValueChange(value.insertBBCode(it))
            }
            InputActionBarButton(
                icon = vectorResource(Res.drawable.ic_action_image),
                contentDescription = stringResource(Res.string.global_image),
            ) {
                onPickImage()
            }
            InputActionBarButton(
                icon = if (showEmojiPanel) {
                    vectorResource(Res.drawable.ic_action_keyboard)
                } else {
                    vectorResource(Res.drawable.ic_action_emoji_emotions)
                },
                contentDescription = stringResource(resolveEmojiPanelActionLabel(showEmojiPanel)),
            ) {
                onToggleEmojiPanel(!showEmojiPanel)
            }
            InputActionBarButton(
                icon = if (showPreviewPanel) {
                    vectorResource(Res.drawable.ic_action_keyboard)
                } else {
                    vectorResource(Res.drawable.ic_action_preview)
                },
                contentDescription = stringResource(resolvePreviewPanelActionLabel(showPreviewPanel)),
            ) {
                onTogglePreviewPanel(!showPreviewPanel)
            }
        }
    }
}

/**
 * 解析表情面板切换按钮的无障碍与提示文案资源。
 *
 * @param showEmojiPanel 当前是否正在展示表情面板。
 */
internal fun resolveEmojiPanelActionLabel(showEmojiPanel: Boolean): StringResource =
    if (showEmojiPanel) Res.string.composer_action_keyboard else Res.string.composer_action_emoji

/**
 * 解析预览面板切换按钮的无障碍与提示文案资源。
 *
 * @param showPreviewPanel 当前是否正在展示预览面板。
 */
internal fun resolvePreviewPanelActionLabel(showPreviewPanel: Boolean): StringResource =
    if (showPreviewPanel) Res.string.composer_action_keyboard else Res.string.global_preview

/**
 * 评论与发帖工具栏图标按钮，保留 Material 3 默认 `48.dp` 触控热区并附带长按或悬停提示。
 *
 * @param icon 按钮图标矢量资源。
 * @param contentDescription 按钮无障碍标签与提示文案。
 * @param size 图标视觉尺寸，默认 `20.dp`。
 * @param modifier 外部修饰符。
 * @param bbCode 关联的 BBCode 标签定义。
 * @param onClick 点击按钮时的回调。
 */
@Composable
private fun InputActionBarButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
    bbCode: BBCode = bbcodeEmpty,
    onClick: (BBCode) -> Unit = {},
) {
    val tooltipState = rememberTooltipState(isPersistent = false)

    TooltipBox(
        state = tooltipState,
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above, 4.dp),
        focusable = false,
        tooltip = {
            PlainTooltip(
                modifier = Modifier.padding(horizontal = ContentMargin),
                contentColor = MaterialTheme.colorScheme.onSurface,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.small,
                shadowElevation = 1.dp,
            ) {
                Text(
                    modifier = Modifier.padding(ContentMarginHalf),
                    text = contentDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        IconButton(
            modifier = modifier,
            onClick = { onClick(bbCode) },
        ) {
            Icon(
                imageVector = icon,
                modifier = Modifier.size(size),
                contentDescription = contentDescription,
            )
        }
    }
}

@Composable
fun CommentDialogPanel(
    modifier: Modifier,
    showEmojiPanel: Boolean,
    showPreviewPanel: Boolean,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
) {
    when {
        showEmojiPanel -> {
            BgmTabHorizontalPager(
                modifier = modifier,
                style = MaterialTheme.typography.bodyMedium,
                tabs = remember {
                    persistentListOf(
                        ComposeTextTab(0, Res.string.emoji_tv),
                        ComposeTextTab(1, Res.string.emoji_tv_1),
                        ComposeTextTab(2, Res.string.emoji_tv_2),
                        ComposeTextTab(3, Res.string.emoji_bgm),
                        ComposeTextTab(4, Res.string.emoji_musume),
                        ComposeTextTab(5, Res.string.emoji_blake),
                    )
                }
            ) {
                val emojis = when (it) {
                    0 -> rememberTvEmojis()
                    1 -> rememberTvExtend1Emojis()
                    2 -> rememberTvExtend2Emojis()
                    3 -> rememberBgmEmojis()
                    4 -> rememberMusumeEmojis()
                    5 -> rememberBlakeEmojis()
                    else -> persistentListOf()
                }
                val lazyGridState = rememberScrollUpLazyGridState()

                LazyVerticalGrid(
                    modifier = Modifier.fillMaxSize(),
                    columns = GridCells.Adaptive(if (it == 4 || it == 5) 60.dp else 40.dp),
                    state = lazyGridState,
                    contentPadding = PaddingValues(ContentMarginHalf),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                ) {
                    items(emojis, key = { emoji -> emoji.smileId }) { emoji ->
                        val emojiDescription = stringResource(Res.string.composer_emoji_item_cd, emoji.smileId)
                        val modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clickable { onValueChange(value.insertEmoji(emoji)) }
                            .padding(ContentMarginHalf)

                        if (emoji.url != null) {
                            AsyncImage(
                                model = emoji.url,
                                modifier = modifier,
                                contentScale = ContentScale.Crop,
                                contentDescription = emojiDescription,
                            )
                        } else {
                            Image(
                                modifier = modifier,
                                painter = painterResource(requireNotNull(emoji.image)),
                                contentScale = ContentScale.Crop,
                                contentDescription = emojiDescription,
                            )
                        }
                    }
                }
            }
        }

        showPreviewPanel -> {
            BgmTabHorizontalPager(
                modifier = modifier,
                tabs = remember { persistentListOf(ComposeTextTab(0, Res.string.global_preview)) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(ContentMargin)
                ) {
                    val previewText by produceState("", value.text) {
                        this.value = value.text.bbcodeToHtml()
                    }

                    BgmLinkedText(
                        modifier = Modifier.fillMaxSize(),
                        text = previewText,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewCommentDialogContent() {
    PreviewColumn {
        CommentDialogContent(
            dialogState = rememberAlertDialogState(),
            state = CommentState(
                anchor = CommentDialogAnchor(CommentTarget.Topic(TopicType.TYPE_UNKNOWN, 0))
            ),
            onEvent = {

            }
        )
    }
}
