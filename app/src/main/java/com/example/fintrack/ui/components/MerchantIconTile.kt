package com.example.fintrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.theme.FinTrackTheme
import kotlin.math.abs

@Immutable
private sealed interface MerchantBadgeSpec {
    data object Figma : MerchantBadgeSpec
    data object TransitLoop : MerchantBadgeSpec
    data object Spotify : MerchantBadgeSpec
    data object YouTube : MerchantBadgeSpec
    data object Target : MerchantBadgeSpec
    data class Payroll(val initials: String) : MerchantBadgeSpec
    data class TextTile(
        val text: String,
        val bgColor: Color,
        val bgEndColor: Color? = null,
        val fgColor: Color = Color.White,
        val isLightBg: Boolean = false,
        val fontSizeSp: Float = 15f,
        val fontWeight: FontWeight = FontWeight.ExtraBold,
        val letterSpacingSp: Float = -0.3f,
        val fontFamily: FontFamily = FontFamily.SansSerif
    ) : MerchantBadgeSpec

    data class CircleTile(
        val outerColor: Color,
        val circleColor: Color,
        val text: String,
        val textColor: Color = Color.White,
        val isLightOuter: Boolean = true,
        val fontSizeSp: Float = 12f
    ) : MerchantBadgeSpec

    data class VectorTile(
        val icon: ImageVector,
        val bgColor: Color,
        val bgEndColor: Color? = null,
        val fgColor: Color = Color.White,
        val isLightBg: Boolean = false
    ) : MerchantBadgeSpec
}

private data class BrandMatcher(
    val keywords: List<String>,
    val spec: MerchantBadgeSpec
)

/**
 * Offline curated merchant/service badge registry.
 * Zero network calls, zero third-party SDKs — crisp at every DPI in both light & dark modes.
 * Unmatched merchants automatically fall back to a deterministic colored monogram tile
 * or a category icon tile.
 */
