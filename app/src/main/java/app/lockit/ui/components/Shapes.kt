package app.lockit.ui.components

import android.graphics.Matrix
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/** Material 3 Expressive style shapes (cookie, sunny), built with androidx.graphics.shapes. */
class PolygonShape(polygon: RoundedPolygon) : Shape {
    private val normalized = polygon.normalized()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = normalized.toPath()
        path.transform(Matrix().apply { setScale(size.width, size.height) })
        return Outline.Generic(path.asComposePath())
    }
}

object ExpressiveShapes {
    val Cookie9 = PolygonShape(RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.5f)))
    val Cookie12 = PolygonShape(RoundedPolygon.star(12, innerRadius = 0.8f, rounding = CornerRounding(0.5f)))
    val Sunny = PolygonShape(RoundedPolygon.star(8, innerRadius = 0.8f, rounding = CornerRounding(0.15f)))
}
