/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.ExpandedBlurMode
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.ui.SettingsGroupCard
import com.agupta07505.smartisland.ui.SettingsGroupTitle
import com.agupta07505.smartisland.ui.SliderSettingItem
import com.agupta07505.smartisland.ui.components.SegmentedOptionBar
import com.agupta07505.smartisland.ui.glass.Switch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.agupta07505.smartisland.ui.glass.IslandGlassPreset
import com.agupta07505.smartisland.ui.glass.TrueLiquidGlassOptics
import com.agupta07505.smartisland.ui.glass.trueLiquidGlassOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun ExpandedStyleCard(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope,
    blurRadius: MutableFloatState,
    mediaOpacity: MutableFloatState,
    mediaBlurRadius: MutableFloatState,
    gradientStrength: MutableFloatState,
    onPickColor: (String, Int, Long) -> Unit
) {
    SettingsGroupCard(spacing = 10.dp) {
        SettingsGroupTitle(text = stringResource(R.string.expanded_style_card_title))

        LiquidGlassStudioBlock(settings, repository, scope)

        SettingsDivider(0.2f, modifier = Modifier.padding(vertical = 4.dp))

        ExpandedThemeBlock(settings, repository, scope)

        SettingsDivider(0.2f, modifier = Modifier.padding(vertical = 2.dp))

        ExpandedBlurBlock(settings, repository, scope, blurRadius)

        SettingsDivider(0.2f, modifier = Modifier.padding(vertical = 4.dp))

        MediaLookBlock(settings, repository, scope, mediaOpacity, mediaBlurRadius)

        SettingsDivider(0.2f, modifier = Modifier.padding(vertical = 4.dp))

        GradientBlock(settings, repository, scope, gradientStrength, onPickColor)
    }
}

@Composable
private fun ColumnScope.LiquidGlassStudioBlock(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope
) {
    var localIntensity by remember(settings.islandGlassIntensity) {
        mutableFloatStateOf(settings.islandGlassIntensity)
    }
    val activePreset = IslandGlassPreset.fromId(settings.islandGlassStyle)
    val isLightPreview = settings.expandedTheme == SmartIslandSettings.EXPANDED_THEME_LIGHT

    // Live interactive optical preview card over a vibrant liquid aurora mesh
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(if (isLightPreview) Color(0xFFEAF2FF) else Color(0xFF0B1020))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.25f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.18f, size.height * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFA855F7).copy(alpha = 0.68f), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.75f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.82f, size.height * 0.75f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFEC4899).copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(size.width * 0.55f, size.height * 0.15f),
                    radius = size.width * 0.42f
                ),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.55f, size.height * 0.15f)
            )
        }

        val previewShape = RoundedCornerShape(24.dp)
        val previewBaseColor = if (isLightPreview) Color(0xFFF1EFF3) else Color(settings.islandSurfaceColor)
        val previewAlpha = if (settings.islandLiquidGlass) {
            TrueLiquidGlassOptics.effectiveShellAlpha(
                userOpacity = settings.opacity,
                preset = activePreset,
                intensity = localIntensity,
                isLight = isLightPreview,
                expandedFraction = 0.75f
            )
        } else {
            settings.opacity
        }

        Row(
            modifier = Modifier
                .clip(previewShape)
                .background(previewBaseColor.copy(alpha = previewAlpha))
                .trueLiquidGlassOverlay(
                    enabled = settings.islandLiquidGlass,
                    preset = activePreset,
                    intensity = localIntensity,
                    isLight = isLightPreview,
                    cornerRadiusPx = { 24.dp.toPx() },
                    shapeProvider = { previewShape },
                    expandedFraction = { 0.85f }
                )
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFFA855F7))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.island_glass_preview_label),
                    color = if (isLightPreview) Color(0xFF0F172A) else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    text = stringResource(R.string.island_glass_preview_sub),
                    color = (if (isLightPreview) Color(0xFF334155) else Color(0xFFD5DAE0)).copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.island_liquid_glass_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HintText(stringResource(R.string.island_liquid_glass_desc))
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = settings.islandLiquidGlass,
            onCheckedChange = { checked -> scope.launch { repository.setIslandLiquidGlass(checked) } }
        )
    }

    AnimatedVisibility(visible = settings.islandLiquidGlass) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.island_glass_preset_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val presets = listOf(
                SmartIslandSettings.GLASS_STYLE_CLEAR to stringResource(R.string.island_glass_preset_clear),
                SmartIslandSettings.GLASS_STYLE_FROSTED to stringResource(R.string.island_glass_preset_frosted),
                SmartIslandSettings.GLASS_STYLE_PRISM to stringResource(R.string.island_glass_preset_prism)
            )
            SegmentedOptionBar(
                options = presets,
                selected = settings.islandGlassStyle,
                onSelect = { presetId -> scope.launch { repository.setIslandGlassStyle(presetId) } }
            )
            SliderSettingItem(
                label = stringResource(R.string.island_glass_intensity_label),
                value = localIntensity * 100f,
                range = (SmartIslandSettings.MIN_GLASS_INTENSITY * 100f)..(SmartIslandSettings.MAX_GLASS_INTENSITY * 100f),
                suffix = "%",
                step = 5f,
                onValueChange = {
                    localIntensity = (it / 100f).coerceIn(
                        SmartIslandSettings.MIN_GLASS_INTENSITY,
                        SmartIslandSettings.MAX_GLASS_INTENSITY
                    )
                },
                onValueChangeFinished = {
                    scope.launch { repository.setIslandGlassIntensity(localIntensity) }
                }
            )
        }
    }
}

