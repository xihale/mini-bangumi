package top.xihale.bangumi.mini.shared.ui.kts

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
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [monoCastTypeLabelRes] 与 [personTypeLabelRes] 枚举文案资源映射单元测试。
 */
class MonoTypeLabelKtTest {

    @Test
    fun mapsAllMonoCastTypesToLocalizedResources() {
        assertEquals(Res.string.mono_cast_main, monoCastTypeLabelRes(MonoCastType.MAIN))
        assertEquals(Res.string.mono_cast_co_star, monoCastTypeLabelRes(MonoCastType.CO_STAR))
        assertEquals(Res.string.mono_cast_guest, monoCastTypeLabelRes(MonoCastType.GUEST))
        assertEquals(Res.string.mono_cast_blank, monoCastTypeLabelRes(MonoCastType.BLANK))
        assertEquals(Res.string.mono_cast_other, monoCastTypeLabelRes(MonoCastType.OTHER))
        assertEquals(Res.string.type_unknown, monoCastTypeLabelRes(MonoCastType.UNKNOWN))
        assertEquals(Res.string.type_unknown, monoCastTypeLabelRes(999))
    }

    @Test
    fun mapsAllPersonTypesToLocalizedResources() {
        assertEquals(Res.string.person_type_individual, personTypeLabelRes(PersonType.MAIN))
        assertEquals(Res.string.person_type_company, personTypeLabelRes(PersonType.COMPANY))
        assertEquals(Res.string.person_type_band, personTypeLabelRes(PersonType.BAND))
        assertEquals(Res.string.type_unknown, personTypeLabelRes(PersonType.UNKNOWN))
        assertEquals(Res.string.type_unknown, personTypeLabelRes(999))
    }
}
