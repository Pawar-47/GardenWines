/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useCallback, useEffect, useRef, useState } from 'react';
import { soundManager } from './audio/soundManager';
import {
  FailureModal,
  HowToPlayModal,
  PauseModal,
  SettingsModal,
  VictoryModal,
} from './components/GameModals';
import { GameplayScreen } from './components/GameplayScreen';
import { LevelSelection } from './components/LevelSelection';
import { MainMenu } from './components/MainMenu';
import {
  GameSession,
  countBloomed,
  createSession,
  submitLoop,
  undoLastMove,
} from './game/gameSession';
import { LEVELS } from './levels/levelData';
import {
  loadProgress,
  recordLevelCompletion,
  saveProgress,
} from './progression/progressManager';
import { GridPoint, LoopValidationResult, PlayerProgress, ScreenState } from './types/game';

export default function App() {
  const [progress, setProgress] = useState<PlayerProgress>(() => loadProgress());
  const [screen, setScreen] = useState<ScreenState>('MAIN_MENU');
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [showGuideModal, setShowGuideModal] = useState(false);
  const [session, setSession] = useState<GameSession>(() => createSession(LEVELS[0]));

  const endTimerRef = useRef<number | null>(null);

  // Sync sound manager settings on mount & updates
  useEffect(() => {
    soundManager.setSoundEnabled(progress.soundEnabled);
    soundManager.setMusicEnabled(progress.musicEnabled);
  }, [progress.soundEnabled, progress.musicEnabled]);

  useEffect(() => {
    return () => {
      if (endTimerRef.current !== null) {
        window.clearTimeout(endTimerRef.current);
      }
      soundManager.stopAmbientMusic();
    };
  }, []);

  const clearEndTimer = () => {
    if (endTimerRef.current !== null) {
      window.clearTimeout(endTimerRef.current);
      endTimerRef.current = null;
    }
  };

  const startLevel = useCallback((levelId: number) => {
    clearEndTimer();
    const level = LEVELS.find((l) => l.id === levelId) ?? LEVELS[0];
    setSession(createSession(level));
    setScreen('PLAYING');
  }, []);

  const handlePlayFromMenu = useCallback(() => {
    soundManager.playButtonClick();
    startLevel(progress.highestUnlockedLevel);
  }, [progress.highestUnlockedLevel, startLevel]);

  const handleToggleSound = useCallback(() => {
    setProgress((prev) => {
      const next = { ...prev, soundEnabled: !prev.soundEnabled };
      saveProgress(next);
      soundManager.setSoundEnabled(next.soundEnabled);
      if (next.soundEnabled) soundManager.playButtonClick();
      return next;
    });
  }, []);

  const handleToggleMusic = useCallback(() => {
    soundManager.playButtonClick();
    setProgress((prev) => {
      const next = { ...prev, musicEnabled: !prev.musicEnabled };
      saveProgress(next);
      soundManager.setMusicEnabled(next.musicEnabled);
      return next;
    });
  }, []);

  const handleSubmitLoop = useCallback(
    (points: GridPoint[]): LoopValidationResult => {
      const outcome = submitLoop(session, points);
      if (!outcome.validation.valid) {
        return outcome.validation;
      }

      soundManager.playCloseLoop();
      soundManager.playFlowerBloom(outcome.newlyBloomed.length);
      if (outcome.vineBonusGained > 0) {
        soundManager.playDewdropCollect();
      }
      setSession(outcome.session);

      if (outcome.session.status === 'VICTORY') {
        const stars = outcome.session.starsEarned;
        setProgress((prev) =>
          recordLevelCompletion(
            prev,
            outcome.session.level.id,
            LEVELS.length,
            stars,
            outcome.session.remainingVine,
            outcome.session.remainingLoops
          )
        );
        clearEndTimer();
        endTimerRef.current = window.setTimeout(() => {
          soundManager.playVictory();
          setScreen('VICTORY');
        }, 620);
      } else if (outcome.session.status === 'FAILURE') {
        clearEndTimer();
        endTimerRef.current = window.setTimeout(() => {
          soundManager.playFailure();
          setScreen('FAILURE');
        }, 420);
      }

      return outcome.validation;
    },
    [session]
  );

  const handleUndo = useCallback(() => {
    clearEndTimer();
    soundManager.playButtonClick();
    setSession((prev) => undoLastMove(prev));
  }, []);

  const handleRestart = useCallback(() => {
    clearEndTimer();
    soundManager.playButtonClick();
    setSession((prev) => createSession(prev.level));
    setScreen('PLAYING');
  }, []);

  const hasNextLevel = session.level.id < LEVELS.length;

  return (
    <div className="w-full h-full overflow-hidden bg-[#F6F1E6]">
      {screen === 'MAIN_MENU' && (
        <MainMenu
          highestUnlockedLevel={progress.highestUnlockedLevel}
          onPlay={handlePlayFromMenu}
          onSelectLevel={() => {
            soundManager.playButtonClick();
            setScreen('LEVEL_SELECT');
          }}
          onOpenGuide={() => {
            soundManager.playButtonClick();
            setShowGuideModal(true);
          }}
          onOpenSettings={() => {
            soundManager.playButtonClick();
            setShowSettingsModal(true);
          }}
        />
      )}

      {screen === 'LEVEL_SELECT' && (
        <LevelSelection
          levels={LEVELS}
          progress={progress}
          onSelectLevel={(id) => {
            soundManager.playButtonClick();
            startLevel(id);
          }}
          onBack={() => {
            soundManager.playButtonClick();
            setScreen('MAIN_MENU');
          }}
        />
      )}

      {(screen === 'PLAYING' ||
        screen === 'PAUSED' ||
        screen === 'VICTORY' ||
        screen === 'FAILURE') && (
        <GameplayScreen
          session={session}
          totalLevels={LEVELS.length}
          paused={screen !== 'PLAYING' || showGuideModal}
          onPause={() => {
            soundManager.playButtonClick();
            setScreen('PAUSED');
          }}
          onOpenGuide={() => {
            soundManager.playButtonClick();
            setShowGuideModal(true);
          }}
          onUndo={handleUndo}
          onRestart={handleRestart}
          onSubmitLoop={handleSubmitLoop}
        />
      )}

      {showGuideModal && (
        <HowToPlayModal
          onClose={() => {
            soundManager.playButtonClick();
            setShowGuideModal(false);
          }}
        />
      )}

      {showSettingsModal && (
        <SettingsModal
          soundEnabled={progress.soundEnabled}
          musicEnabled={progress.musicEnabled}
          onToggleSound={handleToggleSound}
          onToggleMusic={handleToggleMusic}
          onClose={() => {
            soundManager.playButtonClick();
            setShowSettingsModal(false);
          }}
        />
      )}

      {screen === 'PAUSED' && (
        <PauseModal
          levelNumber={session.level.id}
          levelTitle={session.level.title}
          soundEnabled={progress.soundEnabled}
          musicEnabled={progress.musicEnabled}
          onToggleSound={handleToggleSound}
          onToggleMusic={handleToggleMusic}
          onResume={() => {
            soundManager.playButtonClick();
            setScreen('PLAYING');
          }}
          onRestart={handleRestart}
          onLevelSelect={() => {
            clearEndTimer();
            soundManager.playButtonClick();
            setScreen('LEVEL_SELECT');
          }}
        />
      )}

      {screen === 'VICTORY' && (
        <VictoryModal
          levelNumber={session.level.id}
          levelTitle={session.level.title}
          bloomedCount={countBloomed(session)}
          loopsRemaining={session.remainingLoops}
          vineRemaining={session.remainingVine}
          stars={session.starsEarned}
          hasNextLevel={hasNextLevel}
          onNextLevel={() => {
            soundManager.playButtonClick();
            startLevel(session.level.id + 1);
          }}
          onReplay={handleRestart}
          onLevelSelect={() => {
            soundManager.playButtonClick();
            setScreen('LEVEL_SELECT');
          }}
        />
      )}

      {screen === 'FAILURE' && (
        <FailureModal
          levelNumber={session.level.id}
          bloomedCount={countBloomed(session)}
          requiredCount={session.level.requiredFlowerCount}
          reasonText={
            session.remainingLoops <= 0
              ? 'You used all available loops for this garden.'
              : 'Not enough vine length remains to close another loop.'
          }
          onRetry={handleRestart}
          onLevelSelect={() => {
            soundManager.playButtonClick();
            setScreen('LEVEL_SELECT');
          }}
        />
      )}
    </div>
  );
}
