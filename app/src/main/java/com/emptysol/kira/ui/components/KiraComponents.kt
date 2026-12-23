package com.emptysol.kira.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.emptysol.kira.ui.theme.KiraAmber
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraEmerald
import com.emptysol.kira.ui.theme.KiraRose
import com.emptysol.kira.ui.theme.ObsidianSurface
import com.emptysol.kira.ui.theme.ObsidianSurfaceHigh

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    color: Color = ObsidianSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = color,
            shape = RoundedCornerShape(24.dp),
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            color = color,
            shape = RoundedCornerShape(24.dp),
            modifier = modifier,
            content = content
        )
    }
}

@Composable
fun StatusPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color = KiraCyan,
    modifier: Modifier = Modifier
) {
    val bg = if (active) accent.copy(alpha = 0.14f) else ObsidianSurfaceHigh
    val fg = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SyncBadge(isSynced: Boolean, modifier: Modifier = Modifier) {
    val color = if (isSynced) KiraEmerald else KiraAmber
    val label = if (isSynced) "Synced" else "Pending"
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
fun SignalMeter(rssiDbm: Int, modifier: Modifier = Modifier) {
    val normalized = ((rssiDbm + 100f) / 60f).coerceIn(0.08f, 1f)
    val barColor = when {
        rssiDbm >= -60 -> KiraEmerald
        rssiDbm >= -75 -> KiraCyan
        rssiDbm >= -85 -> KiraAmber
        else -> KiraRose
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "$rssiDbm dBm",
            style = MaterialTheme.typography.labelMedium,
            color = barColor
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(ObsidianSurfaceHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(normalized)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.6f), barColor)))
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
