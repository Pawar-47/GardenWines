import React, { useEffect, useState } from 'react';
import { Grid3X3, HelpCircle, Play, Settings } from 'lucide-react';

interface MainMenuProps {
  highestUnlockedLevel: number;
  onPlay: () => void;
  onSelectLevel: () => void;
  onOpenGuide: () => void;
  onOpenSettings: () => void;
}

const BACKDROP_URL = '/src/assets/images/bloombound_garden_backdrop_1797066015904.jpg';

export const MainMenu: React.FC<MainMenuProps> = ({
  highestUnlockedLevel,
  onPlay,
  onSelectLevel,
  onOpenGuide,
  onOpenSettings,
}) => {
  const [imgFailed, setImgFailed] = useState(false);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        onPlay();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onPlay]);

  return (
    <div className="relative flex flex-col items-center justify-between w-full h-full overflow-hidden surface-conservatory select-none">
      {/* Illustrated Botanical Garden Backdrop */}
      {!imgFailed && (
        <img
          src={BACKDROP_URL}
          alt="Sunlit botanical garden meadow"
          referrerPolicy="no-referrer"
          onError={() => setImgFailed(true)}
          className="absolute inset-0 w-full h-full object-cover object-bottom animate-garden-pan pointer-events-none"
        />
      )}

      {/* Golden-hour atmospheric scrim for crisp typographic legibility */}
      <div
        className="absolute inset-0 pointer-events-none"
        style={{
          background:
            'radial-gradient(circle at 50% 34%, rgba(252, 248, 238, 0.92) 0%, rgba(250, 244, 231, 0.62) 48%, rgba(246, 240, 226, 0.14) 100%)',
        }}
      />

      {/* Top Action Controls */}
      <div className="relative z-10 w-full pt-7 px-6 flex justify-end gap-2.5 max-w-2xl">
        <button
          type="button"
          onClick={onOpenGuide}
          aria-label="Open field guide"
          className="inline-flex items-center justify-center w-11 h-11 rounded-xl surface-porcelain border border-[#D4C9B3] text-[#23412D] hover:bg-white active:scale-95 transition-transform duration-150 focus-visible:outline-2 focus-visible:outline-[#2F6B42] cursor-pointer"
        >
          <HelpCircle className="w-5 h-5" />
        </button>
        <button
          type="button"
          onClick={onOpenSettings}
          aria-label="Open sound and music settings"
          className="inline-flex items-center justify-center w-11 h-11 rounded-xl surface-porcelain border border-[#D4C9B3] text-[#23412D] hover:bg-white active:scale-95 transition-transform duration-150 focus-visible:outline-2 focus-visible:outline-[#2F6B42] cursor-pointer"
        >
          <Settings className="w-5 h-5" />
        </button>
      </div>

      {/* Center Botanical Title Lockup + Action Cluster */}
      <main className="relative z-10 flex flex-col items-center justify-center px-6 text-center max-w-md w-full -mt-8">
        {/* Bespoke Botanical Emblem & Title SVG */}
        <div className="mb-3">
          <svg
            width="82"
            height="58"
            viewBox="0 0 82 58"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
            className="mx-auto drop-shadow-[0_4px_10px_rgba(32,58,38,0.14)]"
          >
            <path
              d="M14 43C21 27 32 20 41 20C50 20 61 27 68 43"
              stroke="#2A653C"
              strokeWidth="3.4"
              strokeLinecap="round"
            />
            <path
              d="M22 35C16 31 16 24 23 22C26 27 25 32 22 35Z"
              fill="#5EA366"
            />
            <path
              d="M60 35C66 31 66 24 59 22C56 27 57 32 60 35Z"
              fill="#5EA366"
            />
            <circle cx="41" cy="11" r="7.5" fill="#F2A4B6" />
            <circle cx="32" cy="18" r="7.5" fill="#F2A4B6" />
            <circle cx="50" cy="18" r="7.5" fill="#F2A4B6" />
            <circle cx="35" cy="27" r="7.5" fill="#E8738E" />
            <circle cx="47" cy="27" r="7.5" fill="#E8738E" />
            <circle cx="41" cy="20" r="9" fill="#E8738E" />
            <circle cx="41" cy="20" r="4.6" fill="#F8D863" />
          </svg>
        </div>

        <h1 className="font-display text-5xl sm:text-6xl font-bold tracking-tight text-[#1B3724] leading-none text-balance">
          BLOOMBOUND
        </h1>

        <p className="mt-3 text-sm sm:text-base text-[#35523D] font-medium max-w-xs leading-relaxed">
          Loop continuous vines around flower buds to wake the garden.
        </p>

        {/* Primary Play & Secondary Level Select */}
        <div className="mt-8 flex flex-col gap-3 w-full max-w-[264px]">
          <button
            type="button"
            onClick={onPlay}
            className="inline-flex items-center justify-center gap-2.5 w-full min-h-[54px] px-7 py-3.5 rounded-2xl btn-botanical-primary text-[#FAF6EE] text-base font-semibold active:scale-[0.98] transition-all duration-150 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#1B3724] whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Play className="w-5 h-5 fill-current" />
            <span>Play · Level {highestUnlockedLevel}</span>
          </button>

          <button
            type="button"
            onClick={onSelectLevel}
            className="inline-flex items-center justify-center gap-2 w-full min-h-[48px] px-6 py-2.5 rounded-xl surface-porcelain border border-[#CFC4AE] text-[#213E2A] text-sm font-semibold hover:bg-white active:scale-[0.98] transition-all duration-150 focus-visible:outline-2 focus-visible:outline-[#2E6B40] whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Grid3X3 className="w-4 h-4" />
            <span>Select Level</span>
          </button>
        </div>
      </main>

      {/* Clean unboxed control hint */}
      <footer className="relative z-10 pb-5 px-4 text-center">
        <p className="text-xs font-medium text-[#223A29]/85">
          Drag grid corners to close a loop · Z Undo · R Restart · Esc Pause
        </p>
      </footer>
    </div>
  );
};
