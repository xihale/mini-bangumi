package top.xihale.bangumi.mini.features.index.page.dialog

/**
 * [IndexDialogSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class IndexDialogSideEffect {
    data object OnSaveSuccess : IndexDialogSideEffect()

    /**
     * 新建目录成功后关闭目录创建弹窗。
     */
    data object OnCreateIndexSuccess : IndexDialogSideEffect()
}