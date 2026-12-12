package com.bloombound

import android.app.Dialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.bloombound.audio.SoundManager
import com.bloombound.board.GridPoint
import com.bloombound.drawing.LoopValidationResult
import com.bloombound.game.GameController
import com.bloombound.game.GameSession
import com.bloombound.game.ScreenState
import com.bloombound.gameplay.Booster
import com.bloombound.ui.GardenCollectionDialog
import com.bloombound.levels.LevelRepository
import com.bloombound.progression.ProgressManager
import com.bloombound.ui.GameplayView
import com.bloombound.ui.HowToPlayDialog
import com.bloombound.ui.LevelSelectionView
import com.bloombound.ui.MainMenuView
import com.bloombound.ui.PauseDialog
import com.bloombound.ui.ResultDialog
import com.bloombound.ui.SettingsDialog

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var progressManager: ProgressManager
    private lateinit var soundManager: SoundManager
    private lateinit var gameController: GameController

    private lateinit var mainMenuView: MainMenuView
    private lateinit var levelSelectionView: LevelSelectionView
    private lateinit var gameplayView: GameplayView

    private var screenState: ScreenState = ScreenState.MAIN_MENU
    private var activeDialog: Dialog? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingEndRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        progressManager = ProgressManager(this)
        soundManager = SoundManager().apply {
            soundEnabled = progressManager.soundEnabled
            setMusicEnabled(progressManager.musicEnabled)
        }
        gameController = GameController(LevelRepository.getLevel(progressManager.highestUnlockedLevel))

        rootContainer = FrameLayout(this)
        setContentView(rootContainer)

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        mainMenuView = MainMenuView(
            context = this,
            onPlayClick = {
                soundManager.playButtonClick()
                startLevel(progressManager.highestUnlockedLevel)
            },
            onLevelSelectClick = {
                soundManager.playButtonClick()
                showLevelSelection()
            },
            onGuideClick = {
                soundManager.playButtonClick()
                showFieldGuide()
            },
            onCollectionClick = {
                soundManager.playButtonClick()
                showGardenCollection()
            },
            onSettingsClick = {
                soundManager.playButtonClick()
                showSettings()
            }
        )

        levelSelectionView = LevelSelectionView(
            context = this,
            levels = LevelRepository.levels,
            progressManager = progressManager,
            onSelectLevel = { levelId ->
                soundManager.playButtonClick()
                startLevel(levelId)
            },
            onBack = {
                soundManager.playButtonClick()
                showMainMenu()
            }
        )

        gameplayView = GameplayView(
            context = this,
            soundManager = soundManager,
            onPauseClick = {
                soundManager.playButtonClick()
                showPause()
            },
            onGuideClick = {
                soundManager.playButtonClick()
                showFieldGuide()
            },
            onUndoClick = {
                soundManager.playButtonClick()
                if (gameController.undo()) {
                    gameplayView.bindSession(gameController.session, LevelRepository.levels.size)
                }
            },
            onRestartClick = {
                soundManager.playButtonClick()
                cancelPendingEnd()
                gameController.restartLevel()
                gameplayView.bindSession(gameController.session, LevelRepository.levels.size)
                screenState = ScreenState.PLAYING
            },
            onLoopSubmitted = { pts -> handleLoopSubmission(pts) },
            onBooster = { booster -> handleBooster(booster) }
        ).apply {
            hapticsEnabled = progressManager.hapticsEnabled
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (screenState) {
                    ScreenState.PLAYING, ScreenState.DRAWING_IN_PROGRESS -> showPause()
                    ScreenState.LEVEL_SELECTION -> showMainMenu()
                    ScreenState.PAUSED -> activeDialog?.cancel()
                    else -> finish()
                }
            }
        })

        showMainMenu()
    }

    private fun switchToView(view: View) {
        rootContainer.removeAllViews()
        view.alpha = 0f
        rootContainer.addView(view)
        view.animate().alpha(1f).setDuration(170L).start()
    }

    private fun showMainMenu() {
        cancelPendingEnd()
        dismissDialog()
        screenState = ScreenState.MAIN_MENU
        mainMenuView.updateHighestUnlocked(progressManager.highestUnlockedLevel)
        switchToView(mainMenuView)
    }

    private fun showLevelSelection() {
        cancelPendingEnd()
        dismissDialog()
        screenState = ScreenState.LEVEL_SELECTION
        levelSelectionView.refresh()
        switchToView(levelSelectionView)
    }

    private fun startLevel(levelId: Int) {
        cancelPendingEnd()
        dismissDialog()
        val level = LevelRepository.getLevel(levelId)
        gameController.startLevel(level)
        screenState = ScreenState.PLAYING
        switchToView(gameplayView)
        gameplayView.bindSession(gameController.session, LevelRepository.levels.size)
    }

    private fun handleLoopSubmission(points: List<GridPoint>): LoopValidationResult {
        val outcome = gameController.submitLoop(points)
        if (!outcome.validation.valid) {
            return outcome.validation
        }

        soundManager.playCloseLoop()
        soundManager.playFlowerBloom(outcome.newlyBloomedCount)
        if (outcome.vineBonusGained > 0) {
            soundManager.playDewdropCollect()
        }
        gameplayView.bindSession(outcome.session, LevelRepository.levels.size)
        gameplayView.highlightHint(null)
        gameplayView.celebrateCombo(outcome.comboLabel, outcome.comboCount)
        if (outcome.chainEvents.isNotEmpty()) {
            gameplayView.showMessage(outcome.chainEvents.first(), false)
            soundManager.playDewdropCollect()
        }
        if (outcome.chargeEarned) {
            gameplayView.showMessage("Pollen meter full · one garden charge earned", false)
            soundManager.playDewdropCollect()
        }

        when (outcome.session.status) {
            GameSession.SessionOutcome.VICTORY -> {
                progressManager.recordLevelWin(
                    outcome.session.level.id,
                    LevelRepository.levels.size,
                    outcome.session.starsEarned
                )
                scheduleEndModal(620L) {
                    soundManager.playVictory()
                    showVictoryDialog(outcome.session)
                }
            }
            GameSession.SessionOutcome.FAILURE -> {
                scheduleEndModal(420L) {
                    soundManager.playFailure()
                    showFailureDialog(outcome.session)
                }
            }
            GameSession.SessionOutcome.ACTIVE -> Unit
        }
        return outcome.validation
    }

    private fun showGardenCollection() {
        GardenCollectionDialog(this, progressManager, LevelRepository.levels).show()
    }

    private fun handleBooster(booster: Booster) {
        soundManager.playButtonClick()
        val result = gameController.useBooster(booster)
        gameplayView.bindSession(gameController.session, LevelRepository.levels.size)
        gameplayView.showMessage(result.message, !result.success)
        gameplayView.highlightHint(result.target)
        if (result.success) {
            soundManager.playDewdropCollect()
        }
    }

    private fun showFieldGuide() {
        dismissDialog()
        activeDialog = HowToPlayDialog.show(this)
    }

    private fun showSettings() {
        dismissDialog()
        activeDialog = SettingsDialog.show(
            context = this,
            soundEnabled = progressManager.soundEnabled,
            musicEnabled = progressManager.musicEnabled,
            hapticsEnabled = progressManager.hapticsEnabled,
            onToggleSound = { enabled ->
                progressManager.soundEnabled = enabled
                soundManager.soundEnabled = enabled
                if (enabled) soundManager.playButtonClick()
            },
            onToggleMusic = { enabled ->
                progressManager.musicEnabled = enabled
                soundManager.setMusicEnabled(enabled)
            },
            onToggleHaptics = { enabled ->
                progressManager.hapticsEnabled = enabled
                gameplayView.hapticsEnabled = enabled
            }
        )
    }

    private fun showPause() {
        if (screenState != ScreenState.PLAYING) return
        dismissDialog()
        screenState = ScreenState.PAUSED
        val s = gameController.session
        activeDialog = PauseDialog.show(
            context = this,
            levelNumber = s.level.id,
            levelTitle = s.level.title,
            soundEnabled = progressManager.soundEnabled,
            musicEnabled = progressManager.musicEnabled,
            hapticsEnabled = progressManager.hapticsEnabled,
            onToggleSound = { enabled ->
                progressManager.soundEnabled = enabled
                soundManager.soundEnabled = enabled
                if (enabled) soundManager.playButtonClick()
            },
            onToggleMusic = { enabled ->
                progressManager.musicEnabled = enabled
                soundManager.setMusicEnabled(enabled)
            },
            onToggleHaptics = { enabled ->
                progressManager.hapticsEnabled = enabled
                gameplayView.hapticsEnabled = enabled
            },
            onResume = {
                soundManager.playButtonClick()
                screenState = ScreenState.PLAYING
            },
            onRestart = {
                soundManager.playButtonClick()
                gameController.restartLevel()
                gameplayView.bindSession(gameController.session, LevelRepository.levels.size)
                screenState = ScreenState.PLAYING
            },
            onLevelSelect = {
                soundManager.playButtonClick()
                showLevelSelection()
            }
        )
    }

    private fun showVictoryDialog(session: GameSession) {
        dismissDialog()
        screenState = ScreenState.VICTORY
        val total = LevelRepository.levels.size
        activeDialog = ResultDialog.showVictory(
            context = this,
            levelNumber = session.level.id,
            levelTitle = session.level.title,
            bloomedCount = session.board.bloomedCount(),
            loopsRemaining = session.remainingLoops,
            vineRemaining = session.remainingVine,
            stars = session.starsEarned,
            hasNextLevel = session.level.id < total,
            onNextLevel = {
                soundManager.playButtonClick()
                startLevel(session.level.id + 1)
            },
            onReplay = {
                soundManager.playButtonClick()
                startLevel(session.level.id)
            },
            onLevelSelect = {
                soundManager.playButtonClick()
                showLevelSelection()
            }
        )
    }

    private fun showFailureDialog(session: GameSession) {
        dismissDialog()
        screenState = ScreenState.FAILURE
        val reasonText = if (session.remainingLoops <= 0) {
            "You used all available loops for this garden."
        } else {
            "Not enough vine length remains to close another loop."
        }
        activeDialog = ResultDialog.showFailure(
            context = this,
            levelNumber = session.level.id,
            bloomedCount = session.board.bloomedCount(),
            requiredCount = session.level.requiredFlowerCount,
            reasonText = reasonText,
            onRetry = {
                soundManager.playButtonClick()
                startLevel(session.level.id)
            },
            onLevelSelect = {
                soundManager.playButtonClick()
                showLevelSelection()
            }
        )
    }

    private fun scheduleEndModal(delayMs: Long, action: () -> Unit) {
        cancelPendingEnd()
        val r = Runnable { action() }
        pendingEndRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun cancelPendingEnd() {
        pendingEndRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingEndRunnable = null
    }

    private fun dismissDialog() {
        activeDialog?.dismiss()
        activeDialog = null
    }

    override fun onPause() {
        super.onPause()
        soundManager.stopMusic()
    }

    override fun onResume() {
        super.onResume()
        if (progressManager.musicEnabled) {
            soundManager.setMusicEnabled(true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelPendingEnd()
        dismissDialog()
        soundManager.release()
    }
}
