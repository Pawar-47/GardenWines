import { DewdropEntity, LevelData } from '../types/game';
import { cellKey, validateClosedLoop } from '../drawing/loopValidator';

export interface LevelValidationReport {
  levelId: number;
  valid: boolean;
  errors: string[];
}

export function validateLevel(level: LevelData): LevelValidationReport {
  const errors: string[] = [];

  if (level.cols <= 0 || level.rows <= 0) {
    errors.push('Board dimensions must be positive.');
  }
  if (level.maxLoops <= 0) {
    errors.push('maxLoops must be positive.');
  }
  if (level.vineBudget < 4) {
    errors.push('vineBudget must be at least 4.');
  }
  if (level.requiredFlowerCount !== level.flowers.length) {
    errors.push('requiredFlowerCount must match flowers.length.');
  }

  const flowerKeys = new Set<string>();
  const allFlowerGroupSizes = new Map<string, number | null>();
  for (const f of level.flowers) {
    if (f.col < 0 || f.col >= level.cols || f.row < 0 || f.row >= level.rows) {
      errors.push(`Flower (${f.col},${f.row}) out of bounds.`);
    }
    const k = cellKey(f.col, f.row);
    if (flowerKeys.has(k)) {
      errors.push(`Duplicate flower at (${f.col},${f.row}).`);
    }
    flowerKeys.add(k);
    allFlowerGroupSizes.set(k, f.requiredGroupSize ?? null);
  }

  const obstacleKeys = new Set<string>();
  for (const o of level.obstacles) {
    if (o.col < 0 || o.col >= level.cols || o.row < 0 || o.row >= level.rows) {
      errors.push(`Obstacle (${o.col},${o.row}) out of bounds.`);
    }
    const k = cellKey(o.col, o.row);
    if (obstacleKeys.has(k)) {
      errors.push(`Duplicate obstacle at (${o.col},${o.row}).`);
    }
    if (flowerKeys.has(k)) {
      errors.push(`Flower and obstacle overlap at (${o.col},${o.row}).`);
    }
    obstacleKeys.add(k);
  }

  const dewdropsByKey = new Map<string, DewdropEntity>();
  for (const d of level.dewdrops) {
    if (d.col < 0 || d.col >= level.cols || d.row < 0 || d.row >= level.rows) {
      errors.push(`Dewdrop (${d.col},${d.row}) out of bounds.`);
    }
    const k = cellKey(d.col, d.row);
    if (flowerKeys.has(k) || obstacleKeys.has(k) || dewdropsByKey.has(k)) {
      errors.push(`Dewdrop overlaps another entity at (${d.col},${d.row}).`);
    }
    dewdropsByKey.set(k, { col: d.col, row: d.row, vineBonus: d.vineBonus, collected: false });
  }

  const unbloomed = new Set(flowerKeys);
  let remainingLoops = level.maxLoops;
  let remainingVine = level.vineBudget;

  for (let idx = 0; idx < level.expectedSolution.length; idx++) {
    const loop = level.expectedSolution[idx];
    const result = validateClosedLoop(loop.points, {
      cols: level.cols,
      rows: level.rows,
      unbloomedFlowerKeys: unbloomed,
      allFlowerGroupSizes,
      dewdropsByKey,
      obstacleKeys,
      remainingLoops,
      remainingVine,
    });

    if (!result.valid) {
      errors.push(`Solution loop #${idx + 1} invalid: ${result.reason} (${result.message})`);
      break;
    }

    for (const c of result.enclosedUnbloomedFlowers) {
      unbloomed.delete(cellKey(c.col, c.row));
    }
    for (const d of result.enclosedDewdrops) {
      const entry = dewdropsByKey.get(cellKey(d.col, d.row));
      if (entry) entry.collected = true;
    }
    remainingLoops -= 1;
    remainingVine = remainingVine - result.edgeCount + result.vineBonusGained;
  }

  if (unbloomed.size > 0) {
    errors.push(`Expected solution leaves ${unbloomed.size} unbloomed flowers.`);
  }

  if (
    remainingLoops < level.threeStarMinLoopsRemaining ||
    remainingVine < level.threeStarMinVineRemaining
  ) {
    errors.push(
      `Expected solution achieves (${remainingLoops} loops, ${remainingVine} vine) which fails 3-star threshold (${level.threeStarMinLoopsRemaining}, ${level.threeStarMinVineRemaining}).`
    );
  }

  return {
    levelId: level.id,
    valid: errors.length === 0,
    errors,
  };
}

export function validateAllLevels(levels: LevelData[]): LevelValidationReport[] {
  return levels.map(validateLevel);
}
