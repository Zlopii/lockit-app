package app.lockit.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lockit.ui.theme.PixelSurfaces

/** Corner shape for item [index] of [count] in a Pixel-style grouped list. */
fun groupShape(index: Int, count: Int): Shape {
    val outer = 24.dp
    val inner = 4.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
fun GroupItem(
    index: Int,
    count: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = groupShape(index, count)
    val mod = modifier.fillMaxWidth().padding(bottom = if (index == count - 1) 0.dp else 2.dp)
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = PixelSurfaces.card, modifier = mod) { content() }
    } else {
        Surface(shape = shape, color = PixelSurfaces.card, modifier = mod) { content() }
    }
}

@Composable
fun PixelSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
        } else null,
    )
}

@Composable
fun AppRow(
    label: String,
    icon: ImageBitmap,
    locked: Boolean,
    index: Int,
    count: Int,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupItem(index, count, onClick = { onToggle(!locked) }, modifier = modifier) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(16.dp))
            PixelSwitch(checked = locked, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    summary: String?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    GroupItem(index, count, onClick = onClick) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (summary != null) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(16.dp))
                trailing()
            }
        }
    }
}

/** An icon sitting in one of the Material 3 Expressive shapes (cookie, sunny, ...). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapedIcon(
    icon: ImageVector,
    container: Color,
    content: Color,
    size: Dp = 56.dp,
    cookie: Boolean = true,
) {
    val shape = remember(cookie) {
        (if (cookie) MaterialShapes.Cookie9Sided else MaterialShapes.Sunny).toShape()
    }
    Box(
        modifier = Modifier.size(size).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.45f))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapedAppIcon(icon: ImageBitmap, container: Color, size: Dp = 112.dp) {
    val shape = remember { MaterialShapes.Cookie12Sided.toShape() }
    Box(
        modifier = Modifier.size(size).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(size * 0.56f))
    }
}
