package io.github.aedev.flow.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Dimensions {
    // Strict 4dp spatial rhythm (Nagham Design System)
    val ListItemHeight: Dp = 68.dp
    val ListThumbnailSize: Dp = 52.dp
    val SuggestionItemHeight: Dp = 56.dp

    val GridThumbnailHeightBig: Dp = 140.dp
    val GridThumbnailHeightSmall: Dp = 112.dp
    val AlbumThumbnailSize: Dp = 156.dp

    val ThumbnailCornerRadius: Dp = 12.dp
    val CardCornerRadius: Dp = 16.dp

    val MoodButtonHeight: Dp = 44.dp

    val ContentPaddingHorizontal: Dp = 16.dp
    val ContentPaddingVertical: Dp = 16.dp
    val ItemSpacing: Dp = 12.dp
    val SectionSpacing: Dp = 24.dp

    val PlayerHorizontalPadding: Dp = 24.dp
}

enum class GridItemSize {
    BIG,
    SMALL,
    ;

    val thumbnailHeight: Dp
        get() =
            when (this) {
                BIG -> Dimensions.GridThumbnailHeightBig
                SMALL -> Dimensions.GridThumbnailHeightSmall
            }
}
