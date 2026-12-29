package top.xihale.bangumi.mini.features.index.detail.business

/**
 * [IndexDetailSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class IndexDetailSideEffect {
    /**
     * 目录删除完成后返回上一页。
     */
    data object OnNavUp : IndexDetailSideEffect()

    /**
     * 目录信息更新成功后关闭编辑弹窗。
     */
    data object OnUpdateIndexSuccess : IndexDetailSideEffect()
}