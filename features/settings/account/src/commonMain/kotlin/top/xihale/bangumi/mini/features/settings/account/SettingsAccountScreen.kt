package top.xihale.bangumi.mini.features.settings.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_avatar
import top.xihale.bangumi.mini.core_resource.resources.global_network_service
import top.xihale.bangumi.mini.core_resource.resources.global_network_service_pixiv_id_error
import top.xihale.bangumi.mini.core_resource.resources.global_save
import top.xihale.bangumi.mini.core_resource.resources.ic_section_save
import top.xihale.bangumi.mini.core_resource.resources.settings_account_info
import top.xihale.bangumi.mini.core_resource.resources.settings_avatar
import top.xihale.bangumi.mini.core_resource.resources.settings_change_avatar
import top.xihale.bangumi.mini.core_resource.resources.settings_info
import top.xihale.bangumi.mini.features.settings.account.business.SettingsAccountEvent
import top.xihale.bangumi.mini.features.settings.account.business.SettingsAccountSideEffect
import top.xihale.bangumi.mini.features.settings.account.business.SettingsAccountState
import top.xihale.bangumi.mini.features.settings.account.business.SettingsAccountViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.EditInfoType
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.button.LoadingIconButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertInputDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertInputDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberUnsavedChangesBackGuard
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonCircle
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItemTrailing
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.orNotSet
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsAccountRoute(
    viewModel: SettingsAccountViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val requestExit = rememberUnsavedChangesBackGuard(
        hasUnsavedChanges = baseState.data.hasUnsavedChanges,
        onDiscard = onNavUp,
    )
    val avatarPickLauncher = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) viewModel.onEvent(SettingsAccountEvent.Action.OnPickAvatar(file))
    }

    viewModel.collectBaseSideEffect {
        when (it) {
            SettingsAccountSideEffect.OnNavUp -> onNavUp()
        }
    }

    SettingsAccountScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SettingsAccountEvent.UI.OnNavUp -> requestExit()
                is SettingsAccountEvent.UI.OnNavScreen -> onNavScreen(it.screen)
                is SettingsAccountEvent.UI.OnPickAvatar -> avatarPickLauncher.launch()
            }
        },
    )
}

@Composable
private fun SettingsAccountScreen(
    uiState: UiState<SettingsAccountState>,
    onUiEvent: (SettingsAccountEvent.UI) -> Unit,
    onActionEvent: (SettingsAccountEvent.Action) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_account_info),
                scrollBehavior = scrollBehavior,
                actions = {
                    if (LocalSharedState.current.isLogin) {
                        uiState.data.run {
                            LoadingIconButton(
                                loading = loading,
                                enabled = loading.not() && hasUnsavedChanges,
                                onClick = { onActionEvent(SettingsAccountEvent.Action.OnSave) }
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_section_save),
                                    contentDescription = stringResource(Res.string.global_save)
                                )
                            }
                        }
                    }
                },
                onNavigationClick = { onUiEvent(SettingsAccountEvent.UI.OnNavUp) }
            )
        }
    ) {
        BgmRequireLogin(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
        ) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(it),
                onRefresh = { onActionEvent(SettingsAccountEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = { SettingsAccountSkeletonContent() },
            ) { state ->
                SettingsAccountScreenContent(state, onUiEvent, onActionEvent)
            }
        }
    }
}


