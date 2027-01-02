@file:OptIn(ExperimentalTextApi::class)

package io.github.skavos.calmlauncher.core.designsystem

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.skavos.calmlauncher.R

/** One variable file, cut at the few weights Calm uses (SIL Open Font License, docs/SCHRIFT-LIZENZ.txt). */
internal val HankenGrotesk = FontFamily(
    listOf(Weights.Text, Weights.Info, Weights.Name, Weights.Exit).map { weight ->
        Font(
            resId = R.font.hanken_grotesk,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)
