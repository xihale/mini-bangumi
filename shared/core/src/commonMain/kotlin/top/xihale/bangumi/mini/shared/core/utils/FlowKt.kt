package top.xihale.bangumi.mini.shared.core.utils

import kotlinx.coroutines.flow.MutableStateFlow


inline fun <reified T> mutableStateFlowOf(v: T) = MutableStateFlow(v)