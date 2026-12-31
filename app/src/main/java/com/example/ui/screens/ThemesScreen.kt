package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.TelegramSquircleIcon
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springPressScale
import com.example.ui.theme.AppThemeCatalog
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.AppThemeSpec
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun ThemesScreen(
    selectedThemeId: AppThemeId,
    liquidGlassEnabled: Boolean,
    ultraLiteMode: Boolean,
    onSelectTheme: (AppThemeId) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onToggleUltraLite: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val themePairs = remember { AppThemeCatalog.all.chunked(2) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item(key = "themes_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("themes_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Settings"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Active: ${extra.spec.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TelegramSquircleIcon(
                        icon = Icons.Rounded.Palette,
                        tint = primary,
                        size = 40.dp,
                        iconSize = 22.dp
                    )
                }
            }

            // Liquid Glass Master Switch Card
            item(key = "liquid_glass_toggle_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            strong = true,
                            accentBorder = if (liquidGlassEnabled) primary else null,
                            elevation = if (ultraLiteMode) 0.dp else 8.dp
                        )
                        .clickable { onToggleLiquidGlass(!liquidGlassEnabled) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.BlurOn,
                                tint = primary,
                                size = 44.dp,
                                iconSize = 24.dp
                            )
                            Column {
                                Text(
                                    text = "Liquid Glass Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (liquidGlassEnabled) {
                                        "Translucent frosted glass & specular borders ON"
                                    } else {
                                        "Solid clean cards active (ultra crisp)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = liquidGlassEnabled,
                            onCheckedChange = onToggleLiquidGlass,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            ),
                            modifier = Modifier.testTag("themes_liquid_glass_switch")
                        )
                    }

                    // Live Miniature Preview Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        primary.copy(alpha = if (liquidGlassEnabled) 0.24f else 0.12f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = if (liquidGlassEnabled) 0.22f else 0.08f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                if (liquidGlassEnabled) Color.White.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Live preview updates whole app instantly",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(primary)
                        )
                    }
                }
            }

            // Ultra-Smooth Anti-Lag Mode Master Card
            item(key = "ultra_lite_toggle_card") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            strong = true,
                            accentBorder = if (ultraLiteMode) extra.successColor else null
                        )
                        .clickable { onToggleUltraLite(!ultraLiteMode) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TelegramSquircleIcon(
                            icon = Icons.Rounded.Bolt,
                            tint = extra.successColor,
                            size = 44.dp,
                            iconSize = 24.dp
                        )
                        Column {
                            Text(
                                text = "Ultra-Smooth (Anti-Lag)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (ultraLiteMode) {
                                    "ON — Pauses particles & shadows for max FPS"
                                } else {
                                    "OFF — Full animated theme effects active"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = ultraLiteMode,
                        onCheckedChange = onToggleUltraLite,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = extra.successColor
                        ),
                        modifier = Modifier.testTag("themes_ultra_lite_switch")
                    )
                }
            }

            item(key = "themes_section_title") {
                Text(
                    text = "SEASONAL & STUDIO THEMES",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = primary,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }

            // 2-Column Grid of Theme Cards
            themePairs.forEachIndexed { rowIndex, pair ->
                item(key = "theme_row_$rowIndex") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { spec ->
                            ThemePreviewCard(
                                spec = spec,
                                selected = spec.id == selectedThemeId,
                                onClick = { onSelectTheme(spec.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    spec: AppThemeSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (selected) spec.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        animationSpec = tween(240),
        label = "themeCardBorder"
    )

    Column(
        modifier = modifier
            .springPressScale(interactionSource, 0.95f)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(spec.bgGradientTop, spec.bgGradientBottom)
                )
            )
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(12.dp)
            .testTag("theme_card_${spec.id.storageKey}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tag & Checkmark Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = spec.colorScheme.primary.copy(alpha = 0.18f)
            ) {
                Text(
                    text = spec.tag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = spec.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = spec.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Miniature Mock UI bars inside the theme card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(spec.colorScheme.surface.copy(alpha = 0.78f))
                .border(
                    width = 1.dp,
                    color = if (spec.isDark) Color.White.copy(alpha = 0.14f) else spec.colorScheme.outline,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(spec.colorScheme.primary, spec.colorScheme.secondary)
                            )
                        )
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(spec.colorScheme.onSurface.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(spec.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(spec.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(spec.colorScheme.primary, spec.colorScheme.secondary)
                            )
                        )
                )
            }
        }

        // Swatch Dots + Title
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                spec.previewSwatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                1.dp,
                                if (spec.isDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.14f),
                                CircleShape
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = spec.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = spec.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