@Composable
private fun ExpandedThemeBlock(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.expanded_theme_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        HintText(stringResource(R.string.expanded_theme_desc))
        ExpandedThemeSelector(
            selected = settings.expandedTheme,
            onSelected = { scope.launch { repository.setExpandedTheme(it) } }
        )
    }
}

@Composable
private fun ColumnScope.ExpandedBlurBlock(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope,
    blurState: MutableFloatState
) {
    var localBlurRadius by blurState
    // Background blur: Off or Card blur
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.toggle_expanded_blur_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        HintText(stringResource(R.string.toggle_expanded_blur_desc))
        ExpandedBlurModeSelector(
            selected = settings.expandedBlurMode,
            onSelected = { mode -> scope.launch { repository.setExpandedBlurMode(mode) } }
        )
    }
    AnimatedVisibility(visible = settings.expandedBlurMode != ExpandedBlurMode.Off) {
        SliderSettingItem(
            label = stringResource(R.string.slider_expanded_blur_radius),
            value = localBlurRadius,
            range = SmartIslandSettings.MIN_EXPANDED_BLUR..SmartIslandSettings.MAX_EXPANDED_BLUR,
            suffix = " dp",
            step = 2f,
            onValueChange = { localBlurRadius = it },
            onValueChangeFinished = { scope.launch { repository.setExpandedBlurRadius(localBlurRadius) } }
        )
    }
}

@Composable
private fun ColumnScope.MediaLookBlock(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope,
    opacityState: MutableFloatState,
    blurRadiusState: MutableFloatState
) {
    var localMediaOpacity by opacityState
    var localMediaBlurRadius by blurRadiusState
    // The media (music) card has its own blur and opacity
    Text(
        text = stringResource(R.string.media_look_title),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
    HintText(stringResource(R.string.media_look_desc))
    SliderSettingItem(
        label = stringResource(R.string.slider_media_opacity),
        value = localMediaOpacity * 100f,
        range = (SmartIslandSettings.MIN_OPACITY * 100f)..(SmartIslandSettings.MAX_OPACITY * 100f),
        suffix = "%",
        step = 5f,
        onValueChange = { localMediaOpacity = (it / 100f).coerceIn(SmartIslandSettings.MIN_OPACITY,
            SmartIslandSettings.MAX_OPACITY) },
        onValueChangeFinished = { scope.launch { repository.setMediaOpacity(localMediaOpacity) } }
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.toggle_media_blur_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = settings.mediaBlurEnabled,
            onCheckedChange = { checked -> scope.launch { repository.setMediaBlurEnabled(checked) } }
        )
    }
    AnimatedVisibility(visible = settings.mediaBlurEnabled) {
        SliderSettingItem(
            label = stringResource(R.string.slider_media_blur_radius),
            value = localMediaBlurRadius,
            range = SmartIslandSettings.MIN_EXPANDED_BLUR..SmartIslandSettings.MAX_EXPANDED_BLUR,
            suffix = " dp",
            step = 2f,
            onValueChange = { localMediaBlurRadius = it },
            onValueChangeFinished = { scope.launch { repository.setMediaBlurRadius(localMediaBlurRadius) } }
        )
    }
}

@Composable
private fun ColumnScope.GradientBlock(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    scope: CoroutineScope,
    strengthState: MutableFloatState,
    onPickColor: (String, Int, Long) -> Unit
) {
    var localGradientStrength by strengthState
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.toggle_expanded_gradient_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HintText(stringResource(R.string.toggle_expanded_gradient_desc))
        }
        Switch(
            checked = settings.expandedGradientEnabled,
            onCheckedChange = { checked -> scope.launch { repository.setExpandedGradientEnabled(checked) } }
        )
    }
    AnimatedVisibility(visible = settings.expandedGradientEnabled) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.color_expanded_gradient),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                ColorPresetRow(
                    selectedColor = settings.expandedGradientColor,
                    swatches = GRADIENT_PRESET_COLORS,
                    onColorSelected = { scope.launch { repository.setExpandedGradientColor(it) } },
                    onCustomClicked = { onPickColor("gradient", R.string.color_expanded_gradient,
                        settings.expandedGradientColor) }
                )
            }
            SliderSettingItem(
                label = stringResource(R.string.slider_expanded_gradient_strength),
                value = localGradientStrength * 100f,
                range = (SmartIslandSettings.MIN_GRADIENT_STRENGTH * 100f)..(SmartIslandSettings.MAX_GRADIENT_STRENGTH * 100f),
                suffix = "%",
                step = 5f,
                onValueChange = { localGradientStrength = (it / 100f) },
                onValueChangeFinished =
                    { scope.launch { repository.setExpandedGradientStrength(localGradientStrength) } }
            )
        }
    }
}

@Composable
private fun ExpandedThemeSelector(selected: String, onSelected: (String) -> Unit) {
    val options = listOf(
        SmartIslandSettings.EXPANDED_THEME_DARK to stringResource(R.string.expanded_theme_dark),
        SmartIslandSettings.EXPANDED_THEME_LIGHT to stringResource(R.string.expanded_theme_light),
        SmartIslandSettings.EXPANDED_THEME_SYSTEM to stringResource(R.string.expanded_theme_system)
    )
    SegmentedOptionBar(
        options = options,
        selected = selected,
        onSelect = onSelected
    )
}

@Composable
private fun ExpandedBlurModeSelector(selected: ExpandedBlurMode, onSelected: (ExpandedBlurMode) -> Unit) {
    val options = listOf(
        ExpandedBlurMode.Off to stringResource(R.string.blur_mode_off),
        ExpandedBlurMode.Card to stringResource(R.string.blur_mode_card)
    )
    SegmentedOptionBar(
        options = options,
        selected = selected,
        onSelect = onSelected
    )
}
