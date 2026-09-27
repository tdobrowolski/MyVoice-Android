package com.infinity.MyVoiceApp.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.infinity.MyVoiceApp.R

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

/**
 * Named text styles pulled straight from the iOS type scale (spec §5.2) that don't map
 * cleanly onto a single Material 3 [Typography] slot — e.g. the 144sp Display-screen title,
 * or the button label used only inside [com.infinity.MyVoiceApp.core.ui.ActionButton].
 */
object MyVoiceType {
    val displayTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 144.sp)
    val screenTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    val sectionHeader = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    val bodyEmphasis = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    val searchHint = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 17.sp)
    val body = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    val bodySecondary = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 15.sp)
    val subheadlineSemiBold = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    val subheadline = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    val footnote = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    val caption = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 12.sp)
    val buttonLabel = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.6.sp)
    val navigationTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
}

val Typography = Typography(
    titleLarge = MyVoiceType.screenTitle,
    titleMedium = MyVoiceType.sectionHeader,
    titleSmall = MyVoiceType.navigationTitle,
    bodyLarge = MyVoiceType.bodyEmphasis,
    bodyMedium = MyVoiceType.body,
    bodySmall = MyVoiceType.bodySecondary,
    labelLarge = MyVoiceType.buttonLabel,
    labelMedium = MyVoiceType.subheadline,
    labelSmall = MyVoiceType.caption,
)
