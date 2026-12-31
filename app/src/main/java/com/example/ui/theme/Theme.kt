package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeId(val storageKey: String) {
    PURE_WHITE("pure_white"),
    OBSIDIAN_DARK("obsidian_dark"),
    HALLOWEEN("halloween"),
    WINTER_SNOW("winter_snow"),
    CHRISTMAS("christmas"),
    MIDNIGHT_BLUE("midnight_blue"),
    ROYAL_PURPLE("royal_purple"),
    SUNSET_AMBER("sunset_amber"),
    EMERALD_FOREST("emerald_forest"),
    CHERRY_BLOSSOM("cherry_blossom"),
    CYBERPUNK_NEON("cyberpunk_neon"),
    ARCTIC_FROST("arctic_frost");

    companion object {
        fun fromKey(key: String?, fallbackDark: Boolean = false): AppThemeId {
            return entries.firstOrNull { it.storageKey == key }
                ?: if (fallbackDark) OBSIDIAN_DARK else PURE_WHITE
        }
    }
}

enum class AtmosphereStyle {
    NONE,
    SNOW,
    CHRISTMAS,
    HALLOWEEN,
    AURORA,
    EMBERS,
    SAKURA
}

@Immutable
data class AppThemeSpec(
    val id: AppThemeId,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    val atmosphere: AtmosphereStyle,
    val colorScheme: ColorScheme,
    val bgGradientTop: Color,
    val bgGradientBottom: Color,
    val accentGlow: Color,
    val secondaryGlow: Color,
    val previewSwatches: List<Color>,
    val tag: String
)

@Immutable
data class AppThemeExtra(
    val spec: AppThemeSpec,
    val liquidGlassEnabled: Boolean,
    val ultraLiteMode: Boolean,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val bgGradientTop: Color,
    val bgGradientBottom: Color,
    val accentGlow: Color,
    val secondaryGlow: Color,
    val dangerColor: Color,
    val successColor: Color,
    val warningColor: Color
)

