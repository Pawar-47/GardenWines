import React from 'react';
import {
  ArrowRight,
  Grid3X3,
  Music,
  Play,
  RotateCcw,
  Star,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';

interface ModalBackdropProps {
  children: React.ReactNode;
  onDismiss?: () => void;
}

const ModalShell: React.FC<ModalBackdropProps> = ({ children, onDismiss }) => {
  React.useEffect(() => {
    if (!onDismiss) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onDismiss();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onDismiss]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-5 bg-[#152419]/50"
      role="dialog"
      aria-modal="true"
      onClick={(e) => {
        if (onDismiss && e.target === e.currentTarget) {
          onDismiss();
        }
      }}
    >
      <div className="animate-modal-enter w-full max-w-sm rounded-3xl surface-porcelain border border-[#D4C9B3] shadow-[0_24px_56px_rgba(20,36,24,0.32)] p-6 text-[#1B3724]">
        {children}
      </div>
    </div>
  );
};

interface SoundTogglesProps {
  soundEnabled: boolean;
  musicEnabled: boolean;
  onToggleSound: () => void;
  onToggleMusic: () => void;
}

const SoundToggles: React.FC<SoundTogglesProps> = ({
  soundEnabled,
  musicEnabled,
  onToggleSound,
  onToggleMusic,
}) => (
  <div className="space-y-2.5 py-2.5 border-y border-[#E3DAC6]">
    <div className="flex items-center justify-between min-h-[44px]">
      <div className="flex items-center gap-2.5 text-sm font-semibold text-[#233F2C]">
        {soundEnabled ? (
          <Volume2 className="w-4 h-4 text-[#2D6E40]" />
        ) : (
          <VolumeX className="w-4 h-4 text-[#868176]" />
        )}
        <span>Sound Effects</span>
      </div>
      <button
        type="button"
        onClick={onToggleSound}
        className={`min-w-[68px] min-h-[36px] px-3 rounded-xl text-xs font-bold transition-colors cursor-pointer whitespace-nowrap shrink-0 ${
          soundEnabled
            ? 'btn-botanical-primary text-white'
            : 'bg-[#E5DEC9] text-[#5B584F]'
        }`}
      >
        {soundEnabled ? 'On' : 'Off'}
      </button>
    </div>

    <div className="flex items-center justify-between min-h-[44px]">
      <div className="flex items-center gap-2.5 text-sm font-semibold text-[#233F2C]">
        <Music className={`w-4 h-4 ${musicEnabled ? 'text-[#2D6E40]' : 'text-[#868176]'}`} />
        <span>Garden Ambience</span>
      </div>
      <button
        type="button"
        onClick={onToggleMusic}
        className={`min-w-[68px] min-h-[36px] px-3 rounded-xl text-xs font-bold transition-colors cursor-pointer whitespace-nowrap shrink-0 ${
          musicEnabled
            ? 'btn-botanical-primary text-white'
            : 'bg-[#E5DEC9] text-[#5B584F]'
        }`}
      >
        {musicEnabled ? 'On' : 'Off'}
      </button>
    </div>
  </div>
);

export const HowToPlayModal: React.FC<{ onClose: () => void }> = ({ onClose }) => (
  <ModalShell onDismiss={onClose}>
    <div className="flex items-center justify-between mb-4">
      <h2 className="font-display text-2xl font-bold text-[#1B3724]">Field Guide</h2>
      <button
        type="button"
        onClick={onClose}
        aria-label="Close guide"
        className="inline-flex items-center justify-center w-10 h-10 rounded-xl hover:bg-[#EAE2CF] text-[#3B5243] cursor-pointer"
      >
        <X className="w-5 h-5" />
      </button>
    </div>

    <div className="space-y-4 text-sm text-[#35513E]">
      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-[#EAF3E5] border border-[#C3D8BA] flex items-center justify-center shrink-0">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <rect x="4" y="4" width="16" height="16" rx="3" stroke="#2D7542" strokeWidth="2.4" />
            <circle cx="4" cy="4" r="2.5" fill="#246B39" />
          </svg>
        </div>
        <div>
          <div className="font-semibold text-[#1B3724]">Close Vine Loops</div>
          <p className="text-xs text-[#546B5A] leading-relaxed mt-0.5">
            Drag along grid edges and return to your starting peg to bloom every bud inside.
          </p>
        </div>
      </div>

      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-[#FAF4E4] border border-[#DDD0B6] flex items-center justify-center shrink-0 font-bold text-[#1E3F28] tabular-nums">
          2
        </div>
        <div>
          <div className="font-semibold text-[#1B3724]">Harmony Buds</div>
          <p className="text-xs text-[#546B5A] leading-relaxed mt-0.5">
            Numbered buds require that exact total count of flowers enclosed within their loop.
          </p>
        </div>
      </div>

      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-[#EAF6FB] border border-[#BBDCE8] flex items-center justify-center shrink-0 font-bold text-[#185E7A] text-xs tabular-nums">
          +4
        </div>
        <div>
          <div className="font-semibold text-[#1B3724]">Morning Dewdrops</div>
          <p className="text-xs text-[#546B5A] leading-relaxed mt-0.5">
            Enclose a dewdrop inside a valid loop to add bonus vine length to your budget.
          </p>
        </div>
      </div>

      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-[#EFECE3] border border-[#D4CCB9] flex items-center justify-center shrink-0">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M5 16C4 10 8 5 14 5C19 5 20 11 19 16C17 19 8 19 5 16Z" fill="#848279" />
            <circle cx="15" cy="9" r="2.2" fill="#6D9B54" />
          </svg>
        </div>
        <div>
          <div className="font-semibold text-[#1B3724]">Garden Boulders</div>
          <p className="text-xs text-[#546B5A] leading-relaxed mt-0.5">
            Boulders cannot be enclosed inside any loop—route your vines cleanly around them.
          </p>
        </div>
      </div>
    </div>

    <button
      type="button"
      onClick={onClose}
      className="mt-5 w-full min-h-[46px] rounded-xl btn-botanical-primary text-white font-semibold text-sm active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
    >
      Got It
    </button>
  </ModalShell>
);

export const SettingsModal: React.FC<{
  soundEnabled: boolean;
  musicEnabled: boolean;
  onToggleSound: () => void;
  onToggleMusic: () => void;
  onClose: () => void;
}> = ({ soundEnabled, musicEnabled, onToggleSound, onToggleMusic, onClose }) => (
  <ModalShell onDismiss={onClose}>
    <div className="flex items-center justify-between mb-4">
      <h2 className="font-display text-2xl font-bold text-[#1B3724]">Settings</h2>
      <button
        type="button"
        onClick={onClose}
        aria-label="Close settings"
        className="inline-flex items-center justify-center w-10 h-10 rounded-xl hover:bg-[#EAE2CF] text-[#3B5243] cursor-pointer"
      >
        <X className="w-5 h-5" />
      </button>
    </div>

    <SoundToggles
      soundEnabled={soundEnabled}
      musicEnabled={musicEnabled}
      onToggleSound={onToggleSound}
      onToggleMusic={onToggleMusic}
    />

    <p className="mt-3 text-center text-xs text-[#6B7E6F]">
      Bloombound · Offline Botanical Puzzle
    </p>

    <button
      type="button"
      onClick={onClose}
      className="mt-4 w-full min-h-[46px] rounded-xl btn-botanical-primary text-white font-semibold text-sm active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
    >
      Done
    </button>
  </ModalShell>
);

export const PauseModal: React.FC<{
  levelNumber: number;
  levelTitle: string;
  soundEnabled: boolean;
  musicEnabled: boolean;
  onToggleSound: () => void;
  onToggleMusic: () => void;
  onResume: () => void;
  onRestart: () => void;
  onLevelSelect: () => void;
}> = ({
  levelNumber,
  levelTitle,
  soundEnabled,
  musicEnabled,
  onToggleSound,
  onToggleMusic,
  onResume,
  onRestart,
  onLevelSelect,
}) => (
  <ModalShell onDismiss={onResume}>
    <div className="text-center mb-4">
      <p className="text-xs font-semibold text-[#5A7060] tabular-nums">
        Level {levelNumber} · {levelTitle}
      </p>
      <h2 className="font-display text-2xl font-bold text-[#1B3724] mt-1">Paused</h2>
    </div>

    <SoundToggles
      soundEnabled={soundEnabled}
      musicEnabled={musicEnabled}
      onToggleSound={onToggleSound}
      onToggleMusic={onToggleMusic}
    />

    <div className="mt-5 space-y-2.5">
      <button
        type="button"
        onClick={onResume}
        className="inline-flex items-center justify-center gap-2 w-full min-h-[48px] rounded-xl btn-botanical-primary text-white text-sm font-semibold active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
      >
        <Play className="w-4 h-4 fill-current" />
        <span>Resume</span>
      </button>

      <button
        type="button"
        onClick={onRestart}
        className="inline-flex items-center justify-center gap-2 w-full min-h-[46px] rounded-xl bg-[#F0E9D8] border border-[#D4CCB9] text-[#23412D] text-sm font-semibold hover:bg-[#E7DEC9] active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
      >
        <RotateCcw className="w-4 h-4" />
        <span>Restart Level</span>
      </button>

      <button
        type="button"
        onClick={onLevelSelect}
        className="inline-flex items-center justify-center gap-2 w-full min-h-[46px] rounded-xl bg-transparent border border-[#D4CCB9] text-[#385341] text-sm font-semibold hover:bg-[#F0E9D8] active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
      >
        <Grid3X3 className="w-4 h-4" />
        <span>Level Selection</span>
      </button>
    </div>
  </ModalShell>
);

export const VictoryModal: React.FC<{
  levelNumber: number;
  levelTitle: string;
  bloomedCount: number;
  loopsRemaining: number;
  vineRemaining: number;
  stars: number;
  hasNextLevel: boolean;
  onNextLevel: () => void;
  onReplay: () => void;
  onLevelSelect: () => void;
}> = ({
  levelNumber,
  levelTitle,
  bloomedCount,
  loopsRemaining,
  vineRemaining,
  stars,
  hasNextLevel,
  onNextLevel,
  onReplay,
  onLevelSelect,
}) => (
  <ModalShell>
    <div className="text-center">
      <p className="text-xs font-semibold text-[#4B6E54] tabular-nums">
        Level {levelNumber} · {levelTitle}
      </p>
      <h2 className="font-display text-3xl font-bold text-[#1B3724] mt-1">
        Garden Bloomed
      </h2>

      {/* Star Rating with golden sunlit halo */}
      <div
        className="flex items-center justify-center gap-3 my-5 py-2"
        aria-label={`${stars} out of 3 stars`}
      >
        {[1, 2, 3].map((s) => (
          <div
            key={s}
            style={{ animationDelay: `${(s - 1) * 90}ms` }}
            className={`relative flex items-center justify-center ${
              s <= stars ? 'animate-star-pop' : ''
            }`}
          >
            {s <= stars && (
              <div
                aria-hidden="true"
                className="absolute inset-0 rounded-full bg-[#F7CF66]/35 blur-md scale-110"
              />
            )}
            <Star
              className={`relative w-10 h-10 ${
                s <= stars
                  ? 'fill-[#EBB238] text-[#B88014] scale-105'
                  : 'text-[#D6CEBC]'
              }`}
            />
          </div>
        ))}
      </div>

      <div className="grid grid-cols-3 gap-2 py-3 px-2 rounded-2xl bg-[#EFE8D7] border border-[#DDD5C1] text-center tabular-nums">
        <div>
          <div className="text-lg font-bold text-[#1B3724]">{bloomedCount}</div>
          <div className="text-[11px] font-medium text-[#536959]">Bloomed</div>
        </div>
        <div>
          <div className="text-lg font-bold text-[#1B3724]">{loopsRemaining}</div>
          <div className="text-[11px] font-medium text-[#536959]">Loops Left</div>
        </div>
        <div>
          <div className="text-lg font-bold text-[#1B3724]">{vineRemaining}</div>
          <div className="text-[11px] font-medium text-[#536959]">Vine Left</div>
        </div>
      </div>

      <div className="mt-5 space-y-2.5">
        {hasNextLevel ? (
          <button
            type="button"
            onClick={onNextLevel}
            className="inline-flex items-center justify-center gap-2 w-full min-h-[48px] rounded-xl btn-botanical-primary text-white text-sm font-semibold active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
          >
            <span>Next Level</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        ) : (
          <button
            type="button"
            onClick={onLevelSelect}
            className="inline-flex items-center justify-center gap-2 w-full min-h-[48px] rounded-xl btn-botanical-primary text-white text-sm font-semibold active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
          >
            <Grid3X3 className="w-4 h-4" />
            <span>All 20 Levels Complete</span>
          </button>
        )}

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={onReplay}
            className="inline-flex items-center justify-center gap-1.5 min-h-[44px] rounded-xl bg-[#F0E9D8] border border-[#D4CCB9] text-[#23412D] text-sm font-semibold hover:bg-[#E7DEC9] cursor-pointer whitespace-nowrap"
          >
            <RotateCcw className="w-4 h-4" />
            <span>Replay</span>
          </button>
          <button
            type="button"
            onClick={onLevelSelect}
            className="inline-flex items-center justify-center gap-1.5 min-h-[44px] rounded-xl bg-transparent border border-[#D4CCB9] text-[#385341] text-sm font-semibold hover:bg-[#F0E9D8] cursor-pointer whitespace-nowrap"
          >
            <Grid3X3 className="w-4 h-4" />
            <span>Levels</span>
          </button>
        </div>
      </div>
    </div>
  </ModalShell>
);

export const FailureModal: React.FC<{
  levelNumber: number;
  bloomedCount: number;
  requiredCount: number;
  reasonText: string;
  onRetry: () => void;
  onLevelSelect: () => void;
}> = ({
  levelNumber,
  bloomedCount,
  requiredCount,
  reasonText,
  onRetry,
  onLevelSelect,
}) => (
  <ModalShell>
    <div className="text-center">
      <p className="text-xs font-semibold text-[#5B6F61] tabular-nums">
        Level {levelNumber}
      </p>
      <h2 className="font-display text-2xl font-bold text-[#1B3724] mt-1">
        Out of Vines
      </h2>
      <p className="mt-2.5 text-sm text-[#495F50] leading-relaxed">
        {reasonText} You bloomed {bloomedCount} of {requiredCount} flowers.
      </p>

      <div className="mt-6 space-y-2.5">
        <button
          type="button"
          onClick={onRetry}
          className="inline-flex items-center justify-center gap-2 w-full min-h-[48px] rounded-xl btn-botanical-primary text-white text-sm font-semibold active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
        >
          <RotateCcw className="w-4 h-4" />
          <span>Retry Level</span>
        </button>

        <button
          type="button"
          onClick={onLevelSelect}
          className="inline-flex items-center justify-center gap-2 w-full min-h-[46px] rounded-xl bg-transparent border border-[#D4CCB9] text-[#385341] text-sm font-semibold hover:bg-[#F0E9D8] active:scale-[0.98] transition-all cursor-pointer whitespace-nowrap"
        >
          <Grid3X3 className="w-4 h-4" />
          <span>Level Selection</span>
        </button>
      </div>
    </div>
  </ModalShell>
);
