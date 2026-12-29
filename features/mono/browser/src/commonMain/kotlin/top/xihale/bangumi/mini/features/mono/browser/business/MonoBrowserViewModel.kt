package top.xihale.bangumi.mini.features.mono.browser.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.mono_cat_character
import top.xihale.bangumi.mini.core_resource.resources.mono_cat_mecha
import top.xihale.bangumi.mini.core_resource.resources.mono_cat_organization
import top.xihale.bangumi.mini.core_resource.resources.mono_cat_ship
import top.xihale.bangumi.mini.core_resource.resources.mono_character_list
import top.xihale.bangumi.mini.core_resource.resources.mono_gender_female
import top.xihale.bangumi.mini.core_resource.resources.mono_gender_male
import top.xihale.bangumi.mini.core_resource.resources.mono_job_actor
import top.xihale.bangumi.mini.core_resource.resources.mono_job_cv
import top.xihale.bangumi.mini.core_resource.resources.mono_job_illustrator
import top.xihale.bangumi.mini.core_resource.resources.mono_job_mangaka
import top.xihale.bangumi.mini.core_resource.resources.mono_job_musician
import top.xihale.bangumi.mini.core_resource.resources.mono_job_producer
import top.xihale.bangumi.mini.core_resource.resources.mono_job_writer
import top.xihale.bangumi.mini.core_resource.resources.mono_month_1
import top.xihale.bangumi.mini.core_resource.resources.mono_month_10
import top.xihale.bangumi.mini.core_resource.resources.mono_month_11
import top.xihale.bangumi.mini.core_resource.resources.mono_month_12
import top.xihale.bangumi.mini.core_resource.resources.mono_month_2
import top.xihale.bangumi.mini.core_resource.resources.mono_month_3
import top.xihale.bangumi.mini.core_resource.resources.mono_month_4
import top.xihale.bangumi.mini.core_resource.resources.mono_month_5
import top.xihale.bangumi.mini.core_resource.resources.mono_month_6
import top.xihale.bangumi.mini.core_resource.resources.mono_month_7
import top.xihale.bangumi.mini.core_resource.resources.mono_month_8
import top.xihale.bangumi.mini.core_resource.resources.mono_month_9
import top.xihale.bangumi.mini.core_resource.resources.mono_person_list
import top.xihale.bangumi.mini.core_resource.resources.type_mono_query_collect
import top.xihale.bangumi.mini.core_resource.resources.type_mono_query_comment
import top.xihale.bangumi.mini.core_resource.resources.type_mono_query_dateline
import top.xihale.bangumi.mini.core_resource.resources.type_mono_query_title
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.MonoOrderByType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [MonoBrowserViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class MonoBrowserViewModel(
    private val args: Screen.MonoBrowser,
) : BaseViewModel<MonoBrowserState, MonoBrowserSideEffect, MonoBrowserEvent.Action>() {

    override fun createInitialState() = MonoBrowserState(
        title = if (args.type == MonoType.CHARACTER) Res.string.mono_character_list else Res.string.mono_person_list,
        param = initParam(),
        typeFilters = createTypeFilters(args.type),
        genderFilters = persistentListOf(
            ComposeTextTab(label = Res.string.mono_gender_male, type = "1"),
            ComposeTextTab(label = Res.string.mono_gender_female, type = "2")
        ),
        bloodFilters = persistentListOf(
            ComposeTextTab(labelText = "A", type = "1"),
            ComposeTextTab(labelText = "B", type = "2"),
            ComposeTextTab(labelText = "AB", type = "3"),
            ComposeTextTab(labelText = "O", type = "4")
        ),
        monthFilters = persistentListOf(
            ComposeTextTab(label = Res.string.mono_month_1, type = "1"),
            ComposeTextTab(label = Res.string.mono_month_2, type = "2"),
            ComposeTextTab(label = Res.string.mono_month_3, type = "3"),
            ComposeTextTab(label = Res.string.mono_month_4, type = "4"),
            ComposeTextTab(label = Res.string.mono_month_5, type = "5"),
            ComposeTextTab(label = Res.string.mono_month_6, type = "6"),
            ComposeTextTab(label = Res.string.mono_month_7, type = "7"),
            ComposeTextTab(label = Res.string.mono_month_8, type = "8"),
            ComposeTextTab(label = Res.string.mono_month_9, type = "9"),
            ComposeTextTab(label = Res.string.mono_month_10, type = "10"),
            ComposeTextTab(label = Res.string.mono_month_11, type = "11"),
            ComposeTextTab(label = Res.string.mono_month_12, type = "12"),
        ),
        sortFilters = persistentListOf(
            ComposeTextTab(type = MonoOrderByType.TYPE_DATELINE, label = Res.string.type_mono_query_dateline),
            ComposeTextTab(type = MonoOrderByType.TYPE_COLLECT, label = Res.string.type_mono_query_collect),
            ComposeTextTab(type = MonoOrderByType.TYPE_COMMENT, label = Res.string.type_mono_query_comment),
            ComposeTextTab(type = MonoOrderByType.TYPE_TITLE, label = Res.string.type_mono_query_title),
        )
    )


    override fun onEvent(event: MonoBrowserEvent.Action) {
        when (event) {
            is MonoBrowserEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is MonoBrowserEvent.Action.OnChangeFilterOrderBy -> onChangeFilterOrderBy(event.orderBy)
            is MonoBrowserEvent.Action.OnChangeFilterType -> onChangeFilterType(event.type)
            is MonoBrowserEvent.Action.OnChangeFilterGender -> onChangeFilterGender(event.gender)
            is MonoBrowserEvent.Action.OnChangeFilterBloodType -> onChangeFilterBloodType(event.bloodType)
            is MonoBrowserEvent.Action.OnChangeFilterMonth -> onChangeFilterMonth(event.month)
            is MonoBrowserEvent.Action.OnResetFilters -> onResetFilters()
        }
    }

    private fun onChangeFilterOrderBy(orderBy: String) = intent {
        reduceData { state.copy(param = state.param.copy(orderBy = orderBy)) }
    }

    private fun onChangeFilterType(type: String) = intent {
        reduceData {
            if (state.param.mutexParam.type == type) {
                state.copy(param = state.param.copy(mutexParam = MonoBrowserBody.BrowserMonoMutexParam.Empty))
            } else {
                state.copy(param = state.param.copy(mutexParam = state.param.mutexParam.toFilterType(type)))
            }
        }
    }

    private fun onChangeFilterGender(gender: String) = intent {
        reduceData {
            if (state.param.mutexParam.gender == gender) {
                state.copy(param = state.param.copy(mutexParam = MonoBrowserBody.BrowserMonoMutexParam.Empty))
            } else {
                state.copy(param = state.param.copy(mutexParam = state.param.mutexParam.toFilterGender(gender)))
            }
        }
    }

    private fun onChangeFilterBloodType(bloodType: String) = intent {
        reduceData {
            if (state.param.mutexParam.bloodType == bloodType) {
                state.copy(param = state.param.copy(mutexParam = MonoBrowserBody.BrowserMonoMutexParam.Empty))
            } else {
                state.copy(param = state.param.copy(mutexParam = state.param.mutexParam.toFilterBloodType(bloodType)))
            }
        }
    }

    private fun onChangeFilterMonth(month: String) = intent {
        reduceData {
            if (state.param.mutexParam.month == month) {
                state.copy(param = state.param.copy(mutexParam = MonoBrowserBody.BrowserMonoMutexParam.Empty))
            } else {
                state.copy(param = state.param.copy(mutexParam = state.param.mutexParam.toFilterMonth(month)))
            }
        }
    }

    private fun onResetFilters() = intent {
        reduceData {
            state.copy(param = state.param.copy(mutexParam = MonoBrowserBody.BrowserMonoMutexParam.Empty))
        }
    }

    private fun initParam(): MonoBrowserBody {
        return args.param.copy(
            orderBy = args.param.orderBy.ifBlank { MonoOrderByType.TYPE_DATELINE }
        )
    }

    private fun createTypeFilters(@MonoType type: Int): SerializeList<ComposeTextTab<String>> {
        return if (type == MonoType.CHARACTER) {
            persistentListOf(
                ComposeTextTab(label = Res.string.mono_cat_character, type = "1"),
                ComposeTextTab(label = Res.string.mono_cat_mecha, type = "2"),
                ComposeTextTab(label = Res.string.mono_cat_ship, type = "3"),
                ComposeTextTab(label = Res.string.mono_cat_organization, type = "4"),
            )
        } else {
            persistentListOf(
                ComposeTextTab(label = Res.string.mono_job_cv, type = "1"),
                ComposeTextTab(label = Res.string.mono_job_mangaka, type = "2"),
                ComposeTextTab(label = Res.string.mono_job_illustrator, type = "7"),
                ComposeTextTab(label = Res.string.mono_job_producer, type = "3"),
                ComposeTextTab(label = Res.string.mono_job_musician, type = "4"),
                ComposeTextTab(label = Res.string.mono_job_writer, type = "8"),
                ComposeTextTab(label = Res.string.mono_job_actor, type = "6"),
            )
        }
    }
}