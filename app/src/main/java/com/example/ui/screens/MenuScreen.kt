package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.GameStrings
import com.example.ui.BloxUiState
import com.example.ui.components.BlockCellVisual
import com.example.ui.components.BloxButton
import com.example.ui.components.BloxButtonStyle
import com.example.ui.components.BloxIconButton
import com.example.ui.theme.BloxColors
import com.example.ui.theme.OutfitFontFamily

@Composable
fun MenuScreen(
    state: BloxUiState,
    strings: GameStrings,
    onToggleLang: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenLevels: () -> Unit,
    onStartEndless: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Top-right Language & Sound toggles
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BloxIconButton(
                onClick = onToggleLang,
                modifier = Modifier.testTag("lang_toggle_button")
            ) {
                Text(
                    text = state.language.toggleButtonLabel,
                    color = BloxColors.TextPrimary,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (state.language.toggleButtonLabel == "EN") 13.sp else 11.sp
                )
            }
            BloxIconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("sound_menu_button")
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = if (state.soundEnabled) "Mute sound" else "Enable sound",
                    tint = BloxColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 5 colored logo blocks (c0, c2, c3, c4, c6)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0, 2, 3, 4, 6).forEach { colorIdx ->
                    BlockCellVisual(
                        colorIndex = colorIdx,
                        modifier = Modifier.size(26.dp),
                        cornerFraction = 0.27f
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "BloxGrid",
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 52.sp,
                    letterSpacing = 1.sp,
                    brush = Brush.linearGradient(BloxColors.LogoRainbow)
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = strings.tagline,
                color = BloxColors.TextDim,
                fontFamily = OutfitFontFamily,
                fontSize = 15.sp,
                letterSpacing = 0.4.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            BloxButton(
                onClick = onOpenLevels,
                style = BloxButtonStyle.PRIMARY,
                modifier = Modifier.testTag("levels_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = strings.levels,
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            BloxButton(
                onClick = onStartEndless,
                style = BloxButtonStyle.GREEN,
                modifier = Modifier.testTag("endless_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AllInclusive,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = strings.endless,
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = BloxColors.TextDim)) {
                        append("${strings.bestScore}: ")
                    }
                    withStyle(
                        SpanStyle(
                            color = BloxColors.Gold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    ) {
                        append("${state.bestScore}")
                    }
                },
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp
            )
        }

        // Bottom creator credit
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = BloxColors.TextDim)) {
                    append("${strings.by} ")
                }
                withStyle(
                    SpanStyle(
                        color = BloxColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append("A H Emon")
                }
            },
            fontFamily = OutfitFontFamily,
            fontSize = 12.5.sp,
            letterSpacing = 0.4.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }
}
