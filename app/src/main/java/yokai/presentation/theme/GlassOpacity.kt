package yokai.presentation.theme

internal fun glassOpacity(reduceTransparency: Boolean, strongTint: Boolean): Int =
    if (reduceTransparency) 255 else if (strongTint) 245 else 230
