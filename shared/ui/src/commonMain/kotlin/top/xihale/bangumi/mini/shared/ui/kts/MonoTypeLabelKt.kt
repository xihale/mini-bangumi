package top.xihale.bangumi.mini.shared.ui.kts

import org.jetbrains.compose.resources.StringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_blank
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_co_star
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_guest
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_main
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_other
import top.xihale.bangumi.mini.core_resource.resources.person_type_band
import top.xihale.bangumi.mini.core_resource.resources.person_type_company
import top.xihale.bangumi.mini.core_resource.resources.person_type_individual
import top.xihale.bangumi.mini.core_resource.resources.type_unknown
import top.xihale.bangumi.mini.shared.core.types.MonoCastType
import top.xihale.bangumi.mini.shared.core.types.PersonType

/**
 * 将角色出演类型 [MonoCastType] 映射为对应的本地化字符串资源。
 *
 * @param type 角色出演类型常量。
 */
fun monoCastTypeLabelRes(@MonoCastType type: Int): StringResource = when (type) {
    MonoCastType.MAIN -> Res.string.mono_cast_main
    MonoCastType.CO_STAR -> Res.string.mono_cast_co_star
    MonoCastType.GUEST -> Res.string.mono_cast_guest
    MonoCastType.BLANK -> Res.string.mono_cast_blank
    MonoCastType.OTHER -> Res.string.mono_cast_other
    else -> Res.string.type_unknown
}

/**
 * 将人物类型 [PersonType] 映射为对应的本地化字符串资源。
 *
 * @param type 人物类型常量。
 */
fun personTypeLabelRes(@PersonType type: Int): StringResource = when (type) {
    PersonType.MAIN -> Res.string.person_type_individual
    PersonType.COMPANY -> Res.string.person_type_company
    PersonType.BAND -> Res.string.person_type_band
    else -> Res.string.type_unknown
}
