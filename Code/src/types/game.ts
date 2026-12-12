export interface GridPoint {
  x: number;
  y: number;
}

export interface CellCoord {
  col: number;
  row: number;
}

export type FlowerVariety = 'tulip' | 'daisy' | 'anemone' | 'buttercup' | 'lavender';

export type FlowerState = 'BUD' | 'BLOOMING' | 'BLOOMED';

export interface FlowerSpec {
  col: number;
  row: number;
  /** Optional Harmony requirement: loop blooming this bud must enclose exact N flowers total */
  requiredGroupSize?: number;
}

export interface DewdropSpec {
  col: number;
  row: number;
  vineBonus: number;
}

export interface FlowerEntity {
  col: number;
  row: number;
  variety: FlowerVariety;
  petalColor: string;
  centerColor: string;
  requiredGroupSize: number | null;
  state: FlowerState;
  bloomProgress: number; // 0..1
}

export interface DewdropEntity {
  col: number;
  row: number;
  vineBonus: number;
  collected: boolean;
}

export type ObstacleKind = 'ROCK';

export interface ObstacleEntity {
  col: number;
  row: number;
  kind: ObstacleKind;
  variant: number;
}

export interface CompletedVineLoop {
  points: GridPoint[];
  edgeCount: number;
  enclosedCells: CellCoord[];
  bloomedFlowerCoords: CellCoord[];
  collectedDewdropCoords: CellCoord[];
  vineBonusGained: number;
}

export type LoopRejectionReason =
  | 'TOO_SHORT'
  | 'NOT_CLOSED'
  | 'NON_ADJACENT_STEP'
  | 'SELF_INTERSECTING'
  | 'REPEATED_EDGE'
  | 'EXCEEDS_VINE_BUDGET'
  | 'NO_LOOPS_REMAINING'
  | 'ENCLOSES_OBSTACLE'
  | 'NO_NEW_FLOWERS'
  | 'HARMONY_MISMATCH';

export interface LoopValidationResult {
  valid: boolean;
  reason?: LoopRejectionReason;
  message?: string;
  edgeCount: number;
  enclosedCells: CellCoord[];
  enclosedUnbloomedFlowers: CellCoord[];
  enclosedAllFlowersCount: number;
  enclosedObstacles: CellCoord[];
  enclosedDewdrops: DewdropEntity[];
  vineBonusGained: number;
}

export interface LevelSolutionLoop {
  points: GridPoint[];
}

export interface LevelData {
  id: number;
  title: string;
  chapter: string;
  hint: string;
  cols: number;
  rows: number;
  flowers: FlowerSpec[];
  dewdrops: DewdropSpec[];
  obstacles: CellCoord[];
  requiredFlowerCount: number;
  maxLoops: number;
  vineBudget: number;
  threeStarMinLoopsRemaining: number;
  threeStarMinVineRemaining: number;
  expectedSolution: LevelSolutionLoop[];
}

export type ScreenState =
  | 'MAIN_MENU'
  | 'LEVEL_SELECT'
  | 'PLAYING'
  | 'PAUSED'
  | 'VICTORY'
  | 'FAILURE';

export interface LevelProgress {
  completed: boolean;
  stars: number;
  bestVineRemaining: number;
  bestLoopsRemaining: number;
}

export interface PlayerProgress {
  highestUnlockedLevel: number;
  levels: Record<number, LevelProgress>;
  soundEnabled: boolean;
  musicEnabled: boolean;
}