@Composable
private fun SettingsAccountScreenContent(
    state: SettingsAccountState,
    onUiEvent: (SettingsAccountEvent.UI) -> Unit,
    onActionEvent: (SettingsAccountEvent.Action) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val inputDialogState = rememberAlertInputDialogState()
    val popupTipState = LocalPopupTipState.current

    Column(modifier = Modifier.padding(bottom = zenContentBottomPadding())) {
        SettingContainer(label = { Text(text = stringResource(Res.string.settings_avatar)) }) {
            SettingItem(
                title = "",
                shape = ListItemDefaults.segmentedShapes(0, 1),
                leadingContent = {
                    AsyncImage(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        model = if (state.avatarBytes.isNotEmpty()) state.avatarBytes else state.avatar,
                        contentDescription = stringResource(Res.string.global_avatar)
                    )
                },
                trailingContent = {
                    SettingItemTrailing(text = stringResource(Res.string.settings_change_avatar))
                },
                onClick = { onUiEvent(SettingsAccountEvent.UI.OnPickAvatar) }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_info)) }) {
            state.items.entries.forEachIndexed { index, data ->
                SettingItem(
                    title = stringResource(EditInfoType.string(data.key)),
                    shape = ListItemDefaults.segmentedShapes(index, state.items.size),
                    leadingContent = null,
                    trailingContent = null,
                    supportingContent = { Text(text = data.value.orNotSet()) },
                    onClick = {
                        scope.launch {
                            inputDialogState.show {
                                it.copy(
                                    title = getString(EditInfoType.string(data.key)),
                                    value = data.value,
                                    singleLine = data.key != EditInfoType.TYPE_INTRO,
                                    extraString = data.key
                                )
                            }
                        }
                    }
                )
            }
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.global_network_service)) }) {
            state.networkItems.entries.forEachIndexed { index, data ->
                SettingItem(
                    title = stringResource(EditInfoType.string(data.key)),
                    shape = ListItemDefaults.segmentedShapes(index, state.networkItems.size),
                    leadingContent = null,
                    trailingContent = null,
                    supportingContent = { Text(text = data.value.orNotSet()) },
                    onClick = {
                        scope.launch {
                            inputDialogState.show {
                                it.copy(
                                    title = getString(EditInfoType.string(data.key)),
                                    value = data.value,
                                    singleLine = true,
                                    extraString = data.key
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    BgmAlertInputDialog(
        state = inputDialogState,
        onConfirm = {
            scope.launch {
                if (it.extraString == EditInfoType.TYPE_INTERNET_PIXI && it.value.toLongOrNull() == null) {
                    popupTipState.showToast(getString(Res.string.global_network_service_pixiv_id_error))
                } else {
                    onActionEvent(SettingsAccountEvent.Action.OnEditInfo(it.extraString, it.value))
                }
            }
        }
    )
}


/**
 * 账号设置页初始加载骨架，按头像、基本信息与网络服务三个分段卡片布局占位。
 */
@Composable
private fun SettingsAccountSkeletonContent() {
    Column(modifier = Modifier.padding(bottom = ContentMargin)) {
        SettingContainer(
            label = {
                SkeletonBox(
                    modifier = Modifier
                        .width(48.dp)
                        .height(14.dp),
                )
            }
        ) {
            SegmentedListItem(
                modifier = Modifier
                    .padding(vertical = 1.dp)
                    .fillMaxWidth(),
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(0, 1),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                leadingContent = { SkeletonCircle(size = 56.dp) },
                trailingContent = {
                    SkeletonBox(
                        modifier = Modifier
                            .width(64.dp)
                            .height(14.dp),
                    )
                },
                content = { },
            )
        }

        SettingsAccountSkeletonSection(
            labelWidth = 64.dp,
            itemCount = 5,
        )

        SettingsAccountSkeletonSection(
            labelWidth = 72.dp,
            itemCount = 7,
        )
    }
}

/**
 * 账号设置页单个分段信息卡片骨架。
 *
 * @param labelWidth 分段标题占位宽度
 * @param itemCount 分段内条目数量
 */
@Composable
private fun SettingsAccountSkeletonSection(
    labelWidth: Dp,
    itemCount: Int,
) {
    SettingContainer(
        label = {
            SkeletonBox(
                modifier = Modifier
                    .width(labelWidth)
                    .height(14.dp),
            )
        }
    ) {
        repeat(itemCount) { index ->
            val titleFraction = if (index % 2 == 0) 0.28f else 0.36f
            val valueFraction = if (index % 3 == 0) 0.56f else 0.42f
            SegmentedListItem(
                modifier = Modifier
                    .padding(vertical = 1.dp)
                    .fillMaxWidth(),
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(index, itemCount),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                supportingContent = {
                    SkeletonLine(
                        modifier = Modifier.padding(top = ContentMarginHalf / 2),
                        height = 12.dp,
                        fraction = valueFraction,
                    )
                },
                content = {
                    SkeletonLine(
                        height = 15.dp,
                        fraction = titleFraction,
                    )
                },
            )
        }
    }
}

@Composable
@Preview
private fun PreviewSettingsAccountScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        SettingsAccountScreen(
            uiState = UiState(
                SettingsAccountState()
            ),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
