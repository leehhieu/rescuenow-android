package com.example.rescueapp.ui.theme

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.rescueapp.R

// Roboto Flex (Google Fonts, giấy phép SIL OFL 1.1 — ghi trong metadata của tệp phông), phông biến thiên có đủ dấu
// tiếng Việt: tiêu đề và con số dùng chữ rộng, đậm để đọc nhanh ngoài đường; nội dung dùng độ rộng thường.

@OptIn(ExperimentalTextApi::class)
private fun flex(weight: Int, width: Float = NORMAL_WIDTH) = Font(
    R.font.roboto_flex,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
)

private const val NORMAL_WIDTH = 100f
private const val WIDE = 120f

private val Body = FontFamily(flex(400), flex(500), flex(600), flex(700))
private val Heading = FontFamily(flex(700, WIDE))

private val Base = Typography()

private fun TextStyle.heading(size: TextUnit) =
    copy(fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = 1.25.em, letterSpacing = 0.sp)

private fun TextStyle.body(weight: FontWeight = FontWeight.Normal) =
    copy(fontFamily = Body, fontWeight = weight, letterSpacing = 0.sp)

val Typography = Typography(
    displayLarge = Base.displayLarge.heading(48.sp),
    displayMedium = Base.displayMedium.heading(40.sp),
    displaySmall = Base.displaySmall.heading(32.sp),
    headlineLarge = Base.headlineLarge.heading(28.sp),
    headlineMedium = Base.headlineMedium.heading(24.sp),
    headlineSmall = Base.headlineSmall.heading(21.sp),
    titleLarge = Base.titleLarge.heading(20.sp),
    titleMedium = Base.titleMedium.heading(16.sp),
    titleSmall = Base.titleSmall.body(FontWeight.Bold),
    bodyLarge = Base.bodyLarge.body(),
    bodyMedium = Base.bodyMedium.body(),
    bodySmall = Base.bodySmall.body(),
    labelLarge = Base.labelLarge.body(FontWeight.SemiBold),
    labelMedium = Base.labelMedium.body(FontWeight.Medium),
    labelSmall = Base.labelSmall.body(FontWeight.Medium),
)
