package top.xihale.bangumi.mini.shared.core.utils

/**
 * @author why
 * @since 12/15/23
 */
fun Regex.groupValueOne(targetText: String): String {
    return groupValue(targetText, 1)
}

fun Regex.groupValue(targetText: String, group: Int): String {
    return find(targetText)?.groupValues?.getOrNull(group).orEmpty()
}