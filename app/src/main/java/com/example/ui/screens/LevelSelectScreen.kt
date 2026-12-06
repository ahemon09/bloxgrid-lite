package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.TOTAL_LEVELS
import com.example.i18n.GameStrings
import com.example.ui.BloxUiState
import com.example.ui.components.BloxIconButton
import com.example.ui.theme.BloxColors
import com.example.ui.theme.OutfitFontFamily

@Composable
fun LevelSelectScreen(
    state: BloxUiState,
    strings: GameStrings,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    val levels = remember { (1..TOTAL_LEVELS).toList() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BloxIconButton(
                onClick = onBack,
                modifier = Modifier.testTag("levels_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = BloxColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = strings.chooseLevel,
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(levels, key = { it }) { levelNum ->
                val locked = levelNum > state.unlockedLevel
                val starCount = state.stars[levelNum] ?: 0
                LevelTile(
                    levelNumber = levelNum,
                    locked = locked,
                    stars = starCount,
                    onClick = { if (!locked) onSelectLevel(levelNum) }
                )
            }
        }
    }
}

@Composable
private fun LevelTile(
    levelNumber: Int,
    locked: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !locked) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "tileScale"
    )
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (stars > 0) {
        Brush.linearGradient(listOf(BloxColors.DoneCardTop, BloxColors.DoneCardBottom))
    } else {
        Brush.linearGradient(listOf(BloxColors.Panel, BloxColors.Panel))
    }

    Column(
        modifier = Modifier
            .aspectRatio(0.92f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (locked) 0.38f else 1f)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .then(
                if (!locked) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .testTag("level_tile_$levelNumber"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Locked level $levelNumber",
                tint = BloxColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = levelNumber.toString(),
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = buildAnnotatedString {
                for (i in 1..3) {
                    withStyle(
                        SpanStyle(
                            color = if (i <= stars) BloxColors.Gold else BloxColors.TextDim.copy(alpha = 0.5f)
                        )
                    ) {
                        append(if (i <= stars) "★" else "☆")
                    }
                }
            },
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
    }
}