object AppThemeCatalog {
    val all: List<AppThemeSpec> = listOf(
        AppThemeSpec(
            id = AppThemeId.PURE_WHITE,
            title = "Pure White",
            subtitle = "Crisp daylight studio",
            isDark = false,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = lightColorScheme(
                primary = PlusBlue,
                onPrimary = PureWhite,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = PlusBlueDark,
                secondary = CyanAccent,
                onSecondary = PureWhite,
                tertiary = EmeraldAccent,
                onTertiary = PureWhite,
                background = PureWhite,
                onBackground = SlateInk,
                surface = PureWhite,
                onSurface = SlateInk,
                surfaceVariant = SoftSnow,
                onSurfaceVariant = SlateMuted,
                outline = LightBorder
            ),
            bgGradientTop = Color(0xFFF3F7FF),
            bgGradientBottom = PureWhite,
            accentGlow = PlusBlue.copy(alpha = 0.20f),
            secondaryGlow = CyanAccent.copy(alpha = 0.16f),
            previewSwatches = listOf(PureWhite, PlusBlue, CyanAccent),
            tag = "Classic"
        ),
        AppThemeSpec(
            id = AppThemeId.OBSIDIAN_DARK,
            title = "Obsidian Dark",
            subtitle = "Sleek midnight OLED",
            isDark = true,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = darkColorScheme(
                primary = PlusBlueLight,
                onPrimary = ObsidianBg,
                primaryContainer = Color(0xFF1E3A8A),
                onPrimaryContainer = SnowText,
                secondary = CyanAccent,
                onSecondary = ObsidianBg,
                tertiary = EmeraldAccent,
                onTertiary = ObsidianBg,
                background = ObsidianBg,
                onBackground = SnowText,
                surface = ObsidianSurface,
                onSurface = SnowText,
                surfaceVariant = ObsidianCard,
                onSurfaceVariant = MutedGray,
                outline = ObsidianBorder
            ),
            bgGradientTop = Color(0xFF0E172B),
            bgGradientBottom = ObsidianBg,
            accentGlow = PlusBlueLight.copy(alpha = 0.22f),
            secondaryGlow = CyanAccent.copy(alpha = 0.16f),
            previewSwatches = listOf(ObsidianBg, PlusBlueLight, CyanAccent),
            tag = "Night"
        ),
        AppThemeSpec(
            id = AppThemeId.HALLOWEEN,
            title = "Halloween",
            subtitle = "Pumpkin glow & bats",
            isDark = true,
            atmosphere = AtmosphereStyle.HALLOWEEN,
            colorScheme = darkColorScheme(
                primary = HalloweenOrange,
                onPrimary = Color(0xFF1A0A00),
                primaryContainer = Color(0xFF4A1D00),
                onPrimaryContainer = HalloweenText,
                secondary = HalloweenPurple,
                onSecondary = Color(0xFF140524),
                tertiary = Color(0xFFFACC15),
                onTertiary = Color(0xFF1F1600),
                background = HalloweenBg,
                onBackground = HalloweenText,
                surface = HalloweenSurface,
                onSurface = HalloweenText,
                surfaceVariant = HalloweenCard,
                onSurfaceVariant = HalloweenMuted,
                outline = HalloweenBorder
            ),
            bgGradientTop = Color(0xFF1C0E2E),
            bgGradientBottom = Color(0xFF0A0510),
            accentGlow = HalloweenOrange.copy(alpha = 0.28f),
            secondaryGlow = HalloweenPurple.copy(alpha = 0.26f),
            previewSwatches = listOf(HalloweenBg, HalloweenOrange, HalloweenPurple),
            tag = "Seasonal"
        ),
        AppThemeSpec(
            id = AppThemeId.WINTER_SNOW,
            title = "Winter Snow",
            subtitle = "Frosty sky & snowfall",
            isDark = true,
            atmosphere = AtmosphereStyle.SNOW,
            colorScheme = darkColorScheme(
                primary = WinterIce,
                onPrimary = Color(0xFF031726),
                primaryContainer = Color(0xFF0C4A6E),
                onPrimaryContainer = WinterText,
                secondary = WinterFrost,
                onSecondary = Color(0xFF072136),
                tertiary = Color(0xFF67E8F9),
                onTertiary = Color(0xFF04222B),
                background = WinterBg,
                onBackground = WinterText,
                surface = WinterSurface,
                onSurface = WinterText,
                surfaceVariant = WinterCard,
                onSurfaceVariant = WinterMuted,
                outline = WinterBorder
            ),
            bgGradientTop = Color(0xFF1A365A),
            bgGradientBottom = WinterBg,
            accentGlow = WinterIce.copy(alpha = 0.28f),
            secondaryGlow = WinterFrost.copy(alpha = 0.22f),
            previewSwatches = listOf(WinterBg, WinterIce, WinterFrost),
            tag = "Animated"
        ),
        AppThemeSpec(
            id = AppThemeId.CHRISTMAS,
            title = "Christmas",
            subtitle = "Pine, ruby & fairy lights",
            isDark = true,
            atmosphere = AtmosphereStyle.CHRISTMAS,
            colorScheme = darkColorScheme(
                primary = ChristmasRed,
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFF5C1515),
                onPrimaryContainer = ChristmasText,
                secondary = ChristmasGold,
                onSecondary = Color(0xFF231600),
                tertiary = ChristmasGreen,
                onTertiary = Color(0xFF042117),
                background = ChristmasBg,
                onBackground = ChristmasText,
                surface = ChristmasSurface,
                onSurface = ChristmasText,
                surfaceVariant = ChristmasCard,
                onSurfaceVariant = ChristmasMuted,
                outline = ChristmasBorder
            ),
            bgGradientTop = Color(0xFF123B2D),
            bgGradientBottom = ChristmasBg,
            accentGlow = ChristmasRed.copy(alpha = 0.24f),
            secondaryGlow = ChristmasGold.copy(alpha = 0.24f),
            previewSwatches = listOf(ChristmasBg, ChristmasRed, ChristmasGold),
            tag = "Festive"
        ),
        AppThemeSpec(
            id = AppThemeId.MIDNIGHT_BLUE,
            title = "Midnight Blue",
            subtitle = "Deep ocean neon",
            isDark = true,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = darkColorScheme(
                primary = MidnightCyan,
                onPrimary = Color(0xFF031820),
                primaryContainer = Color(0xFF164E63),
                onPrimaryContainer = MidnightText,
                secondary = MidnightIndigo,
                onSecondary = PureWhite,
                tertiary = Color(0xFF38BDF8),
                onTertiary = Color(0xFF031826),
                background = MidnightBg,
                onBackground = MidnightText,
                surface = MidnightSurface,
                onSurface = MidnightText,
                surfaceVariant = MidnightCard,
                onSurfaceVariant = MidnightMuted,
                outline = MidnightBorder
            ),
            bgGradientTop = Color(0xFF0D2047),
            bgGradientBottom = MidnightBg,
            accentGlow = MidnightCyan.copy(alpha = 0.24f),
            secondaryGlow = MidnightIndigo.copy(alpha = 0.24f),
            previewSwatches = listOf(MidnightBg, MidnightCyan, MidnightIndigo),
            tag = "Glass"
        ),
        AppThemeSpec(
            id = AppThemeId.ROYAL_PURPLE,
            title = "Royal Purple",
            subtitle = "Velvet orchid haze",
            isDark = true,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = darkColorScheme(
                primary = RoyalViolet,
                onPrimary = Color(0xFF1E0838),
                primaryContainer = Color(0xFF4C1D95),
                onPrimaryContainer = RoyalText,
                secondary = RoyalMagenta,
                onSecondary = Color(0xFF28062E),
                tertiary = Color(0xFF818CF8),
                onTertiary = PureWhite,
                background = RoyalBg,
                onBackground = RoyalText,
                surface = RoyalSurface,
                onSurface = RoyalText,
                surfaceVariant = RoyalCard,
                onSurfaceVariant = RoyalMuted,
                outline = RoyalBorder
            ),
            bgGradientTop = Color(0xFF29114D),
            bgGradientBottom = RoyalBg,
            accentGlow = RoyalViolet.copy(alpha = 0.26f),
            secondaryGlow = RoyalMagenta.copy(alpha = 0.22f),
            previewSwatches = listOf(RoyalBg, RoyalViolet, RoyalMagenta),
            tag = "Velvet"
        ),
        AppThemeSpec(
            id = AppThemeId.SUNSET_AMBER,
            title = "Sunset Amber",
            subtitle = "Warm coral embers",
            isDark = true,
            atmosphere = AtmosphereStyle.EMBERS,
            colorScheme = darkColorScheme(
                primary = SunsetAmber,
                onPrimary = Color(0xFF241200),
                primaryContainer = Color(0xFF6B3200),
                onPrimaryContainer = SunsetText,
                secondary = SunsetCoral,
                onSecondary = Color(0xFF2B0710),
                tertiary = Color(0xFFFDE047),
                onTertiary = Color(0xFF231C00),
                background = SunsetBg,
                onBackground = SunsetText,
                surface = SunsetSurface,
                onSurface = SunsetText,
                surfaceVariant = SunsetCard,
                onSurfaceVariant = SunsetMuted,
                outline = SunsetBorder
            ),
            bgGradientTop = Color(0xFF331811),
            bgGradientBottom = SunsetBg,
            accentGlow = SunsetAmber.copy(alpha = 0.26f),
            secondaryGlow = SunsetCoral.copy(alpha = 0.22f),
            previewSwatches = listOf(SunsetBg, SunsetAmber, SunsetCoral),
            tag = "Warm"
        ),
        AppThemeSpec(
            id = AppThemeId.EMERALD_FOREST,
            title = "Emerald Forest",
            subtitle = "Deep jade & mint gold",
            isDark = true,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = darkColorScheme(
                primary = ForestMint,
                onPrimary = Color(0xFF032117),
                primaryContainer = Color(0xFF0D4A36),
                onPrimaryContainer = ForestText,
                secondary = ForestGold,
                onSecondary = Color(0xFF231800),
                tertiary = Color(0xFF6EE7B7),
                onTertiary = Color(0xFF032117),
                background = ForestBg,
                onBackground = ForestText,
                surface = ForestSurface,
                onSurface = ForestText,
                surfaceVariant = ForestCard,
                onSurfaceVariant = ForestMuted,
                outline = ForestBorder
            ),
            bgGradientTop = Color(0xFF0C3126),
            bgGradientBottom = ForestBg,
            accentGlow = ForestMint.copy(alpha = 0.24f),
            secondaryGlow = ForestGold.copy(alpha = 0.18f),
            previewSwatches = listOf(ForestBg, ForestMint, ForestGold),
            tag = "Nature"
        ),
        AppThemeSpec(
            id = AppThemeId.CHERRY_BLOSSOM,
            title = "Cherry Blossom",
            subtitle = "Sakura petals & velvet",
            isDark = true,
            atmosphere = AtmosphereStyle.SAKURA,
            colorScheme = darkColorScheme(
                primary = SakuraPink,
                onPrimary = Color(0xFF2E071B),
                primaryContainer = Color(0xFF5E1D3F),
                onPrimaryContainer = SakuraText,
                secondary = SakuraPeach,
                onSecondary = Color(0xFF2D120C),
                tertiary = Color(0xFFFDA4AF),
                onTertiary = Color(0xFF2E071B),
                background = SakuraBg,
                onBackground = SakuraText,
                surface = SakuraSurface,
                onSurface = SakuraText,
                surfaceVariant = SakuraCard,
                onSurfaceVariant = SakuraMuted,
                outline = SakuraBorder
            ),
            bgGradientTop = Color(0xFF331124),
            bgGradientBottom = SakuraBg,
            accentGlow = SakuraPink.copy(alpha = 0.26f),
            secondaryGlow = SakuraPeach.copy(alpha = 0.20f),
            previewSwatches = listOf(SakuraBg, SakuraPink, SakuraPeach),
            tag = "Animated"
        ),
        AppThemeSpec(
            id = AppThemeId.CYBERPUNK_NEON,
            title = "Cyberpunk Neon",
            subtitle = "Electric yellow & magenta",
            isDark = true,
            atmosphere = AtmosphereStyle.AURORA,
            colorScheme = darkColorScheme(
                primary = CyberYellow,
                onPrimary = Color(0xFF1A1700),
                primaryContainer = Color(0xFF423B00),
                onPrimaryContainer = CyberText,
                secondary = CyberMagenta,
                onSecondary = Color(0xFF2B0014),
                tertiary = CyberCyan,
                onTertiary = Color(0xFF002024),
                background = CyberBg,
                onBackground = CyberText,
                surface = CyberSurface,
                onSurface = CyberText,
                surfaceVariant = CyberCard,
                onSurfaceVariant = CyberMuted,
                outline = CyberBorder
            ),
            bgGradientTop = Color(0xFF1F0C3B),
            bgGradientBottom = CyberBg,
            accentGlow = CyberMagenta.copy(alpha = 0.26f),
            secondaryGlow = CyberCyan.copy(alpha = 0.22f),
            previewSwatches = listOf(CyberBg, CyberYellow, CyberMagenta),
            tag = "Neon"
        ),
        AppThemeSpec(
            id = AppThemeId.ARCTIC_FROST,
            title = "Arctic Frost",
            subtitle = "Icy daylight glacier",
            isDark = false,
            atmosphere = AtmosphereStyle.SNOW,
            colorScheme = lightColorScheme(
                primary = ArcticBlue,
                onPrimary = PureWhite,
                primaryContainer = Color(0xFFBAE6FD),
                onPrimaryContainer = ArcticInk,
                secondary = ArcticTeal,
                onSecondary = PureWhite,
                tertiary = Color(0xFF38BDF8),
                onTertiary = ArcticInk,
                background = ArcticBg,
                onBackground = ArcticInk,
                surface = ArcticSurface,
                onSurface = ArcticInk,
                surfaceVariant = ArcticCard,
                onSurfaceVariant = ArcticMuted,
                outline = ArcticBorder
            ),
            bgGradientTop = Color(0xFFD9EEFF),
            bgGradientBottom = ArcticBg,
            accentGlow = ArcticBlue.copy(alpha = 0.20f),
            secondaryGlow = ArcticTeal.copy(alpha = 0.16f),
            previewSwatches = listOf(ArcticBg, ArcticBlue, ArcticTeal),
            tag = "Light"
        )
    )

    fun specFor(id: AppThemeId): AppThemeSpec {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}

