package blbl.cat3399.core.prefs

/** Empty stored keys mean the original default; obsolete keys never create an empty page. */
fun <T> orderedVisiblePages(
    available: List<T>,
    selectedKeys: List<String>,
    fallback: List<T> = available,
    keyOf: (T) -> String,
): List<T> {
    if (selectedKeys.isEmpty()) return available
    val byKey = available.associateBy(keyOf)
    return selectedKeys.distinct().mapNotNull(byKey::get).ifEmpty { fallback }
}
