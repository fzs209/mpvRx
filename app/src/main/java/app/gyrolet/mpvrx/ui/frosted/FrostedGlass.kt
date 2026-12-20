/*
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package app.gyrolet.mpvrx.ui.frosted

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import app.gyrolet.mpvrx.preferences.AppearancePreferences
import app.gyrolet.mpvrx.preferences.preference.collectAsState
import org.koin.compose.koinInject

/**
 * Whether the lightweight Frosted effect is on. Unlike Liquid Glass it never samples the
 * backdrop behind it: the "frost" is a translucent gradient fill, a faint diagonal sheen
 * and a rim that catches light at the top — the Smoovie Watch-stats-card treatment ported
 * from plain `android.graphics` to Compose. It therefore works on every Android version,
 * over the player video (including HDR/native surfaces) and in separate popup windows.
 */
@Composable
fun frostedEffectActive(): Boolean {
  val enabled by koinInject<AppearancePreferences>().frostedEffectEnabled.collectAsState()
  return enabled
}

/**
 * The single-colour version of the frosted fill, for Material components that only accept
 * a container colour (e.g. a stock `AlertDialog`) instead of a modifier.
 */
fun frostedContainerColor(base: Color): Color =
  base.copy(alpha = base.alpha.coerceIn(0f, 1f).coerceAtMost(0.92f) * 0.96f)

/**
 * Frosted-glass surface: [baseColor] as a top-lit translucent gradient (its own alpha is
 * preserved, so player-button opacity still applies), a faint diagonal sheen, and a 1dp
 * rim drawn over the content — bright at the top, fading by the bottom, exactly like the
 * `drawGlassPanel` rim in the original snippet. Callers gate this on [frostedEffectActive]
 * and pass a transparent container colour where the host component allows it.
 */
fun Modifier.frostedGlass(
  shape: Shape,
  baseColor: Color,
): Modifier {
  val darkSurface = baseColor.luminance() < 0.5f
  val topAlpha = baseColor.alpha.coerceIn(0f, 0.92f)
  val fill =
    Brush.verticalGradient(
      listOf(
        baseColor.copy(alpha = topAlpha),
        baseColor.copy(alpha = topAlpha * 0.86f),
      ),
    )
  val rim =
    Brush.verticalGradient(
      listOf(
        Color.White.copy(alpha = if (darkSurface) 0.30f else 0.85f),
        Color.White.copy(alpha = if (darkSurface) 0.08f else 0.40f),
      ),
    )
  val sheenAlpha = if (darkSurface) 0.07f else 0.22f
  return drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val sheen =
      Brush.linearGradient(
        colorStops =
          arrayOf(
            0.25f to Color.Transparent,
            0.45f to Color.White.copy(alpha = sheenAlpha),
            0.65f to Color.Transparent,
          ),
        start = Offset.Zero,
        end = Offset(size.width, size.height * 0.6f),
      )
    val strokeWidth = 1.dp.toPx()
    onDrawBehind {
      clipPath(Path().apply { addOutline(outline) }) {
        drawRect(fill)
        drawRect(sheen)
      }
    }
    onDrawWithContent {
      drawContent()
      drawOutline(outline, rim, style = Stroke(strokeWidth))
    }
  }
}
