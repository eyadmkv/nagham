package com.eyadmkv.nagham.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eyadmkv.nagham.R

/**
 * Cairo is the app's face (DESIGN.md §4). One variable file covers every weight, so the
 * scale is expressed in weights rather than families. Times and counts carry tabular
 * figures so a running clock does not jitter.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun cairoFont(weight: FontWeight) = Font(
    R.font.cairo,
    weight,
    variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
        androidx.compose.ui.text.font.FontVariation.weight(weight.weight),
    ),
)

val CairoFamily = FontFamily(
    cairoFont(FontWeight.Normal),
    cairoFont(FontWeight.Medium),
    cairoFont(FontWeight.SemiBold),
    cairoFont(FontWeight.Bold),
)

private fun cairo(
    size: Float,
    weight: FontWeight,
    lineHeight: Float,
    tracking: Float = 0f,
    tabular: Boolean = false,
) = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = if (tabular) "tnum" else null,
    // Every string is laid out in its own direction, not the layout's. The app is RTL in Arabic,
    // and a paragraph that takes its direction from the layout moves a Latin title's punctuation
    // to the other edge ("Oh yeah?" drew as "?Oh yeah") and puts a line's leading number at the
    // wrong end. Content resolves the direction from the first strong character and falls back to
    // the layout direction when the string has none, which is what a duration or a bare count is.
    // Stated here rather than at each call site, so a screen nobody has rendered yet gets it too.
    textDirection = TextDirection.Content,
)

/** The screen-specific sizes in DESIGN.md §4 and §17, named by where they are used. */
object NaghamType {
    /** One title per screen, leading-aligned, 34dp at rest (DESIGN §17). */
    val screenTitle = cairo(34f, FontWeight.Bold, 36.7f, 0.34f)
    val screenTitleCollapsed = cairo(20f, FontWeight.Bold, 24f)
    val display = cairo(36f, FontWeight.Bold, 44f, 0.36f)
    val headline = cairo(24f, FontWeight.Bold, 32f)
    val sheetTitle = cairo(18f, FontWeight.Bold, 24f)

    val sectionHead = cairo(17f, FontWeight.Bold, 22f)
    val sectionAction = cairo(12f, FontWeight.Normal, 16f)
    val groupLabel = cairo(12f, FontWeight.SemiBold, 16f, 0.2f)

    val summary = cairo(12.5f, FontWeight.Normal, 17f)
    val cardLabel = cairo(10.5f, FontWeight.Bold, 14f, 0.7f)
    val editorialTitle = cairo(23f, FontWeight.Bold, 26.5f)
    val editorialSub = cairo(12.5f, FontWeight.Normal, 17f)

    val rowTitle = cairo(15f, FontWeight.SemiBold, 20f)
    val rowSub = cairo(12f, FontWeight.Normal, 16f)
    val listTitle = cairo(15f, FontWeight.SemiBold, 20f)
    val listSub = cairo(12f, FontWeight.Normal, 16f)
    val folderTitle = cairo(16f, FontWeight.Bold, 20f)
    val duration = cairo(11.5f, FontWeight.Normal, 15f, tabular = true)
    val counter = cairo(12f, FontWeight.Medium, 16f, tabular = true)

    val capsuleTitle = cairo(13f, FontWeight.SemiBold, 17f)
    val capsuleArtist = cairo(11f, FontWeight.Normal, 15f)
    val capsuleTitleCompact = cairo(12.5f, FontWeight.SemiBold, 16f)
    val capsuleArtistCompact = cairo(10.5f, FontWeight.Normal, 14f)

