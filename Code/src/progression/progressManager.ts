import { PlayerProgress } from '../types/game';

const STORAGE_KEY = 'bloombound_progress_v1';

const DEFAULT_PROGRESS: PlayerProgress = {
  highestUnlockedLevel: 1,
  levels: {},
  soundEnabled: true,
  musicEnabled: true,
};

export function loadProgress(): PlayerProgress {
  if (typeof window === 'undefined') return { ...DEFAULT_PROGRESS };
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return { ...DEFAULT_PROGRESS };
    const parsed = JSON.parse(raw) as Partial<PlayerProgress>;
    return {
      highestUnlockedLevel: Math.max(1, Number(parsed.highestUnlockedLevel) || 1),
      levels: parsed.levels && typeof parsed.levels === 'object' ? parsed.levels : {},
      soundEnabled: parsed.soundEnabled !== undefined ? Boolean(parsed.soundEnabled) : true,
      musicEnabled: parsed.musicEnabled !== undefined ? Boolean(parsed.musicEnabled) : true,
    };
  } catch {
    return { ...DEFAULT_PROGRESS };
  }
}

export function saveProgress(progress: PlayerProgress): void {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(progress));
  } catch {
    // Ignore storage quota errors cleanly
  }
}

export function recordLevelCompletion(
  current: PlayerProgress,
  levelId: number,
  totalLevels: number,
  stars: number,
  vineRemaining: number,
  loopsRemaining: number
): PlayerProgress {
  const prev = current.levels[levelId];
  const updated: PlayerProgress = {
    ...current,
    highestUnlockedLevel: Math.min(
      totalLevels,
      Math.max(current.highestUnlockedLevel, levelId + 1)
    ),
    levels: {
      ...current.levels,
      [levelId]: {
        completed: true,
        stars: Math.max(prev?.stars ?? 0, stars),
        bestVineRemaining: Math.max(prev?.bestVineRemaining ?? 0, vineRemaining),
        bestLoopsRemaining: Math.max(prev?.bestLoopsRemaining ?? 0, loopsRemaining),
      },
    },
  };
  saveProgress(updated);
  return updated;
}
