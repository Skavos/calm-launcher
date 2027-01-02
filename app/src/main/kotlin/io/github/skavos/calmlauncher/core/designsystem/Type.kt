package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Close together on purpose: size and place give order, weight only evens out how dark text looks. */
internal object Weights {
    val Text = FontWeight(500)
    val Info = FontWeight(520)
    val Name = FontWeight(560)
    val Exit = FontWeight(620)
}

private val calm = TextStyle(
    fontFamily = HankenGrotesk,
    fontWeight = Weights.Text,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** The stage: home, search, pause. Named after what they say, not after their size. */
object StageText {
    /** Drawn at one size and only scaled, so that the time shrinks into the corner without a jump. */
    val Clock = calm.copy(fontWeight = Weights.Info, letterSpacing = (-0.045).em, fontFeatureSettings = "tnum")
    val Info = calm.copy(fontWeight = Weights.Info, fontSize = 17.sp, lineHeight = 27.sp)
    val Name = calm.copy(fontWeight = Weights.Name, fontSize = 27.sp, lineHeight = 34.sp, letterSpacing = (-0.015).em)
    val ListName = Name.copy(fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.01).em)
    val BestMatch = Name.copy(fontSize = 29.sp, lineHeight = 36.sp)
    val Line = calm.copy(fontWeight = Weights.Info, fontSize = 20.sp, lineHeight = 26.sp)
    val Entry = Name.copy(fontSize = 25.sp, lineHeight = 32.sp)
    val RareEntry = calm.copy(fontWeight = Weights.Info, fontSize = 19.sp, lineHeight = 26.sp)
    val Hint = calm.copy(fontWeight = Weights.Info, fontSize = 21.sp, lineHeight = 28.sp)
    val Typed = calm.copy(fontWeight = Weights.Info, fontSize = 26.sp, lineHeight = 34.sp)
    val Letter = calm.copy(fontSize = 12.sp, lineHeight = 16.sp)

    val PauseName = calm.copy(fontWeight = Weights.Name, letterSpacing = (-0.035).em)
    val Breath = calm.copy(fontWeight = Weights.Info, fontSize = 30.sp, lineHeight = 38.sp)
    val Through = calm.copy(fontWeight = Weights.Info, fontSize = 22.sp, lineHeight = 30.sp)
    val Exit = calm.copy(fontWeight = Weights.Exit, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.01).em)
}

/** Settings, collected notifications and dialogs. */
internal val CalmTypography = Typography(
    displayLarge = calm.copy(fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = calm.copy(fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = calm.copy(fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = calm.copy(fontWeight = Weights.Name, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = calm.copy(fontWeight = Weights.Name, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.015).em),
    headlineSmall = calm.copy(fontWeight = Weights.Name, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.01).em),
    titleLarge = calm.copy(fontWeight = Weights.Name, fontSize = 21.sp, lineHeight = 28.sp, letterSpacing = (-0.005).em),
    titleMedium = calm.copy(fontWeight = Weights.Info, fontSize = 19.sp, lineHeight = 25.sp),
    titleSmall = calm.copy(fontWeight = Weights.Info, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = calm.copy(fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = calm.copy(fontSize = 15.sp, lineHeight = 21.sp, lineBreak = LineBreak.Paragraph),
    bodySmall = calm.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = calm.copy(fontWeight = Weights.Info, fontSize = 16.sp, lineHeight = 22.sp),
    labelMedium = calm.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = calm.copy(fontSize = 12.sp, lineHeight = 16.sp),
)