    val body = cairo(14f, FontWeight.Normal, 20f)
    val bodyLarge = cairo(16f, FontWeight.Normal, 24f)
    val bodySmall = cairo(12f, FontWeight.Normal, 16f)
    val label = cairo(14f, FontWeight.Medium, 20f)
    val buttonLabel = cairo(14f, FontWeight.SemiBold, 20f)
    val chipLabel = cairo(13f, FontWeight.Medium, 18f)
    val navLabel = cairo(11f, FontWeight.Medium, 15f)
    val overline = cairo(11f, FontWeight.Medium, 16f, 1.4f)
    val aboutTitle = cairo(17f, FontWeight.SemiBold, 22f)
    val breadcrumb = cairo(11.5f, FontWeight.Normal, 16f)
    val scanTitle = cairo(13f, FontWeight.SemiBold, 18f)
    val folderName = cairo(14f, FontWeight.SemiBold, 19f)
    val playerTitle = cairo(24f, FontWeight.Bold, 29f)
    /** Album header title: 22/700 centred (docs/screens/03-album.md). */
    val albumTitle = cairo(22f, FontWeight.Bold, 28f)
    /** The album page's title over the big cover: 26/700 centred, the YouTube Music reference. */
    val albumHeroTitle = cairo(26f, FontWeight.Bold, 32f, 0.26f)
    /** The artist under it: 15/400, one step under the title rather than list-sized. */
    val albumArtistLine = cairo(15f, FontWeight.Normal, 21f)
    /** Year · tracks · length · source: 12/400, quieter than the artist. */
    val albumMetaLine = cairo(12f, FontWeight.Normal, 16f)
    /** Collection header over a sleeve (playlist, folder): 22dp bold, as the mockups set it. */
    val collectionTitle = cairo(22f, FontWeight.Bold, 26f)
    val playerSub = cairo(12.5f, FontWeight.Normal, 17f)
    val seekTime = cairo(11f, FontWeight.Medium, 15f, tabular = true)
    val footLabel = cairo(10.5f, FontWeight.SemiBold, 15f, 0.2f)
    val playerArtist = cairo(13f, FontWeight.Normal, 18f)
    val searchQuery = cairo(14.5f, FontWeight.SemiBold, 20f)
    val searchCancel = cairo(13f, FontWeight.SemiBold, 18f)
    val cardTitle = cairo(12.5f, FontWeight.SemiBold, 17f)
    val cardArtist = cairo(10.5f, FontWeight.Normal, 14f)
    val settingsRow = cairo(14.5f, FontWeight.Normal, 20f)
    val settingsValue = cairo(13.5f, FontWeight.Normal, 18f, tabular = true)

    // ---- search (DESIGN.md §8, the row and field metrics taken from the reference build) ----

    /** The field's own text and its hint: 15, one step above body so a query reads as typed. */
    val searchFieldText = cairo(15f, FontWeight.Medium, 22f)

    /** "آخر ما بحثت عنه": the page's one big line, 28 as the reference sets it. */
    val searchRecentHead = cairo(28f, FontWeight.Bold, 36f)

    /** The Clear action beside it: 16/600, the size the reference gives it. */
    val searchClear = cairo(16f, FontWeight.SemiBold, 24f)

    /** A search row's title: 16/600, one step above the library's 15 because the row is taller. */
    val searchRowTitle = cairo(16f, FontWeight.SemiBold, 24f)

    /** Its second line: 14, the artist or the thing's own subtitle. */
    val searchRowSub = cairo(14f, FontWeight.Normal, 20f)

    /** A result group's head (أغانٍ، ألبومات…): 14/600. */
    val searchSectionHead = cairo(14f, FontWeight.SemiBold, 20f)

    /** The segmented control's labels: 12/500, which is what fits five Arabic words in a row. */
    val segmentLabel = cairo(12f, FontWeight.Medium, 16f)
}

val NaghamTypography = Typography(
    displayLarge = NaghamType.display,
    displayMedium = NaghamType.screenTitle,
    displaySmall = NaghamType.headline,
    headlineLarge = NaghamType.headline,
    headlineMedium = NaghamType.sheetTitle,
    headlineSmall = NaghamType.sectionHead,
    titleLarge = NaghamType.sectionHead,
    titleMedium = NaghamType.rowTitle,
    titleSmall = NaghamType.listTitle,
    bodyLarge = NaghamType.bodyLarge,
    bodyMedium = NaghamType.body,
    bodySmall = NaghamType.bodySmall,
    labelLarge = NaghamType.label,
    labelMedium = NaghamType.counter,
    labelSmall = NaghamType.overline,
)
