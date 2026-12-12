import React from 'react';
import { ArrowLeft, Check, Lock, Star } from 'lucide-react';
import { LevelData, PlayerProgress } from '../types/game';

interface LevelSelectionProps {
  levels: LevelData[];
  progress: PlayerProgress;
  onSelectLevel: (levelId: number) => void;
  onBack: () => void;
}

export const LevelSelection: React.FC<LevelSelectionProps> = ({
  levels,
  progress,
  onSelectLevel,
  onBack,
}) => {
  const chapters = Array.from(new Set(levels.map((l) => l.chapter)));
  const totalStars = Object.values(progress.levels).reduce((acc, l) => acc + l.stars, 0);
  const completedCount = Object.values(progress.levels).filter((l) => l.completed).length;

  return (
    <div className="flex flex-col w-full h-full surface-conservatory text-[#1B3724] overflow-hidden">
      {/* Header */}
      <header className="flex items-center justify-between gap-4 px-5 py-4 border-b border-[#DED4BF] bg-[#FAF6EE]/95 shrink-0">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center gap-2 min-h-[44px] px-3.5 py-2 rounded-xl border border-[#D4C9B3] surface-porcelain text-sm font-semibold text-[#23412D] hover:bg-white active:scale-95 transition-all duration-150 whitespace-nowrap shrink-0 cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Menu</span>
        </button>

        <h1 className="font-display text-xl sm:text-2xl font-bold tracking-tight text-[#1B3724] whitespace-nowrap">
          Garden Map
        </h1>

        <div className="flex items-center gap-2.5 text-xs sm:text-sm font-semibold text-[#3C5845] tabular-nums whitespace-nowrap shrink-0">
          <span>
            {completedCount}/{levels.length} Solved
          </span>
          <span aria-hidden="true">·</span>
          <span className="inline-flex items-center gap-1">
            <Star className="w-4 h-4 fill-[#E8B138] text-[#B88014]" />
            {totalStars}/{levels.length * 3}
          </span>
        </div>
      </header>

      {/* Scrollable Chapters & Level Grid */}
      <div className="flex-1 overflow-y-auto px-5 py-6">
        <div className="max-w-3xl mx-auto space-y-8 pb-8">
          {chapters.map((chapter, chIdx) => {
            const chapterLevels = levels.filter((l) => l.chapter === chapter);
            const chapterSolved = chapterLevels.filter(
              (l) => progress.levels[l.id]?.completed
            ).length;
            const chapterPct = Math.round((chapterSolved / chapterLevels.length) * 100);

            return (
              <section key={chapter} className="space-y-3">
                <div className="space-y-1.5">
                  <div className="flex items-baseline justify-between">
                    <h2 className="font-display text-lg font-semibold text-[#1E3B28]">
                      0{chIdx + 1}. {chapter}
                    </h2>
                    <span className="text-xs font-medium text-[#5A7060] tabular-nums">
                      {chapterSolved}/{chapterLevels.length} Solved · Levels {chapterLevels[0].id}–
                      {chapterLevels[chapterLevels.length - 1].id}
                    </span>
                  </div>
                  <div className="h-1 w-full rounded-full bg-[#E3DAC6] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-[#4D9E5C] to-[#2E6E40] transition-all duration-300"
                      style={{ width: `${chapterPct}%` }}
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3">
                  {chapterLevels.map((level) => {
                    const unlocked = level.id <= progress.highestUnlockedLevel;
                    const record = progress.levels[level.id];
                    const completed = Boolean(record?.completed);
                    const stars = record?.stars ?? 0;
                    const isCurrentNext = unlocked && !completed;

                    return (
                      <button
                        key={level.id}
                        type="button"
                        disabled={!unlocked}
                        onClick={() => onSelectLevel(level.id)}
                        className={`relative flex flex-col justify-between p-3.5 min-h-[106px] rounded-2xl border text-left transition-all duration-150 ${
                          unlocked
                            ? completed
                              ? 'bg-gradient-to-b from-[#FAFDF8] to-[#F1F6ED] border-[#96B898] shadow-[inset_0_1px_0_rgba(255,255,255,0.9),0_3px_10px_rgba(32,58,36,0.06)] hover:border-[#2E6B40] active:scale-[0.98] cursor-pointer'
                              : isCurrentNext
                              ? 'surface-porcelain border-[#2E6B40] shadow-[inset_0_1px_0_rgba(255,255,255,0.9),0_6px_16px_rgba(46,107,64,0.14)] hover:bg-white active:scale-[0.98] cursor-pointer'
                              : 'surface-porcelain border-[#C8BFAA] hover:border-[#2E6B40] active:scale-[0.98] cursor-pointer'
                            : 'bg-[#ECE7DA]/75 border-[#DBD4C2] text-[#8E8B80] cursor-not-allowed'
                        }`}
                      >
                        <div className="flex items-center justify-between w-full">
                          <span
                            className={`font-display text-lg font-bold tabular-nums ${
                              unlocked ? 'text-[#1B3724]' : 'text-[#8B887E]'
                            }`}
                          >
                            {level.id}
                          </span>
                          {!unlocked ? (
                            <Lock className="w-4 h-4 text-[#938F84]" />
                          ) : completed ? (
                            <span className="inline-flex items-center justify-center w-5 h-5 rounded-full bg-[#2E6B40] text-white">
                              <Check className="w-3.5 h-3.5 stroke-[2.6]" />
                            </span>
                          ) : null}
                        </div>

                        <div className="mt-1">
                          <div
                            className={`text-xs font-semibold truncate ${
                              unlocked ? 'text-[#2D4A36]' : 'text-[#8C897E]'
                            }`}
                          >
                            {level.title}
                          </div>
                          <div className="flex items-center gap-1 mt-1.5">
                            {[1, 2, 3].map((s) => (
                              <Star
                                key={s}
                                className={`w-3.5 h-3.5 ${
                                  s <= stars
                                    ? 'fill-[#EBB238] text-[#B88014]'
                                    : unlocked
                                    ? 'text-[#CFC8B6]'
                                    : 'text-[#D6D0C2]'
                                }`}
                              />
                            ))}
                          </div>
                        </div>
                      </button>
                    );
                  })}
                </div>
              </section>
            );
          })}
        </div>
      </div>
    </div>
  );
};