private object MerchantBadgeRegistry {
    private val matchers: List<BrandMatcher> = listOf(
        // Design, Dev & Productivity
        BrandMatcher(listOf("figma"), MerchantBadgeSpec.Figma),
        BrandMatcher(listOf("github"), MerchantBadgeSpec.TextTile("GH", Color(0xFF181717), fontSizeSp = 14f)),
        BrandMatcher(listOf("notion"), MerchantBadgeSpec.TextTile("N", Color.White, fgColor = Color(0xFF111111), isLightBg = true, fontSizeSp = 18f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("linear"), MerchantBadgeSpec.TextTile("LN", Color(0xFF5E6AD2), Color(0xFF3F48B8), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("slack"), MerchantBadgeSpec.TextTile("sl", Color(0xFF4A154B), Color(0xFF611F69), fontSizeSp = 16f)),
        BrandMatcher(listOf("openai", "chatgpt"), MerchantBadgeSpec.VectorTile(Icons.Rounded.AutoAwesome, Color(0xFF10A37F), Color(0xFF0D8A6B))),
        BrandMatcher(listOf("claude", "anthropic"), MerchantBadgeSpec.TextTile("C", Color(0xFFD97757), fontSizeSp = 18f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("adobe", "creative cloud", "photoshop", "lightroom"), MerchantBadgeSpec.TextTile("A", Color(0xFFFF0000), Color(0xFFD60000), fontSizeSp = 18f)),
        BrandMatcher(listOf("canva"), MerchantBadgeSpec.TextTile("Ca", Color(0xFF00C4CC), Color(0xFF7D2AE8), fontSizeSp = 14.5f)),
        BrandMatcher(listOf("1password"), MerchantBadgeSpec.TextTile("1P", Color(0xFF0094F5), Color(0xFF0067C5), fontSizeSp = 14f)),
        BrandMatcher(listOf("dropbox"), MerchantBadgeSpec.TextTile("Db", Color(0xFF0061FF), fontSizeSp = 14.5f)),
        BrandMatcher(listOf("zoom"), MerchantBadgeSpec.TextTile("Zm", Color(0xFF2D8CFF), fontSizeSp = 14f)),
        BrandMatcher(listOf("vercel"), MerchantBadgeSpec.TextTile("▲", Color(0xFF0A0A0A), fontSizeSp = 17f)),
        BrandMatcher(listOf("aws", "amazon web"), MerchantBadgeSpec.TextTile("aws", Color(0xFF232F3E), fgColor = Color(0xFFFF9900), fontSizeSp = 12f)),
        BrandMatcher(listOf("cloudflare"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Cloud, Color(0xFFF38020), Color(0xFFFAAD3F))),
        BrandMatcher(listOf("microsoft", "office 365", "onedrive"), MerchantBadgeSpec.TextTile("MS", Color(0xFF0078D4), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("google one", "google drive", "google workspace", "google cloud"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Cloud, Color(0xFF4285F4), Color(0xFF34A853))),
        BrandMatcher(listOf("play store", "google play"), MerchantBadgeSpec.VectorTile(Icons.Rounded.PlayArrow, Color(0xFF01875F), Color(0xFF34A853))),
        BrandMatcher(listOf("icloud"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Cloud, Color(0xFF3B82F6), Color(0xFF60A5FA))),
        BrandMatcher(listOf("cursor", "copilot", "jetbrains"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Code, Color(0xFF1F2937), Color(0xFF374151))),

        // Streaming & Entertainment
        BrandMatcher(listOf("netflix"), MerchantBadgeSpec.TextTile("N", Color(0xFF141414), fgColor = Color(0xFFE50914), fontSizeSp = 21f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("spotify"), MerchantBadgeSpec.Spotify),
        BrandMatcher(listOf("youtube"), MerchantBadgeSpec.YouTube),
        BrandMatcher(listOf("disney"), MerchantBadgeSpec.TextTile("D+", Color(0xFF0C226B), Color(0xFF1A46A8), fontSizeSp = 15f)),
        BrandMatcher(listOf("prime video", "amazon prime"), MerchantBadgeSpec.TextTile("P", Color(0xFF00A8E1), Color(0xFF0073A8), fontSizeSp = 18f)),
        BrandMatcher(listOf("hbo", "max "), MerchantBadgeSpec.TextTile("max", Color(0xFF002BE7), Color(0xFF170B6B), fontSizeSp = 11.5f)),
        BrandMatcher(listOf("hulu"), MerchantBadgeSpec.TextTile("hulu", Color(0xFF1CE783), fgColor = Color(0xFF0B0C0F), fontSizeSp = 11f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("apple music", "apple tv", "apple one"), MerchantBadgeSpec.VectorTile(Icons.Outlined.MusicNote, Color(0xFFFC3C44), Color(0xFFD62231))),
        BrandMatcher(listOf("twitch"), MerchantBadgeSpec.TextTile("Tw", Color(0xFF9146FF), fontSizeSp = 14f)),
        BrandMatcher(listOf("crunchyroll"), MerchantBadgeSpec.TextTile("CR", Color(0xFFF47521), fontSizeSp = 14f)),
        BrandMatcher(listOf("audible"), MerchantBadgeSpec.TextTile("Au", Color(0xFFF8991D), fontSizeSp = 14f)),
        BrandMatcher(listOf("kindle"), MerchantBadgeSpec.TextTile("K", Color(0xFF232F3E), fgColor = Color(0xFF60A5FA), fontSizeSp = 18f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("medium"), MerchantBadgeSpec.TextTile("M", Color(0xFF111111), fontSizeSp = 19f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("substack"), MerchantBadgeSpec.TextTile("S", Color(0xFFFF6719), fontSizeSp = 18f)),
        BrandMatcher(listOf("playstation", "psn"), MerchantBadgeSpec.VectorTile(Icons.Outlined.SportsEsports, Color(0xFF003791), Color(0xFF0070D1))),
        BrandMatcher(listOf("xbox"), MerchantBadgeSpec.VectorTile(Icons.Outlined.SportsEsports, Color(0xFF107C10))),
        BrandMatcher(listOf("steam"), MerchantBadgeSpec.VectorTile(Icons.Outlined.SportsEsports, Color(0xFF171A21), Color(0xFF2A475E))),

        // Coffee, Dining & Delivery
        BrandMatcher(listOf("blue bottle", "coffee chain"), MerchantBadgeSpec.TextTile("BB", Color.White, fgColor = Color(0xFF009CDE), isLightBg = true, fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("starbucks"), MerchantBadgeSpec.CircleTile(Color.White, Color(0xFF00704A), "SB", Color.White, fontSizeSp = 11f)),
        BrandMatcher(listOf("sweetgreen"), MerchantBadgeSpec.TextTile("sg", Color(0xFF003B2F), fgColor = Color(0xFFC4E86B), fontSizeSp = 16.5f, fontWeight = FontWeight.Bold, letterSpacingSp = -0.5f)),
        BrandMatcher(listOf("dunkin"), MerchantBadgeSpec.TextTile("DD", Color(0xFFFF671F), fgColor = Color.White, fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("chipotle"), MerchantBadgeSpec.CircleTile(Color.White, Color(0xFF451400), "CH", Color.White, fontSizeSp = 10.5f)),
        BrandMatcher(listOf("mcdonald"), MerchantBadgeSpec.TextTile("M", Color(0xFFDA291C), fgColor = Color(0xFFFFC72C), fontSizeSp = 20f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("doordash"), MerchantBadgeSpec.TextTile("DD", Color(0xFFFF3008), fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("uber eats", "ubereats"), MerchantBadgeSpec.TextTile("UE", Color(0xFF06C167), fgColor = Color(0xFF111111), fontSizeSp = 13.5f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("zomato"), MerchantBadgeSpec.TextTile("z", Color(0xFFE23744), fontSizeSp = 20f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("swiggy"), MerchantBadgeSpec.TextTile("Sw", Color(0xFFFC8019), fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("domino"), MerchantBadgeSpec.TextTile("Dm", Color(0xFF006491), Color(0xFFE31837), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("coffee", "cafe", "espresso", "roast", "bakery"), MerchantBadgeSpec.VectorTile(Icons.Rounded.LocalCafe, Color(0xFF6F4E37), Color(0xFF4E342E))),

        // Groceries & Supermarkets
        BrandMatcher(listOf("whole foods"), MerchantBadgeSpec.CircleTile(Color.White, Color(0xFF00674B), "WF", Color.White, fontSizeSp = 10.5f)),
        BrandMatcher(listOf("trader joe"), MerchantBadgeSpec.TextTile("TJ", Color(0xFFB31B1B), fontSizeSp = 14f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("target"), MerchantBadgeSpec.Target),
        BrandMatcher(listOf("costco"), MerchantBadgeSpec.TextTile("CC", Color(0xFF005DAA), Color(0xFFE31837), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("walmart"), MerchantBadgeSpec.TextTile("W*", Color(0xFF0071CE), fgColor = Color(0xFFFFC220), fontSizeSp = 15f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("kroger"), MerchantBadgeSpec.TextTile("Kr", Color(0xFF0054A6), fontSizeSp = 14f)),
        BrandMatcher(listOf("instacart"), MerchantBadgeSpec.TextTile("ic", Color(0xFF003D29), fgColor = Color(0xFFFF7009), fontSizeSp = 16f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("blinkit"), MerchantBadgeSpec.TextTile("bl", Color(0xFFF8CB46), fgColor = Color(0xFF0C831F), fontSizeSp = 16f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("zepto"), MerchantBadgeSpec.TextTile("Z", Color(0xFF3C006B), Color(0xFF6A1B9A), fgColor = Color(0xFFFF3269), fontSizeSp = 19f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("bigbasket"), MerchantBadgeSpec.TextTile("bb", Color(0xFF84C225), fgColor = Color.White, fontSizeSp = 16f, fontWeight = FontWeight.Black)),

        // Transit, Rideshare & Travel
        BrandMatcher(listOf("muni", "transit", "metro", "subway", "bart", "mta", "rail", "train", "bus pass"), MerchantBadgeSpec.TransitLoop),
        BrandMatcher(listOf("lyft"), MerchantBadgeSpec.TextTile("lyft", Color(0xFFD9009F), Color(0xFFC2008E), fontSizeSp = 12f, fontWeight = FontWeight.Black, letterSpacingSp = -0.5f)),
        BrandMatcher(listOf("uber"), MerchantBadgeSpec.TextTile("Uber", Color(0xFF0A0A0A), fontSizeSp = 11.5f, fontWeight = FontWeight.Bold, letterSpacingSp = -0.4f)),
        BrandMatcher(listOf("ola"), MerchantBadgeSpec.CircleTile(Color.White, Color(0xFF111111), "OLA", Color(0xFFCDDC39), fontSizeSp = 9f)),
        BrandMatcher(listOf("rapido"), MerchantBadgeSpec.TextTile("Rp", Color(0xFFF9C935), fgColor = Color(0xFF111111), fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("airbnb"), MerchantBadgeSpec.TextTile("ab", Color(0xFFFF5A5F), fontSizeSp = 15.5f)),
        BrandMatcher(listOf("booking"), MerchantBadgeSpec.TextTile("B.", Color(0xFF003580), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("delta", "united", "american air", "indigo", "flight", "airline"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Flight, Color(0xFF1D4ED8), Color(0xFF1E40AF))),
        BrandMatcher(listOf("shell", "chevron", "exxon", "petrol", "fuel", "gas station"), MerchantBadgeSpec.VectorTile(Icons.Outlined.LocalGasStation, Color(0xFFD97706), Color(0xFFB45309))),
        BrandMatcher(listOf("tesla"), MerchantBadgeSpec.TextTile("T", Color(0xFFCC0000), fontSizeSp = 18f, fontWeight = FontWeight.Black)),

        // Shopping & Retail
        BrandMatcher(listOf("amazon"), MerchantBadgeSpec.TextTile("a", Color(0xFF232F3E), fgColor = Color(0xFFFF9900), fontSizeSp = 21f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("apple store", "apple.com"), MerchantBadgeSpec.TextTile("", Color(0xFF111111), fontSizeSp = 18f)),
        BrandMatcher(listOf("nike"), MerchantBadgeSpec.TextTile("NK", Color(0xFF111111), fontSizeSp = 13.5f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("adidas"), MerchantBadgeSpec.TextTile("AD", Color(0xFF111111), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("ikea"), MerchantBadgeSpec.TextTile("IKEA", Color(0xFF0058A3), fgColor = Color(0xFFFFDA1A), fontSizeSp = 9.5f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("zara"), MerchantBadgeSpec.TextTile("ZR", Color.White, fgColor = Color(0xFF111111), isLightBg = true, fontSizeSp = 14f, fontFamily = FontFamily.Serif)),
        BrandMatcher(listOf("uniqlo"), MerchantBadgeSpec.TextTile("UQ", Color(0xFFFF0000), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("sephora"), MerchantBadgeSpec.TextTile("S", Color(0xFF111111), fontSizeSp = 18f, fontWeight = FontWeight.Bold)),
        BrandMatcher(listOf("best buy"), MerchantBadgeSpec.TextTile("BB", Color(0xFF0046BE), fgColor = Color(0xFFFFF200), fontSizeSp = 13.5f)),
        BrandMatcher(listOf("flipkart"), MerchantBadgeSpec.TextTile("Fk", Color(0xFF2874F0), fgColor = Color(0xFFFFE500), fontSizeSp = 15f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("myntra"), MerchantBadgeSpec.TextTile("M", Color(0xFFFF3F6C), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("shopify"), MerchantBadgeSpec.TextTile("sh", Color(0xFF96BF48), fontSizeSp = 15f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("ebay"), MerchantBadgeSpec.TextTile("eb", Color.White, fgColor = Color(0xFFE53238), isLightBg = true, fontSizeSp = 15f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("etsy"), MerchantBadgeSpec.TextTile("E", Color(0xFFF1641E), fontSizeSp = 18f, fontFamily = FontFamily.Serif)),

        // Health & Fitness
        BrandMatcher(listOf("gym", "equinox", "planet fitness", "cult", "fitness", "crossfit"), MerchantBadgeSpec.VectorTile(Icons.Rounded.FitnessCenter, Color(0xFF1F2937), Color(0xFF111827))),
        BrandMatcher(listOf("peloton"), MerchantBadgeSpec.TextTile("P", Color(0xFF181A1D), fgColor = Color(0xFFDF1C2F), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("strava"), MerchantBadgeSpec.TextTile("ST", Color(0xFFFC4C02), fontSizeSp = 13.5f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("headspace"), MerchantBadgeSpec.CircleTile(Color.White, Color(0xFFF47D31), "", Color.White)),
        BrandMatcher(listOf("calm"), MerchantBadgeSpec.VectorTile(Icons.Rounded.SelfImprovement, Color(0xFF3A82F7), Color(0xFF64B5F6))),
        BrandMatcher(listOf("cvs", "walgreens", "pharmacy", "hospital", "clinic", "dental"), MerchantBadgeSpec.VectorTile(Icons.Outlined.LocalPharmacy, Color(0xFFDC2626), Color(0xFFB91C1C))),

        // Finance, Bills, Telecom & Payroll
        BrandMatcher(listOf("payroll", "salary", "direct deposit", "paycheck"), MerchantBadgeSpec.Payroll("P/P")),
        BrandMatcher(listOf("stripe"), MerchantBadgeSpec.TextTile("S", Color(0xFF635BFF), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("paypal"), MerchantBadgeSpec.TextTile("PP", Color(0xFF003087), Color(0xFF0079C1), fontSizeSp = 14f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("venmo"), MerchantBadgeSpec.TextTile("V", Color(0xFF008CFF), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("wise"), MerchantBadgeSpec.TextTile("W", Color(0xFF9FE870), fgColor = Color(0xFF163300), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("revolut"), MerchantBadgeSpec.TextTile("R", Color(0xFF0075EB), fontSizeSp = 18f, fontWeight = FontWeight.Black)),
        BrandMatcher(listOf("at&t", "verizon", "t-mobile", "comcast", "xfinity", "jio", "airtel", "mobile plan"), MerchantBadgeSpec.VectorTile(Icons.Outlined.PhoneIphone, Color(0xFF0EA5E9), Color(0xFF0284C7))),
        BrandMatcher(listOf("electric", "pg&e", "power", "utility", "utilities"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Bolt, Color(0xFFEAB308), Color(0xFFCA8A04), fgColor = Color(0xFF111111))),
        BrandMatcher(listOf("water bill", "water utility"), MerchantBadgeSpec.VectorTile(Icons.Outlined.WaterDrop, Color(0xFF0284C7), Color(0xFF0369A1))),
        BrandMatcher(listOf("rent", "apartment", "lease", "mortgage", "housing"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Home, Color(0xFF475569), Color(0xFF334155))),
        BrandMatcher(listOf("insurance", "geico", "lemonade", "state farm"), MerchantBadgeSpec.VectorTile(Icons.Outlined.Shield, Color(0xFF0F766E), Color(0xFF115E59)))
    )

    private val genericNames = setOf(
        "food", "dining", "transportation", "transport", "shopping", "retail",
        "bills", "bills & utilities", "housing", "health", "entertainment",
        "subscriptions", "digital", "digital services", "education",
        "personal", "personal care", "others", "other", "income", "expense",
        "groceries", "grocery", "travel"
    )

    // Balanced curated monogram colors (vivid yet tasteful on light & dark surfaces)
    private val monogramPalette = listOf(
        Color(0xFF0F4C5C) to Color(0xFFE0F2FE),
        Color(0xFF1E3A8A) to Color(0xFFDBEAFE),
        Color(0xFF065F46) to Color(0xFFD1FAE5),
        Color(0xFF7C2D12) to Color(0xFFFFEDD5),
        Color(0xFF581C87) to Color(0xFFF3E8FF),
        Color(0xFF831843) to Color(0xFFFCE7F3),
        Color(0xFF334155) to Color(0xFFF1F5F9),
        Color(0xFF14532D) to Color(0xFFDCFCE7),
        Color(0xFF3F3F46) to Color(0xFFF4F4F5),
        Color(0xFF9A3412) to Color(0xFFFEF3C7)
    )

    fun resolve(
        title: String,
        merchant: String,
        category: TransactionCategory,
        isIncome: Boolean
    ): MerchantBadgeSpec {
        val searchKey = "$merchant $title".lowercase()

        // Exact/keyword brand match first
        for (matcher in matchers) {
            if (matcher.keywords.any { searchKey.contains(it) }) {
                if (matcher.spec is MerchantBadgeSpec.Payroll) {
                    return MerchantBadgeSpec.Payroll(formatPairInitials(merchant.ifBlank { title }))
                }
                return matcher.spec
            }
        }

        // Income fallback uses warm payroll badge or emerald arrow
        if (isIncome || category == TransactionCategory.Income) {
            val clean = merchant.ifBlank { title }.trim()
            return if (clean.isNotBlank() && clean.lowercase() !in genericNames) {
                MerchantBadgeSpec.Payroll(formatPairInitials(clean))
            } else {
                MerchantBadgeSpec.VectorTile(
                    icon = Icons.Rounded.ArrowDownward,
                    bgColor = Color(0xFF059669),
                    bgEndColor = Color(0xFF10B981)
                )
            }
        }

        // Distinctive unknown merchant -> deterministic colored monogram badge
        val displayLabel = merchant.ifBlank { title }.trim()
        if (displayLabel.length >= 2 && displayLabel.lowercase() !in genericNames) {
            val initials = SubscriptionCalculations.initialsFor(displayLabel).take(2)
            val hash = abs(displayLabel.lowercase().hashCode())
            val (bg, fg) = monogramPalette[hash % monogramPalette.size]
            return MerchantBadgeSpec.TextTile(
                text = initials,
                bgColor = bg,
                fgColor = fg,
                fontSizeSp = if (initials.length == 1) 17f else 14f,
                fontWeight = FontWeight.Bold,
                letterSpacingSp = 0.2f
            )
        }

        // Generic category fallback
        return when (category) {
            TransactionCategory.Food -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Restaurant, Color(0xFFB45309))
            TransactionCategory.Transportation -> MerchantBadgeSpec.VectorTile(Icons.Outlined.DirectionsTransit, Color(0xFF0E7490))
            TransactionCategory.Shopping, TransactionCategory.Retail -> MerchantBadgeSpec.VectorTile(Icons.Outlined.ShoppingBag, Color(0xFF334155))
            TransactionCategory.Bills -> MerchantBadgeSpec.VectorTile(Icons.Outlined.CreditCard, Color(0xFF475569))
            TransactionCategory.Housing -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Home, Color(0xFF334155))
            TransactionCategory.Health -> MerchantBadgeSpec.VectorTile(Icons.Rounded.FitnessCenter, Color(0xFF0F766E))
            TransactionCategory.Entertainment -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Movie, Color(0xFF6D28D9))
            TransactionCategory.Subscriptions -> MerchantBadgeSpec.VectorTile(Icons.Outlined.PlayArrow, Color(0xFF1D4ED8))
            TransactionCategory.Digital -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Cloud, Color(0xFF0369A1))
            TransactionCategory.Education -> MerchantBadgeSpec.VectorTile(Icons.Outlined.School, Color(0xFF1E40AF))
            TransactionCategory.Personal -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Spa, Color(0xFFBE185D))
            else -> MerchantBadgeSpec.VectorTile(Icons.Outlined.Layers, Color(0xFF52525B))
        }
    }

    private fun formatPairInitials(raw: String): String {
        val parts = raw.trim()
            .split(Regex("[\\s\\-_/·•]+"))
            .filter { it.isNotBlank() }
        val chars = when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].first().uppercaseChar().toString()
            else -> "P"
        }
        return if (chars.length == 2) "${chars[0]}/${chars[1]}" else chars
    }
}

/**
 * Displays a crisp rounded-square merchant/brand icon tile matched offline from
 * [MerchantBadgeRegistry], with automatic colored monogram and category fallbacks.
 */
@Composable
fun MerchantIconTile(
    title: String,
    merchant: String,
    category: TransactionCategory,
    isIncome: Boolean = false,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val spec = remember(title, merchant, category, isIncome) {
        MerchantBadgeRegistry.resolve(
            title = title,
            merchant = merchant,
            category = category,
            isIncome = isIncome
        )
    }
    val shape = RoundedCornerShape(cornerRadius)
    val scale = size.value / 44f

    when (spec) {
        MerchantBadgeSpec.Figma -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color.White)
                    .border(
                        width = 0.75.dp,
                        color = if (palette.isDark) Color(0x33FFFFFF) else Color(0xFFE5E7EB),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                FigmaLogoMark(modifier = Modifier.size(size * 0.56f))
            }
        }

        MerchantBadgeSpec.TransitLoop -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF4FD1C5), Color(0xFF0694A2))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                TransitLoopMark(modifier = Modifier.size(size * 0.62f))
            }
        }

        MerchantBadgeSpec.Spotify -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF191414)),
                contentAlignment = Alignment.Center
            ) {
                SpotifyMark(modifier = Modifier.size(size * 0.62f))
            }
        }

        MerchantBadgeSpec.YouTube -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFFF0000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.6f)
                )
            }
        }

        MerchantBadgeSpec.Target -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color.White)
                    .border(
                        width = 0.75.dp,
                        color = if (palette.isDark) Color(0x33FFFFFF) else Color(0xFFE5E7EB),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                TargetBullseyeMark(modifier = Modifier.size(size * 0.62f))
            }
        }

        is MerchantBadgeSpec.Payroll -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFEA582C), Color(0xFFD94A1E))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                PayrollDiamondMark(
                    initials = spec.initials,
                    scale = scale,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        is MerchantBadgeSpec.TextTile -> {
            val bgModifier = if (spec.bgEndColor != null) {
                Modifier.background(Brush.linearGradient(listOf(spec.bgColor, spec.bgEndColor)))
            } else {
                Modifier.background(spec.bgColor)
            }
            val borderModifier = if (spec.isLightBg) {
                Modifier.border(
                    width = 0.75.dp,
                    color = if (palette.isDark) Color(0x33FFFFFF) else Color(0xFFE5E7EB),
                    shape = shape
                )
            } else {
                Modifier
            }
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .then(bgModifier)
                    .then(borderModifier),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spec.text,
                    color = spec.fgColor,
                    fontSize = (spec.fontSizeSp * scale).sp,
                    fontWeight = spec.fontWeight,
                    fontFamily = spec.fontFamily,
                    letterSpacing = (spec.letterSpacingSp * scale).sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        is MerchantBadgeSpec.CircleTile -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(spec.outerColor)
                    .border(
                        width = if (spec.isLightOuter) 0.75.dp else 0.dp,
                        color = if (spec.isLightOuter) {
                            if (palette.isDark) Color(0x33FFFFFF) else Color(0xFFE5E7EB)
                        } else {
                            Color.Transparent
                        },
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.72f)
                        .clip(CircleShape)
                        .background(spec.circleColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (spec.text.isNotEmpty()) {
                        Text(
                            text = spec.text,
                            color = spec.textColor,
                            fontSize = (spec.fontSizeSp * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        is MerchantBadgeSpec.VectorTile -> {
            val bgModifier = if (spec.bgEndColor != null) {
                Modifier.background(Brush.linearGradient(listOf(spec.bgColor, spec.bgEndColor)))
            } else {
                Modifier.background(spec.bgColor)
            }
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .then(bgModifier)
                    .padding(size * 0.22f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.fgColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun FigmaLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = h / 6f
        val d = r * 2f
        val leftX = (w - d * 2f) / 2f

        // Top-left (orange-red) pill + circle
        drawRoundRect(
            color = Color(0xFFF24E1E),
            topLeft = Offset(leftX, 0f),
            size = Size(d, d),
            cornerRadius = CornerRadius(r, r)
        )
        drawRect(
            color = Color(0xFFF24E1E),
            topLeft = Offset(leftX + r, 0f),
            size = Size(r, d)
        )
        // Top-right (coral)
        drawRoundRect(
            color = Color(0xFFFF7262),
            topLeft = Offset(leftX + d, 0f),
            size = Size(d, d),
            cornerRadius = CornerRadius(r, r)
        )
        drawRect(
            color = Color(0xFFFF7262),
            topLeft = Offset(leftX + d, 0f),
            size = Size(r, d)
        )
        // Middle-left (purple)
        drawRoundRect(
            color = Color(0xFFA259FF),
            topLeft = Offset(leftX, d),
            size = Size(d, d),
            cornerRadius = CornerRadius(r, r)
        )
        drawRect(
            color = Color(0xFFA259FF),
            topLeft = Offset(leftX + r, d),
            size = Size(r, d)
        )
        // Middle-right (blue circle)
        drawCircle(
            color = Color(0xFF1ABCFE),
            radius = r,
            center = Offset(leftX + d + r, d + r)
        )
        // Bottom-left (green teardrop)
        drawCircle(
            color = Color(0xFF0ACF83),
            radius = r,
            center = Offset(leftX + r, d * 2f + r)
        )
        drawRect(
            color = Color(0xFF0ACF83),
            topLeft = Offset(leftX + r, d * 2f),
            size = Size(r, r)
        )
    }
}

@Composable
private fun TransitLoopMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.14f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.30f)
            lineTo(w * 0.18f, h * 0.64f)
            cubicTo(w * 0.18f, h * 0.85f, w * 0.48f, h * 0.85f, w * 0.48f, h * 0.64f)
            lineTo(w * 0.48f, h * 0.36f)
            cubicTo(w * 0.48f, h * 0.15f, w * 0.80f, h * 0.15f, w * 0.80f, h * 0.36f)
            lineTo(w * 0.80f, h * 0.70f)
        }
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = Color.White.copy(alpha = 0.75f), radius = stroke * 0.48f, center = Offset(w * 0.80f, h * 0.80f))
        drawCircle(color = Color.White.copy(alpha = 0.75f), radius = stroke * 0.48f, center = Offset(w * 0.18f, h * 0.20f))
    }
}

@Composable
private fun SpotifyMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = Color(0xFF1DB954))
        val dark = Color(0xFF191414)
        for ((yFactor, widthFactor, strokeFactor) in listOf(
            Triple(0.38f, 0.56f, 0.085f),
            Triple(0.54f, 0.46f, 0.075f),
            Triple(0.68f, 0.36f, 0.065f)
        )) {
            val startX = w * (0.5f - widthFactor / 2f)
            val endX = w * (0.5f + widthFactor / 2f)
            val y = h * yFactor
            val path = Path().apply {
                moveTo(startX, y + h * 0.04f)
                quadraticTo(w * 0.5f, y - h * 0.07f, endX, y + h * 0.06f)
            }
            drawPath(
                path = path,
                color = dark,
                style = Stroke(width = w * strokeFactor, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun TargetBullseyeMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val red = Color(0xFFCC0000)
        val r = size.minDimension / 2f
        drawCircle(color = red, radius = r)
        drawCircle(color = Color.White, radius = r * 0.66f)
        drawCircle(color = red, radius = r * 0.34f)
    }
}

@Composable
private fun PayrollDiamondMark(
    initials: String,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize(0.70f)) {
            rotate(degrees = 45f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                    size = Size(size.width * 0.72f, size.height * 0.72f),
                    cornerRadius = CornerRadius(size.width * 0.12f, size.width * 0.12f)
                )
            }
        }
        Text(
            text = initials,
            color = Color(0xFFC23A12),
            fontSize = (9.5f * scale).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp,
            maxLines = 1
        )
    }
}
