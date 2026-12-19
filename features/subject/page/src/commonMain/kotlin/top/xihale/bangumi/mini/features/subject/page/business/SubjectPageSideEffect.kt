package top.xihale.bangumi.mini.features.subject.page.business

/**
 * [SubjectPageSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SubjectPageSideEffect {
    /**
     * 展示快捷修改收藏状态弹窗。
     */
    data object ShowCollectionDialog : SubjectPageSideEffect()
}