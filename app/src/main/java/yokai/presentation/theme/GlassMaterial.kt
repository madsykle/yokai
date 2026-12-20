package yokai.presentation.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.annotation.ColorInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.preference.PreferenceManager
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.getResourceColor

/** Shared control material; radius is in dp, tint overrides the theme's surface color. */
object GlassMaterial {
    const val REDUCE_TRANSPARENCY = "oboro_reduce_transparency"
    const val STRONG_TINT = "oboro_glass_strong_tint"

    fun drawable(context: Context, cornerRadiusDp: Float = 24f, @ColorInt tint: Int? = null): Drawable {
        require(cornerRadiusDp.isFinite() && cornerRadiusDp >= 0f)
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val surface = tint ?: context.getResourceColor(R.attr.colorSurface)
        val solid = preferences.getBoolean(REDUCE_TRANSPARENCY, false)
        val strong = preferences.getBoolean(STRONG_TINT, true)
        val dark = ColorUtils.calculateLuminance(surface) < 0.5
        val radius = cornerRadiusDp * context.resources.displayMetrics.density
        val opacity = glassOpacity(solid, strong)
        val base = GradientDrawable().apply {
            cornerRadius = radius
            setColor(ColorUtils.setAlphaComponent(surface, opacity))
        }
        if (solid) return base

        // ponytail: simulated refraction only; add backdrop sampling only with a profiled supported source.
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                ColorUtils.setAlphaComponent(Color.WHITE, if (dark) 18 else 100),
                Color.TRANSPARENT,
                ColorUtils.setAlphaComponent(Color.BLACK, if (dark) 28 else 8),
            ),
        ).apply { cornerRadius = radius }
        val rim = GradientDrawable().apply {
            cornerRadius = radius
            setColor(Color.TRANSPARENT)
            setStroke(
                context.resources.displayMetrics.density.coerceAtLeast(1f).toInt(),
                ColorUtils.setAlphaComponent(if (dark) Color.WHITE else Color.BLACK, if (dark) 36 else 18),
            )
        }
        return LayerDrawable(arrayOf(base, sheen, rim))
    }
}

/** Paints only the background: text and icons are never blurred or made translucent. */
@Composable
fun Modifier.glassMaterial(cornerRadiusDp: Float = 24f): Modifier {
    val context = LocalContext.current
    val material = remember(context, cornerRadiusDp) { GlassMaterial.drawable(context, cornerRadiusDp) }
    return drawBehind {
        material.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        drawIntoCanvas { material.draw(it.nativeCanvas) }
    }
}