val LocalAppThemeExtra = staticCompositionLocalOf {
    val defaultSpec = AppThemeCatalog.specFor(AppThemeId.PURE_WHITE)
    AppThemeExtra(
        spec = defaultSpec,
        liquidGlassEnabled = true,
        ultraLiteMode = false,
        glassSurface = Color.White.copy(alpha = 0.72f),
        glassSurfaceStrong = Color.White.copy(alpha = 0.88f),
        glassBorderTop = Color.White.copy(alpha = 0.90f),
        glassBorderBottom = PlusBlue.copy(alpha = 0.14f),
        bgGradientTop = defaultSpec.bgGradientTop,
        bgGradientBottom = defaultSpec.bgGradientBottom,
        accentGlow = defaultSpec.accentGlow,
        secondaryGlow = defaultSpec.secondaryGlow,
        dangerColor = RoseAccent,
        successColor = EmeraldAccent,
        warningColor = AmberAccent
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    themeId: AppThemeId = AppThemeId.PURE_WHITE,
    liquidGlassEnabled: Boolean = true,
    ultraLiteMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val spec = AppThemeCatalog.specFor(themeId)
    val target = spec.colorScheme
    val animSpec = tween<Color>(durationMillis = if (ultraLiteMode) 120 else 320, easing = FastOutSlowInEasing)

    val primary by animateColorAsState(target.primary, animSpec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, animSpec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, animSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, animSpec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, animSpec, label = "secondary")
    val onSecondary by animateColorAsState(target.onSecondary, animSpec, label = "onSecondary")
    val tertiary by animateColorAsState(target.tertiary, animSpec, label = "tertiary")
    val background by animateColorAsState(target.background, animSpec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, animSpec, label = "onBackground")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, animSpec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, animSpec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, animSpec, label = "onSurfaceVariant")
    val outline by animateColorAsState(target.outline, animSpec, label = "outline")

    val bgTop by animateColorAsState(spec.bgGradientTop, animSpec, label = "bgTop")
    val bgBottom by animateColorAsState(spec.bgGradientBottom, animSpec, label = "bgBottom")
    val accentGlow by animateColorAsState(spec.accentGlow, animSpec, label = "accentGlow")
    val secondaryGlow by animateColorAsState(spec.secondaryGlow, animSpec, label = "secondaryGlow")

    val animatedColors = if (spec.isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            tertiary = tertiary,
            onTertiary = target.onTertiary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            tertiary = tertiary,
            onTertiary = target.onTertiary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    }

    val targetGlassSurface = if (liquidGlassEnabled) {
        if (spec.isDark) surface.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.68f)
    } else {
        surface
    }
    val targetGlassSurfaceStrong = if (liquidGlassEnabled) {
        if (spec.isDark) surface.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.86f)
    } else {
        surface
    }
    val targetGlassBorderTop = if (liquidGlassEnabled) {
        if (spec.isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.92f)
    } else {
        outline.copy(alpha = 0.6f)
    }
    val targetGlassBorderBottom = if (liquidGlassEnabled) {
        if (spec.isDark) primary.copy(alpha = 0.24f) else primary.copy(alpha = 0.16f)
    } else {
        outline.copy(alpha = 0.4f)
    }

    val glassSurface by animateColorAsState(targetGlassSurface, animSpec, label = "glassSurface")
    val glassSurfaceStrong by animateColorAsState(targetGlassSurfaceStrong, animSpec, label = "glassSurfaceStrong")
    val glassBorderTop by animateColorAsState(targetGlassBorderTop, animSpec, label = "glassBorderTop")
    val glassBorderBottom by animateColorAsState(targetGlassBorderBottom, animSpec, label = "glassBorderBottom")

    val extra = AppThemeExtra(
        spec = spec,
        liquidGlassEnabled = liquidGlassEnabled,
        ultraLiteMode = ultraLiteMode,
        glassSurface = glassSurface,
        glassSurfaceStrong = glassSurfaceStrong,
        glassBorderTop = glassBorderTop,
        glassBorderBottom = glassBorderBottom,
        bgGradientTop = bgTop,
        bgGradientBottom = bgBottom,
        accentGlow = accentGlow,
        secondaryGlow = secondaryGlow,
        dangerColor = RoseAccent,
        successColor = EmeraldAccent,
        warningColor = AmberAccent
    )

    CompositionLocalProvider(LocalAppThemeExtra provides extra) {
        MaterialTheme(
            colorScheme = animatedColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
