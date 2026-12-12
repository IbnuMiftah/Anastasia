package com.anastasia.core.ui

enum class AnastasiaTab(
    val label: String,
    val iconRes: Int,
) {
    Library("Library", AnastasiaIcons.LibraryBig),
    Discover("Discover", AnastasiaIcons.Compass),
    Saved("Saved", AnastasiaIcons.Bookmark),
}
