package top.xihale.bangumi.mini.shared.ui.kts

import androidx.compose.runtime.Composable
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_not_set
import org.jetbrains.compose.resources.stringResource

@Composable
fun String.orNotSet() = ifBlank { stringResource(Res.string.global_not_set) }