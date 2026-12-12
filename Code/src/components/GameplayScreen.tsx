import React, { useEffect, useState } from 'react';
import { HelpCircle, Lightbulb, Pause, RotateCcw, Undo2 } from 'lucide-react';
import { GameSession, countBloomed } from '../game/gameSession';
import { GridPoint, LoopValidationResult } from '../types/game';
import { GardenBoardCanvas } from './GardenBoardCanvas';

interface GameplayScreenProps {
  session: GameSession;
  totalLevels: number;
  paused: boolean;
  onPause: () => void;
  onOpenGuide: () => void;
  onUndo: () => void;
  onRestart: () => void;
  onSubmitLoop: (points: GridPoint[]) => LoopValidationResult;
}

export const GameplayScreen: React.FC<GameplayScreenProps> = ({
  session,
  totalLevels,
  paused,
  onPause,
  onOpenGuide,
  onUndo,
  onRestart,
  onSubmitLoop,
}) => {
  const [feedback, setFeedback] = useState<{ text: string; isError: boolean } | null>(null);
  const [activeVineLen, setActiveVineLen] = useState(0);
  const [showHint, setShowHint] = useState(false);

  const bloomed = countBloomed(session);
  const required = session.level.requiredFlowerCount;
  const pct = Math.min(100, Math.round((bloomed / Math.max(1, required)) * 100));

  useEffect(() => {
    setFeedback(null);
    setActiveVineLen(0);
    setShowHint(false);
  }, [session.level.id]);

  // Keyboard shortcuts: Z Undo, R Restart, Esc Pause
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (paused || session.status !== 'PLAYING') return;
      if (e.key === 'Escape') {
        e.preventDefault();
        onPause();
      } else if (e.key.toLowerCase() === 'z') {
        e.preventDefault();
        onUndo();
      } else if (e.key.toLowerCase() === 'r') {
        e.preventDefault();
        onRestart();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [paused, session.status, onPause, onUndo, onRestart]);

  const handleFeedback = (message: string | null, isError = false) => {
    if (!message) {
      setFeedback(null);
    } else {
      setFeedback({ text: message, isError });
    }
  };

  const projectedVine = session.remainingVine - activeVineLen;

  return (
    <div className="flex flex-col items-center justify-between w-full h-full surface-conservatory text-[#1B3724] overflow-hidden">
      {/* Top Section: Level Header & Progress */}
      <header className="w-full max-w-lg px-4 pt-3 pb-2 shrink-0">
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2 text-xs font-semibold text-[#556E5C] tabular-nums">
              <span>
                Level {session.level.id} of {totalLevels}
              </span>
              <span aria-hidden="true">·</span>
              <span className="truncate">{session.level.chapter}</span>
            </div>
            <h1 className="font-display text-xl font-bold text-[#1B3724] truncate">
              {session.level.title}
            </h1>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={onOpenGuide}
              title="Field Guide"
              aria-label="Open field guide"
              className="inline-flex items-center justify-center w-11 h-11 rounded-xl surface-porcelain border border-[#D4C9B3] text-[#284732] hover:bg-white active:scale-95 transition-all cursor-pointer"
            >
              <HelpCircle className="w-5 h-5" />
            </button>
            <button
              type="button"
              onClick={() => setShowHint((v) => !v)}
              title="Toggle Hint"
              aria-label="Toggle puzzle hint"
              className={`inline-flex items-center justify-center w-11 h-11 rounded-xl border transition-all cursor-pointer ${
                showHint
                  ? 'btn-botanical-primary border-[#265D36] text-white'
                  : 'surface-porcelain border-[#D4C9B3] text-[#284732] hover:bg-white'
              }`}
            >
              <Lightbulb className="w-5 h-5" />
            </button>
            <button
              type="button"
              onClick={onPause}
              title="Pause (Esc)"
              aria-label="Pause game"
              className="inline-flex items-center justify-center w-11 h-11 rounded-xl surface-porcelain border border-[#D4C9B3] text-[#284732] hover:bg-white active:scale-95 transition-all cursor-pointer"
            >
              <Pause className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Objective Section */}
        <div className="mt-2.5 flex items-center justify-between gap-4 surface-porcelain border border-[#DBD1BC] rounded-2xl px-4 py-2.5">
          <div className="flex items-center gap-2.5">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="12" cy="7" r="4" fill="#E8738E" />
              <circle cx="17" cy="11" r="4" fill="#E8738E" />
              <circle cx="15" cy="17" r="4" fill="#E8738E" />
              <circle cx="9" cy="17" r="4" fill="#E8738E" />
              <circle cx="7" cy="11" r="4" fill="#E8738E" />
              <circle cx="12" cy="12" r="3" fill="#F5C443" />
            </svg>
            <div>
              <div className="text-xs font-medium text-[#566E5D]">Flowers Bloomed</div>
              <div className="text-base font-bold text-[#1B3724] tabular-nums leading-tight">
                {bloomed} / {required}
              </div>
            </div>
          </div>

          <div className="flex-1 max-w-[170px]">
            <div className="h-2.5 w-full rounded-full bg-[#E3DAC6] overflow-hidden">
              <div
                className="h-full rounded-full bg-gradient-to-r from-[#50A25E] to-[#2B703E] transition-all duration-300"
                style={{ width: `${pct}%` }}
              />
            </div>
          </div>
        </div>
      </header>

      {/* Main Board Area */}
      <main className="flex-1 w-full max-w-lg px-3 py-1 flex items-center justify-center min-h-0">
        <GardenBoardCanvas
          session={session}
          disabled={paused}
          onSubmitLoop={onSubmitLoop}
          onFeedback={handleFeedback}
          onActiveVineLengthChange={setActiveVineLen}
        />
      </main>

      {/* Bottom Controls & Resource Budgets (One-Thumb Reachable) */}
      <footer className="w-full max-w-lg px-4 pb-4 pt-1 shrink-0 space-y-2">
        {/* Contextual hint / subtle error feedback */}
        <div className="min-h-[22px] text-center px-2">
          {feedback ? (
            <p
              className={`text-xs font-semibold ${
                feedback.isError ? 'text-[#B54638]' : 'text-[#396146]'
              }`}
            >
              {feedback.text}
            </p>
          ) : showHint ? (
            <p className="text-xs font-medium text-[#2E6B40]">{session.level.hint}</p>
          ) : (
            <p className="text-xs text-[#5B7060]">
              {activeVineLen > 0
                ? `Drawing ${activeVineLen} vine · return to start peg to close`
                : session.dewdrops.some((d) => !d.collected)
                ? 'Loop buds cleanly · enclose +Dewdrops for bonus vine'
                : session.flowers.some((f) => f.requiredGroupSize !== null)
                ? 'Numbered buds need that exact flower count in their loop'
                : 'Drag along grid edges and close a loop around buds'}
            </p>
          )}
        </div>

        <div className="flex items-center justify-between gap-2 surface-porcelain border border-[#DBD1BC] rounded-2xl p-2.5">
          {/* Resource Counters */}
          <div className="flex items-center gap-4 pl-2">
            <div>
              <div className="text-[11px] font-medium text-[#5A7060]">Loops</div>
              <div className="text-lg font-bold text-[#1B3724] tabular-nums leading-tight">
                {session.remainingLoops}
              </div>
            </div>

            <div className="w-px h-8 bg-[#DDD4C1]" />

            <div>
              <div className="text-[11px] font-medium text-[#5A7060]">Vine Budget</div>
              <div
                className={`text-lg font-bold tabular-nums leading-tight ${
                  projectedVine < 0 ? 'text-[#B54638]' : 'text-[#1B3724]'
                }`}
              >
                {session.remainingVine}
                {activeVineLen > 0 && (
                  <span
                    className={`ml-1 text-xs font-semibold ${
                      projectedVine < 0 ? 'text-[#B54638]' : 'text-[#3E7E50]'
                    }`}
                  >
                    (-{activeVineLen})
                  </span>
                )}
              </div>
            </div>
          </div>

          {/* Undo & Restart Buttons */}
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={onUndo}
              disabled={session.undoStack.length === 0}
              title="Undo (Z)"
              className="inline-flex items-center justify-center gap-1.5 min-h-[44px] px-3.5 rounded-xl border border-[#D4C9B3] bg-[#F7F1E3] text-xs sm:text-sm font-semibold text-[#24412D] hover:bg-white disabled:opacity-40 disabled:cursor-not-allowed active:scale-95 transition-all whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Undo2 className="w-4 h-4" />
              <span>Undo</span>
            </button>

            <button
              type="button"
              onClick={onRestart}
              title="Restart (R)"
              className="inline-flex items-center justify-center gap-1.5 min-h-[44px] px-3.5 rounded-xl border border-[#D4C9B3] bg-[#F7F1E3] text-xs sm:text-sm font-semibold text-[#24412D] hover:bg-white active:scale-95 transition-all whitespace-nowrap shrink-0 cursor-pointer"
            >
              <RotateCcw className="w-4 h-4" />
              <span>Restart</span>
            </button>
          </div>
        </div>
      </footer>
    </div>
  );
};
