package com.example.i18n

enum class AppLanguage(val code: String, val toggleButtonLabel: String) {
    EN("en", "বাংলা"),
    BN("bn", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == "bn") BN else EN
    }
}

data class GameStrings(
    val tagline: String,
    val levels: String,
    val endless: String,
    val bestScore: String,
    val bestShort: String,
    val by: String,
    val chooseLevel: String,
    val score: String,
    val hint: String,
    val levelComplete: String,
    val nextLevel: String,
    val replay: String,
    val menu: String,
    val levelFailed: String,
    val retry: String,
    val gameOver: String,
    val playAgain: String,
    val levelWord: String,
    val goalScore: String,
    val goalLines: String,
    val combo: String,
    val streak: String,
    val goalReached: String,
    val newBest: String,
    val linesWord: String,
    val failSubFormatter: (need: Int, got: Int, isScore: Boolean) -> String
)

object Strings {
    private val EN = GameStrings(
        tagline = "Block Puzzle",
        levels = "Levels",
        endless = "Endless",
        bestScore = "Best score",
        bestShort = "Best",
        by = "by",
        chooseLevel = "Choose a level",
        score = "Score",
        hint = "Drag a block onto the board. Fill a row or column to clear it!",
        levelComplete = "Level Complete!",
        nextLevel = "Next Level",
        replay = "Replay",
        menu = "Menu",
        levelFailed = "Level Failed",
        retry = "Try Again",
        gameOver = "Game Over",
        playAgain = "Play Again",
        levelWord = "Level",
        goalScore = "Reach the score",
        goalLines = "Clear the lines",
        combo = "Combo",
        streak = "Streak",
        goalReached = "Goal reached! Keep playing for more stars ⭐",
        newBest = "New best score! 🎉",
        linesWord = "lines",
        failSubFormatter = { need, got, isScore ->
            "You needed $need${if (isScore) "" else " lines"} but got $got."
        }
    )

    private val BN = GameStrings(
        tagline = "ব্লক পাজল",
        levels = "লেভেল",
        endless = "এন্ডলেস",
        bestScore = "সেরা স্কোর",
        bestShort = "সেরা",
        by = "তৈরি করেছেন",
        chooseLevel = "লেভেল বেছে নাও",
        score = "স্কোর",
        hint = "ব্লক টেনে বোর্ডে বসাও। এক সারি বা কলাম ভরলেই ক্লিয়ার!",
        levelComplete = "লেভেল শেষ!",
        nextLevel = "পরের লেভেল",
        replay = "আবার খেলো",
        menu = "মেনু",
        levelFailed = "লেভেল ফেল",
        retry = "আবার চেষ্টা করো",
        gameOver = "গেম ওভার",
        playAgain = "আবার খেলো",
        levelWord = "লেভেল",
        goalScore = "স্কোর পৌঁছাও",
        goalLines = "লাইন ক্লিয়ার করো",
        combo = "কম্বো",
        streak = "স্ট্রিক",
        goalReached = "লক্ষ্য পূরণ! আরও স্টারের জন্য খেলতে থাকো ⭐",
        newBest = "নতুন সেরা স্কোর! 🎉",
        linesWord = "লাইন",
        failSubFormatter = { need, got, isScore ->
            "দরকার ছিল $need${if (isScore) "" else " লাইন"}, পেয়েছো $got।"
        }
    )

    fun forLang(lang: AppLanguage): GameStrings = when (lang) {
        AppLanguage.EN -> EN
        AppLanguage.BN -> BN
    }
}
