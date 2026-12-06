package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BloxGridEngine
import com.example.game.BloxGridEngine.toMutableGrid
import com.example.game.GameMode
import com.example.game.GoalType
import com.example.game.GRID_SIZE
import com.example.game.Piece
import com.example.i18n.GameStrings
import com.example.ui.BloxUiState
import com.example.ui.ComboBannerEvent
import com.example.ui.FloatingScore
import com.example.ui.GameModal
import com.example.ui.components.BlockCellVisual
import com.example.ui.components.BloxButton
import com.example.ui.components.BloxButtonStyle
import com.example.ui.components.BloxIconButton
import com.example.ui.theme.BloxColors
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class BoardMetrics(
    val gridOriginInRoot: Offset = Offset.Zero,
    val gridSizePx: IntSize = IntSize.Zero,
    val cellPx: Float = 0f,
    val gapPx: Float = 0f,
    val stepPx: Float = 0f
)

private data class DragSession(
    val trayIndex: Int,
    val piece: Piece,
    val grabCol: Float,
    val grabRow: Float,
    val pointerRoot: Offset,
    val liftPx: Float,
    val snapRow: Int,
    val snapCol: Int,
    val isValid: Boolean,
    val ghostClearCells: Set<Int>
)

@Composable
fun GameScreen(
    state: BloxUiState,
    strings: GameStrings,
    onBackToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onPlacePiece: (trayIndex: Int, row: Int, col: Int) -> Unit,
    onInvalidDrop: () -> Unit,
    onNextLevel: () -> Unit,
    onReplayLevel: () -> Unit,
    onRetryEndless: () -> Unit,
    onGoMenuFromModal: () -> Unit
) {
    val density = LocalDensity.current
    val gapDp = 3.dp
    val boardPaddingDp = 7.dp
    val liftPx = with(density) { 70.dp.toPx() }

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var boardMetrics by remember { mutableStateOf(BoardMetrics()) }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }

    // Cancel any active drag if game becomes over or modal opens
    LaunchedEffect(state.isOver, state.modal) {
        if (state.isOver || state.modal != GameModal.None) {
            dragSession = null
        }
    }

    val ghostPieceCells = remember(dragSession) {
        val d = dragSession
        if (d != null && d.isValid) {
            d.piece.cells.associate { (dr, dc) ->
                ((d.snapRow + dr) * GRID_SIZE + (d.snapCol + dc)) to d.piece.color
            }
        } else {
            emptyMap()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BloxIconButton(
                    onClick = onBackToMenu,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BloxColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HudBox(
                    label = strings.score,
                    value = state.score.toString(),
                    valueColor = BloxColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                HudBox(
                    label = strings.bestShort,
                    value = state.bestScore.toString(),
                    valueColor = BloxColors.Gold,
                    modifier = Modifier.weight(1f)
                )
                BloxIconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("sound_game_button")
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

            Spacer(modifier = Modifier.height(10.dp))

            // Goal Progress Bar
            GoalProgressSection(state = state, strings = strings)

            Spacer(modifier = Modifier.height(10.dp))

            // 8x8 Game Board + Floating Scores + Combo Banners
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight)
                Box(
                    modifier = Modifier
                        .size(boardSide)
                        .aspectRatio(1f)
                        .shadow(18.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BloxColors.BoardBg)
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                        .padding(boardPaddingDp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { coords ->
                                val size = coords.size
                                val gapPx = with(density) { gapDp.toPx() }
                                val cellPx = (size.width - gapPx * (GRID_SIZE - 1)) / GRID_SIZE.toFloat()
                                boardMetrics = BoardMetrics(
                                    gridOriginInRoot = coords.positionInRoot(),
                                    gridSizePx = size,
                                    cellPx = cellPx,
                                    gapPx = gapPx,
                                    stepPx = cellPx + gapPx
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(gapDp)
                        ) {
                            for (r in 0 until GRID_SIZE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(gapDp)
                                ) {
                                    for (c in 0 until GRID_SIZE) {
                                        val idx = r * GRID_SIZE + c
                                        val cellColor = state.grid[r][c]
                                        val ghostColor = ghostPieceCells[idx]
                                        val displayColor = ghostColor ?: cellColor
                                        val isGhostValid = ghostColor != null
                                        val isGhostClear = dragSession?.ghostClearCells?.contains(idx) == true

                                        BlockCellVisual(
                                            colorIndex = displayColor,
                                            isGhostValid = isGhostValid,
                                            isGhostClear = isGhostClear,
                                            isPopping = state.popCells.contains(idx),
                                            isClearing = state.clearingCells.contains(idx),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }

                        // Floating "+score" indicators
                        state.floatingScores.forEach { evt ->
                            FloatingScoreItem(
                                event = evt,
                                stepPx = boardMetrics.stepPx
                            )
                        }

                        // Combo / Streak banner
                        state.comboBanners.forEach { banner ->
                            ComboBannerItem(
                                event = banner,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Slot Piece Tray
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (idx in 0 until 3) {
                    val piece = state.tray.getOrNull(idx)
                    val isDraggingThis = dragSession?.trayIndex == idx
                    TraySlot(
                        piece = piece,
                        dealVersion = state.dealVersion,
                        isDraggingSource = isDraggingThis,
                        enabled = !state.isOver && !state.isBusy && state.modal == GameModal.None,
                        onDragStart = { grabCol, grabRow, pointerRoot ->
                            if (piece != null && boardMetrics.stepPx > 0f) {
                                dragSession = computeDragSession(
                                    trayIndex = idx,
                                    piece = piece,
                                    grabCol = grabCol,
                                    grabRow = grabRow,
                                    pointerRoot = pointerRoot,
                                    liftPx = liftPx,
                                    metrics = boardMetrics,
                                    grid = state.grid
                                )
                            }
                        },
                        onDragMove = { pointerRoot ->
                            val currentDrag = dragSession ?: return@TraySlot
                            if (currentDrag.trayIndex == idx && boardMetrics.stepPx > 0f) {
                                dragSession = computeDragSession(
                                    trayIndex = idx,
                                    piece = currentDrag.piece,
                                    grabCol = currentDrag.grabCol,
                                    grabRow = currentDrag.grabRow,
                                    pointerRoot = pointerRoot,
                                    liftPx = currentDrag.liftPx,
                                    metrics = boardMetrics,
                                    grid = state.grid
                                )
                            }
                        },
                        onDragEnd = {
                            val finished = dragSession
                            dragSession = null
                            if (finished != null) {
                                if (finished.isValid) {
                                    onPlacePiece(finished.trayIndex, finished.snapRow, finished.snapCol)
                                } else {
                                    onInvalidDrop()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tray_slot_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.hint,
                color = BloxColors.TextDim,
                fontFamily = OutfitFontFamily,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 400.dp)
            )
        }

        // Dragging piece floating clone overlay
        val activeDrag = dragSession
        if (activeDrag != null && boardMetrics.cellPx > 0f) {
            val m = boardMetrics
            val pc = (activeDrag.pointerRoot.x - m.gridOriginInRoot.x) / m.stepPx - activeDrag.grabCol
            val pr = (activeDrag.pointerRoot.y - activeDrag.liftPx - m.gridOriginInRoot.y) / m.stepPx - activeDrag.grabRow
            val xInRoot = m.gridOriginInRoot.x + pc * m.stepPx - rootOrigin.x
            val yInRoot = m.gridOriginInRoot.y + pr * m.stepPx - rootOrigin.y
            val cellDp = with(density) { m.cellPx.toDp() }
            val gapInDragDp = with(density) { m.gapPx.toDp() }

            PieceGridVisual(
                piece = activeDrag.piece,
                cellSize = cellDp,
                gap = gapInDragDp,
                modifier = Modifier
                    .offset { IntOffset(xInRoot.roundToInt(), yInRoot.roundToInt()) }
                    .graphicsLayer {
                        shadowElevation = 18.dp.toPx()
                    }
            )
        }

        // End-of-game / Level Modals
        when (val modal = state.modal) {
            GameModal.None -> Unit
            is GameModal.LevelWin -> LevelWinModal(
                modal = modal,
                strings = strings,
                onNextLevel = onNextLevel,
                onReplay = onReplayLevel,
                onMenu = onGoMenuFromModal
            )
            is GameModal.LevelFail -> LevelFailModal(
                modal = modal,
                strings = strings,
                onRetry = onReplayLevel,
                onMenu = onGoMenuFromModal
            )
            is GameModal.EndlessOver -> EndlessOverModal(
                modal = modal,
                strings = strings,
                onPlayAgain = onRetryEndless,
                onMenu = onGoMenuFromModal
            )
        }
    }
}

private fun computeDragSession(
    trayIndex: Int,
    piece: Piece,
    grabCol: Float,
    grabRow: Float,
    pointerRoot: Offset,
    liftPx: Float,
    metrics: BoardMetrics,
    grid: List<List<Int?>>
): DragSession {
    val pc = (pointerRoot.x - metrics.gridOriginInRoot.x) / metrics.stepPx - grabCol
    val pr = (pointerRoot.y - liftPx - metrics.gridOriginInRoot.y) / metrics.stepPx - grabRow
    val r0 = pr.roundToInt()
    val c0 = pc.roundToInt()
    val valid = BloxGridEngine.canPlace(grid, piece.cells, r0, c0)
    val clearCells = if (valid) {
        val sim = grid.toMutableGrid()
        BloxGridEngine.placeCells(sim, piece.cells, r0, c0, piece.color)
        BloxGridEngine.findFullLines(sim.map { it.toList() }).clearedIndices
    } else {
        emptySet()
    }
    return DragSession(
        trayIndex = trayIndex,
        piece = piece,
        grabCol = grabCol,
        grabRow = grabRow,
        pointerRoot = pointerRoot,
        liftPx = liftPx,
        snapRow = r0,
        snapCol = c0,
        isValid = valid,
        ghostClearCells = clearCells
    )
}

@Composable
private fun HudBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            color = BloxColors.TextDim,
            fontFamily = OutfitFontFamily,
            fontSize = 10.5.sp,
            letterSpacing = 1.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 19.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun GoalProgressSection(
    state: BloxUiState,
    strings: GameStrings
) {
    val isLevel = state.mode == GameMode.LEVEL && state.levelDef != null
    val labelText: String
    val nowText: String
    val targetText: String
    val fraction: Float

    if (isLevel) {
        val def = state.levelDef!!
        val isScore = def.goalType == GoalType.SCORE
        labelText = "${strings.levelWord} ${def.number} · ${if (isScore) strings.goalScore else strings.goalLines}"
        val target = if (isScore) def.scoreTarget else def.linesTarget
        val current = if (isScore) state.score else state.lines
        nowText = current.toString()
        targetText = target.toString()
        fraction = (current.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    } else {
        labelText = strings.endless
        nowText = state.score.toString()
        targetText = if (state.bestScore > 0) state.bestScore.toString() else "—"
        fraction = if (state.bestScore > 0) {
            (state.score.toFloat() / state.bestScore.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val animatedFill by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(350),
        label = "goalFill"
    )

    Column(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = labelText,
                color = BloxColors.TextDim,
                fontFamily = OutfitFontFamily,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = BloxColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(nowText)
                    }
                    withStyle(SpanStyle(color = BloxColors.TextDim)) {
                        append(" / $targetText")
                    }
                },
                fontFamily = OutfitFontFamily,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFill)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.horizontalGradient(listOf(BloxColors.GreenLight, BloxColors.Lime))
                    )
            )
        }
    }
}

@Composable
private fun TraySlot(
    piece: Piece?,
    dealVersion: Int,
    isDraggingSource: Boolean,
    enabled: Boolean,
    onDragStart: (grabCol: Float, grabRow: Float, pointerRoot: Offset) -> Unit,
    onDragMove: (pointerRoot: Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    var slotOrigin by remember { mutableStateOf(Offset.Zero) }
    var pieceOrigin by remember { mutableStateOf(Offset.Zero) }
    var pieceSizePx by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .height(102.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), shape)
            .onGloballyPositioned { coords ->
                slotOrigin = coords.positionInRoot()
            }
            .then(
                if (piece != null && enabled) {
                    Modifier.pointerInput(piece.id) {
                        val bounds = BloxGridEngine.shapeBounds(piece.cells)
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val pointerRootDown = slotOrigin + down.position
                            val pw = pieceSizePx.width.coerceAtLeast(1).toFloat()
                            val ph = pieceSizePx.height.coerceAtLeast(1).toFloat()
                            val relX = pointerRootDown.x - pieceOrigin.x
                            val relY = pointerRootDown.y - pieceOrigin.y
                            val grabCol = (relX / pw * bounds.width).coerceIn(0f, bounds.width - 0.01f)
                            val grabRow = (relY / ph * bounds.height).coerceIn(0f, bounds.height - 0.01f)
                            onDragStart(grabCol, grabRow, pointerRootDown)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                onDragMove(slotOrigin + change.position)
                            }
                            onDragEnd()
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (piece != null) {
            val bounds = remember(piece.id) { BloxGridEngine.shapeBounds(piece.cells) }
            val cellDp = remember(bounds) {
                val maxDim = maxOf(bounds.width, bounds.height)
                (82 / maxDim).coerceIn(11, 20).dp
            }
            val dealOffsetY = remember(piece.id, dealVersion) { Animatable(16f) }
            val dealScale = remember(piece.id, dealVersion) { Animatable(0.7f) }
            val dealAlpha = remember(piece.id, dealVersion) { Animatable(0f) }

            LaunchedEffect(piece.id, dealVersion) {
                dealOffsetY.snapTo(16f)
                dealScale.snapTo(0.7f)
                dealAlpha.snapTo(0f)
                dealOffsetY.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            }
            LaunchedEffect(piece.id, dealVersion) {
                dealScale.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            }
            LaunchedEffect(piece.id, dealVersion) {
                dealAlpha.animateTo(1f, tween(240))
            }

            PieceGridVisual(
                piece = piece,
                cellSize = cellDp,
                gap = 2.dp,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        pieceOrigin = coords.positionInRoot()
                        pieceSizePx = coords.size
                    }
                    .graphicsLayer {
                        translationY = dealOffsetY.value.dp.toPx()
                        scaleX = dealScale.value
                        scaleY = dealScale.value
                        alpha = if (isDraggingSource) 0.22f else dealAlpha.value
                    }
            )
        }
    }
}

@Composable
private fun PieceGridVisual(
    piece: Piece,
    cellSize: Dp,
    gap: Dp,
    modifier: Modifier = Modifier
) {
    val bounds = remember(piece.id) { BloxGridEngine.shapeBounds(piece.cells) }
    val filledSet = remember(piece.id) { piece.cells.toSet() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        for (r in 0 until bounds.height) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until bounds.width) {
                    if (filledSet.contains(com.example.game.CellPos(r, c))) {
                        BlockCellVisual(
                            colorIndex = piece.color,
                            modifier = Modifier.size(cellSize)
                        )
                    } else {
                        Spacer(modifier = Modifier.size(cellSize))
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingScoreItem(
    event: FloatingScore,
    stepPx: Float
) {
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        progress.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }

    val t = progress.value
    val alpha = when {
        t < 0.18f -> t / 0.18f
        else -> (1f - (t - 0.18f) / 0.82f).coerceIn(0f, 1f)
    }
    val scale = if (t < 0.18f) 0.7f + (t / 0.18f) * 0.45f else 1.15f - (t - 0.18f) * 0.15f
    val riseDp = (-52f * t)
    val baseX = ((event.col + 0.2f) * stepPx).roundToInt()
    val baseY = (event.row * stepPx).roundToInt()

    Text(
        text = "+${event.gained}",
        style = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
            color = BloxColors.Gold,
            shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 8f)
        ),
        modifier = Modifier
            .offset { IntOffset(baseX, baseY) }
            .graphicsLayer {
                translationY = riseDp.dp.toPx()
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
    )
}

@Composable
private fun ComboBannerItem(
    event: ComboBannerEvent,
    modifier: Modifier = Modifier
) {
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }

    val t = progress.value
    val alpha = when {
        t < 0.2f -> t / 0.2f
        t < 0.75f -> 1f
        else -> (1f - (t - 0.75f) / 0.25f).coerceIn(0f, 1f)
    }
    val scale = when {
        t < 0.2f -> 0.5f + (t / 0.2f) * 0.62f
        t < 0.4f -> 1.12f - ((t - 0.2f) / 0.2f) * 0.12f
        else -> 1f
    }

    Text(
        text = event.text,
        style = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 32.sp,
            color = Color.White,
            shadow = Shadow(color = Color.Black.copy(alpha = 0.75f), offset = Offset(0f, 3f), blurRadius = 14f)
        ),
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
            if (t > 0.75f) {
                translationY = -22.dp.toPx() * ((t - 0.75f) / 0.25f)
            }
        }
    )
}

@Composable
private fun ModalBackdrop(content: @Composable () -> Unit) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(240))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB805050C))
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val evt = awaitPointerEvent()
                        evt.changes.forEach { it.consume() }
                    }
                }
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .shadow(24.dp, shape)
                .clip(shape)
                .background(Brush.linearGradient(listOf(BloxColors.ModalTop, BloxColors.ModalBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

@Composable
private fun LevelWinModal(
    modal: GameModal.LevelWin,
    strings: GameStrings,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMenu: () -> Unit
) {
    ModalBackdrop {
        Text(
            text = strings.levelComplete,
            color = BloxColors.TextPrimary,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 1..3) {
                val earned = i <= modal.stars
                val starScale = remember { Animatable(if (earned) 0f else 1f) }
                LaunchedEffect(earned) {
                    if (earned) {
                        delay((i - 1) * 160L)
                        starScale.animateTo(1.3f, tween(240))
                        starScale.animateTo(1f, tween(160))
                    }
                }
                Text(
                    text = "★",
                    color = if (earned) BloxColors.Gold else BloxColors.StarInactive,
                    fontSize = 40.sp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = starScale.value
                        scaleY = starScale.value
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.score,
            color = BloxColors.TextDim,
            fontFamily = OutfitFontFamily,
            fontSize = 14.5.sp
        )
        Text(
            text = modal.score.toString(),
            color = BloxColors.Gold,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 44.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        BloxButton(
            onClick = onNextLevel,
            style = BloxButtonStyle.GREEN,
            modifier = Modifier.testTag("win_next_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
            Text(
                text = strings.nextLevel,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        BloxButton(
            onClick = onReplay,
            style = BloxButtonStyle.GHOST,
            modifier = Modifier.testTag("win_replay_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BloxColors.TextPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = strings.replay,
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        BloxButton(
            onClick = onMenu,
            style = BloxButtonStyle.GHOST,
            modifier = Modifier.testTag("win_menu_button")
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = BloxColors.TextPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = strings.menu,
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun LevelFailModal(
    modal: GameModal.LevelFail,
    strings: GameStrings,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    ModalBackdrop {
        Text(
            text = strings.levelFailed,
            color = BloxColors.TextPrimary,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.failSubFormatter(modal.need, modal.got, modal.isScore),
            color = BloxColors.TextDim,
            fontFamily = OutfitFontFamily,
            fontSize = 14.5.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = modal.score.toString(),
            color = BloxColors.Gold,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 44.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        BloxButton(
            onClick = onRetry,
            style = BloxButtonStyle.PRIMARY,
            modifier = Modifier.testTag("fail_retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
            Text(
                text = strings.retry,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        BloxButton(
            onClick = onMenu,
            style = BloxButtonStyle.GHOST,
            modifier = Modifier.testTag("fail_menu_button")
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = BloxColors.TextPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = strings.menu,
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun EndlessOverModal(
    modal: GameModal.EndlessOver,
    strings: GameStrings,
    onPlayAgain: () -> Unit,
    onMenu: () -> Unit
) {
    ModalBackdrop {
        Text(
            text = strings.gameOver,
            color = BloxColors.TextPrimary,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${strings.score} · ${strings.bestShort}: ${modal.best}",
            color = BloxColors.TextDim,
            fontFamily = OutfitFontFamily,
            fontSize = 14.5.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = modal.score.toString(),
            color = BloxColors.Gold,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 44.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        BloxButton(
            onClick = onPlayAgain,
            style = BloxButtonStyle.GREEN,
            modifier = Modifier.testTag("over_retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
            Text(
                text = strings.playAgain,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        BloxButton(
            onClick = onMenu,
            style = BloxButtonStyle.GHOST,
            modifier = Modifier.testTag("over_menu_button")
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = BloxColors.TextPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = strings.menu,
                color = BloxColors.TextPrimary,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
