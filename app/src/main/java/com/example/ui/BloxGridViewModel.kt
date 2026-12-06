package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynth
import com.example.data.BloxPreferences
import com.example.game.BloxGridEngine
import com.example.game.BloxGridEngine.toImmutable
import com.example.game.BloxGridEngine.toMutableGrid
import com.example.game.GameMode
import com.example.game.GoalType
import com.example.game.GRID_SIZE
import com.example.game.LevelDef
import com.example.game.Piece
import com.example.game.TOTAL_LEVELS
import com.example.i18n.AppLanguage
import com.example.i18n.Strings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GameModal {
    data object None : GameModal
    data class LevelWin(val score: Int, val stars: Int, val hasNext: Boolean) : GameModal
    data class LevelFail(val score: Int, val need: Int, val got: Int, val isScore: Boolean) : GameModal
    data class EndlessOver(val score: Int, val best: Int) : GameModal
}

data class FloatingScore(
    val id: Long,
    val row: Int,
    val col: Int,
    val gained: Int
)

data class ComboBannerEvent(
    val id: Long,
    val text: String
)

data class BloxUiState(
    val bestScore: Int = 0,
    val unlockedLevel: Int = 1,
    val stars: Map<Int, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.EN,
    val mode: GameMode = GameMode.ENDLESS,
    val level: Int = 1,
    val levelDef: LevelDef? = null,
    val grid: List<List<Int?>> = BloxGridEngine.emptyGrid(),
    val tray: List<Piece?> = listOf(null, null, null),
    val dealVersion: Int = 0,
    val score: Int = 0,
    val lines: Int = 0,
    val streak: Int = 0,
    val goalHit: Boolean = false,
    val isOver: Boolean = false,
    val isBusy: Boolean = false,
    val popCells: Set<Int> = emptySet(),
    val clearingCells: Set<Int> = emptySet(),
    val floatingScores: List<FloatingScore> = emptyList(),
    val comboBanners: List<ComboBannerEvent> = emptyList(),
    val confettiBurstId: Long = 0L,
    val confettiCount: Int = 0,
    val toastMessage: String? = null,
    val modal: GameModal = GameModal.None
)

class BloxGridViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = BloxPreferences(application)
    val sfx = SoundSynth()

    private val _state = MutableStateFlow(
        BloxUiState(
            bestScore = prefs.getBest(),
            unlockedLevel = prefs.getUnlocked(),
            stars = prefs.getStars(),
            soundEnabled = prefs.isSoundEnabled(),
            language = prefs.getLanguage()
        )
    )
    val state: StateFlow<BloxUiState> = _state.asStateFlow()

    private var eventId = 1L
    private var toastJob: Job? = null
    private var moveJob: Job? = null

    init {
        sfx.enabled = _state.value.soundEnabled
    }

    fun toggleSound() {
        val next = !_state.value.soundEnabled
        sfx.enabled = next
        prefs.setSoundEnabled(next)
        _state.update { it.copy(soundEnabled = next) }
        if (next) sfx.click()
    }

    fun toggleLanguage() {
        val next = if (_state.value.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        prefs.setLanguage(next)
        _state.update { it.copy(language = next) }
        sfx.click()
    }

    fun startGame(mode: GameMode, level: Int = 1) {
        moveJob?.cancel()
        val def = if (mode == GameMode.LEVEL) BloxGridEngine.levelDef(level) else null
        val initialGrid = if (mode == GameMode.LEVEL) {
            BloxGridEngine.prefillGrid(def!!.pattern, level)
        } else {
            BloxGridEngine.emptyGrid()
        }
        val tier = def?.tier ?: 2
        val initialTray = BloxGridEngine.dealTray(initialGrid, tier)

        _state.update {
            it.copy(
                mode = mode,
                level = level,
                levelDef = def,
                grid = initialGrid,
                tray = initialTray,
                dealVersion = it.dealVersion + 1,
                score = 0,
                lines = 0,
                streak = 0,
                goalHit = false,
                isOver = false,
                isBusy = false,
                popCells = emptySet(),
                clearingCells = emptySet(),
                floatingScores = emptyList(),
                comboBanners = emptyList(),
                modal = GameModal.None
            )
        }
    }

    fun dismissModal() {
        _state.update { it.copy(modal = GameModal.None) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2400L)
            _state.update { it.copy(toastMessage = null) }
        }
    }

    fun placePiece(trayIndex: Int, r0: Int, c0: Int) {
        val current = _state.value
        if (current.isOver || current.isBusy) return
        val piece = current.tray.getOrNull(trayIndex) ?: return
        if (!BloxGridEngine.canPlace(current.grid, piece.cells, r0, c0)) {
            sfx.invalid()
            return
        }

        val mutableGrid = current.grid.toMutableGrid()
        BloxGridEngine.placeCells(mutableGrid, piece.cells, r0, c0, piece.color)
        val gridAfterPlace = mutableGrid.toImmutable()

        val nextTray = current.tray.toMutableList().apply { set(trayIndex, null) }
        val popSet = piece.cells.map { (dr, dc) -> (r0 + dr) * GRID_SIZE + (c0 + dc) }.toSet()

        val lines = BloxGridEngine.findFullLines(gridAfterPlace)
        val nextStreak = if (lines.count > 0) current.streak + 1 else 0
        val gained = BloxGridEngine.placementScore(piece.cells.size, lines.count, nextStreak)
        val nextScore = current.score + gained
        val nextLines = current.lines + lines.count

        val strings = Strings.forLang(current.language)
        val floatEvt = FloatingScore(id = eventId++, row = r0, col = c0, gained = gained)
        val bannerEvt = when {
            lines.count >= 2 -> ComboBannerEvent(id = eventId++, text = "${strings.combo} x${lines.count}!")
            lines.count > 0 && nextStreak >= 2 -> ComboBannerEvent(id = eventId++, text = "${strings.streak} x$nextStreak!")
            else -> null
        }

        sfx.place()
        if (lines.count > 0) {
            sfx.clear(lines.count)
        }

        _state.update {
            it.copy(
                isBusy = true,
                grid = gridAfterPlace,
                tray = nextTray,
                score = nextScore,
                lines = nextLines,
                streak = nextStreak,
                popCells = popSet,
                clearingCells = if (lines.count > 0) lines.clearedIndices else emptySet(),
                floatingScores = it.floatingScores + floatEvt,
                comboBanners = if (bannerEvt != null) it.comboBanners + bannerEvt else it.comboBanners
            )
        }

        // Schedule cleanup of ephemeral floating labels
        viewModelScope.launch {
            delay(1000L)
            _state.update { state ->
                state.copy(floatingScores = state.floatingScores.filterNot { it.id == floatEvt.id })
            }
        }
        if (bannerEvt != null) {
            viewModelScope.launch {
                delay(1100L)
                _state.update { state ->
                    state.copy(comboBanners = state.comboBanners.filterNot { it.id == bannerEvt.id })
                }
            }
        }

        moveJob?.cancel()
        moveJob = viewModelScope.launch {
            if (lines.count > 0) {
                delay(300L)
                val clearedGrid = _state.value.grid.toMutableGrid()
                BloxGridEngine.clearLines(clearedGrid, lines)
                _state.update {
                    it.copy(
                        grid = clearedGrid.toImmutable(),
                        clearingCells = emptySet(),
                        popCells = emptySet()
                    )
                }
            } else {
                delay(60L)
                _state.update { it.copy(popCells = emptySet()) }
            }
            afterMove()
        }
    }

    private fun afterMove() {
        val cur = _state.value
        var updatedTray = cur.tray
        var updatedDealVersion = cur.dealVersion
        if (updatedTray.all { it == null }) {
            val tier = if (cur.mode == GameMode.LEVEL && cur.levelDef != null) cur.levelDef.tier else 2
            updatedTray = BloxGridEngine.dealTray(cur.grid, tier)
            updatedDealVersion += 1
        }

        var goalHit = cur.goalHit
        var burstId = cur.confettiBurstId
        var burstCount = cur.confettiCount
        if (cur.mode == GameMode.LEVEL && cur.levelDef != null && !goalHit) {
            val met = if (cur.levelDef.goalType == GoalType.SCORE) {
                cur.score >= cur.levelDef.scoreTarget
            } else {
                cur.lines >= cur.levelDef.linesTarget
            }
            if (met) {
                goalHit = true
                showToast(Strings.forLang(cur.language).goalReached)
                sfx.clear(2)
                burstId = eventId++
                burstCount = 24
            }
        }

        _state.update {
            it.copy(
                isBusy = false,
                tray = updatedTray,
                dealVersion = updatedDealVersion,
                goalHit = goalHit,
                confettiBurstId = burstId,
                confettiCount = burstCount
            )
        }

        if (!BloxGridEngine.anyPieceFits(cur.grid, updatedTray)) {
            endGame()
        }
    }

    private fun endGame() {
        val cur = _state.value
        if (cur.mode == GameMode.ENDLESS) {
            val isBest = cur.score > cur.bestScore
            val nextBest = if (isBest) cur.score else cur.bestScore
            if (isBest) {
                prefs.setBest(nextBest)
            }
            _state.update {
                it.copy(
                    isOver = true,
                    bestScore = nextBest,
                    modal = GameModal.EndlessOver(score = cur.score, best = nextBest)
                )
            }
            sfx.over()
            if (isBest) {
                viewModelScope.launch {
                    delay(350L)
                    showToast(Strings.forLang(_state.value.language).newBest)
                }
            }
        } else {
            val def = cur.levelDef ?: return
            val st = BloxGridEngine.starsFor(def, cur.score, cur.lines)
            if (st > 0) {
                val nextStars = cur.stars.toMutableMap()
                nextStars[def.number] = maxOf(nextStars[def.number] ?: 0, st)
                prefs.setStars(nextStars)

                var nextUnlocked = cur.unlockedLevel
                if (def.number >= cur.unlockedLevel && def.number < TOTAL_LEVELS) {
                    nextUnlocked = def.number + 1
                    prefs.setUnlocked(nextUnlocked)
                }

                _state.update {
                    it.copy(
                        isOver = true,
                        stars = nextStars,
                        unlockedLevel = nextUnlocked,
                        confettiBurstId = eventId++,
                        confettiCount = 50,
                        modal = GameModal.LevelWin(
                            score = cur.score,
                            stars = st,
                            hasNext = def.number < TOTAL_LEVELS
                        )
                    )
                }
                sfx.win()
            } else {
                val isScore = def.goalType == GoalType.SCORE
                val got = if (isScore) cur.score else cur.lines
                val need = if (isScore) def.scoreTarget else def.linesTarget
                _state.update {
                    it.copy(
                        isOver = true,
                        modal = GameModal.LevelFail(
                            score = cur.score,
                            need = need,
                            got = got,
                            isScore = isScore
                        )
                    )
                }
                sfx.over()
            }
        }
    }
}
