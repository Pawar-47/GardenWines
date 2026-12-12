import React, { useCallback, useEffect, useRef } from 'react';
import { canAppendPoint, validateClosedLoop } from '../drawing/loopValidator';
import { isOrthogonallyAdjacent, pointEquals } from '../drawing/polygonGeometry';
import { GameSession } from '../game/gameSession';
import {
  DewdropEntity,
  FlowerEntity,
  GridPoint,
  LoopValidationResult,
  ObstacleEntity,
} from '../types/game';
import { soundManager } from '../audio/soundManager';

interface Particle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  radius: number;
  color: string;
  alpha: number;
  life: number;
  maxLife: number;
}

interface FloatingBanner {
  x: number;
  y: number;
  text: string;
  color: string;
  life: number;
  maxLife: number;
}

interface FlashEffect {
  points: GridPoint[];
  kind: 'VALID' | 'INVALID';
  progress: number;
}

interface GardenBoardCanvasProps {
  session: GameSession;
  disabled?: boolean;
  onSubmitLoop: (points: GridPoint[]) => LoopValidationResult;
  onFeedback: (message: string | null, isError?: boolean) => void;
  onActiveVineLengthChange: (length: number) => void;
}

interface BoardMetrics {
  width: number;
  height: number;
  boardLeft: number;
  boardTop: number;
  cellSize: number;
}

export const GardenBoardCanvas: React.FC<GardenBoardCanvasProps> = ({
  session,
  disabled = false,
  onSubmitLoop,
  onFeedback,
  onActiveVineLengthChange,
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const sessionRef = useRef(session);
  const activePointsRef = useRef<GridPoint[]>([]);
  const isDrawingRef = useRef(false);
  const hoverPointRef = useRef<GridPoint | null>(null);
  const pointerPxRef = useRef<{ x: number; y: number } | null>(null);
  const particlesRef = useRef<Particle[]>([]);
  const bannersRef = useRef<FloatingBanner[]>([]);
  const flashRef = useRef<FlashEffect | null>(null);
  const bloomAnimMapRef = useRef<Map<string, number>>(new Map());
  const prevCollectedDewRef = useRef<Set<string>>(new Set());
  const metricsRef = useRef<BoardMetrics>({
    width: 400,
    height: 400,
    boardLeft: 24,
    boardTop: 24,
    cellSize: 70,
  });
  const rafRef = useRef<number | null>(null);
  const lastTimeRef = useRef<number>(0);

  const drawScene = useCallback((now: number) => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const dt = lastTimeRef.current
      ? Math.min((now - lastTimeRef.current) / 1000, 0.05)
      : 0.016;
    lastTimeRef.current = now;

    const dpr = canvas.width / metricsRef.current.width;
    ctx.save();
    ctx.scale(dpr, dpr);

    const m = metricsRef.current;
    const curSession = sessionRef.current;
    const { cols, rows } = curSession.level;
    const boardW = m.cellSize * cols;
    const boardH = m.cellSize * rows;

    ctx.clearRect(0, 0, m.width, m.height);

    // 1. Tactile Conservatory Limestone & Oak Planter Tray
    const framePad = Math.max(12, m.cellSize * 0.19);
    const fx = m.boardLeft - framePad;
    const fy = m.boardTop - framePad;
    const fw = boardW + framePad * 2;
    const fh = boardH + framePad * 2;
    const trayRadius = 22;

    ctx.save();
    ctx.shadowColor = 'rgba(24, 40, 26, 0.22)';
    ctx.shadowBlur = 28;
    ctx.shadowOffsetY = 12;
    const trayGrad = ctx.createLinearGradient(fx, fy, fx + fw, fy + fh);
    trayGrad.addColorStop(0, '#F5EFE2');
    trayGrad.addColorStop(0.5, '#EAE0CA');
    trayGrad.addColorStop(1, '#DCD0B6');
    ctx.fillStyle = trayGrad;
    drawRoundedRect(ctx, fx, fy, fw, fh, trayRadius);
    ctx.fill();
    ctx.restore();

    // Crisp outer rim + sunlit top-left bevel highlight
    ctx.strokeStyle = '#C7BA9D';
    ctx.lineWidth = 1.5;
    drawRoundedRect(ctx, fx, fy, fw, fh, trayRadius);
    ctx.stroke();

    ctx.save();
    ctx.strokeStyle = 'rgba(255, 253, 246, 0.85)';
    ctx.lineWidth = 1.25;
    drawRoundedRect(ctx, fx + 1.5, fy + 1.5, fw - 3, fh - 3, trayRadius - 1.5);
    ctx.stroke();
    ctx.restore();

    // Subtle brass corner rivets on the planter rim
    const rivetInset = Math.max(6, framePad * 0.42);
    const rivetCoords = [
      [fx + rivetInset, fy + rivetInset],
      [fx + fw - rivetInset, fy + rivetInset],
      [fx + rivetInset, fy + fh - rivetInset],
      [fx + fw - rivetInset, fy + fh - rivetInset],
    ];
    for (const [rx, ry] of rivetCoords) {
      ctx.fillStyle = 'rgba(138, 122, 92, 0.42)';
      ctx.beginPath();
      ctx.arc(rx, ry, 2.2, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = 'rgba(255, 250, 236, 0.72)';
      ctx.beginPath();
      ctx.arc(rx - 0.6, ry - 0.6, 0.9, 0, Math.PI * 2);
      ctx.fill();
    }

    // Inner recessed matte soil bed (clean, artifact-free tiles)
    ctx.save();
    drawRoundedRect(ctx, m.boardLeft, m.boardTop, boardW, boardH, 11);
    ctx.clip();

    ctx.fillStyle = '#E6DEC9';
    ctx.fillRect(m.boardLeft, m.boardTop, boardW, boardH);

    ctx.fillStyle = '#DDD3BA';
    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < cols; c++) {
        if ((c + r) % 2 === 1) {
          const cx = m.boardLeft + c * m.cellSize;
          const cy = m.boardTop + r * m.cellSize;
          ctx.fillRect(cx, cy, m.cellSize, m.cellSize);
        }
      }
    }

    // 2. Crisp matte trellis furrow lines
    ctx.strokeStyle = 'rgba(112, 98, 72, 0.22)';
    ctx.lineWidth = 1.2;
    for (let c = 1; c < cols; c++) {
      const x = m.boardLeft + c * m.cellSize;
      ctx.beginPath();
      ctx.moveTo(x, m.boardTop);
      ctx.lineTo(x, m.boardTop + boardH);
      ctx.stroke();
    }
    for (let r = 1; r < rows; r++) {
      const y = m.boardTop + r * m.cellSize;
      ctx.beginPath();
      ctx.moveTo(m.boardLeft, y);
      ctx.lineTo(m.boardLeft + boardW, y);
      ctx.stroke();
    }

    // 3. Completed loops clean botanical meadow tint
    for (const loop of curSession.completedLoops) {
      if (loop.points.length >= 4) {
        ctx.save();
        ctx.beginPath();
        loop.points.forEach((pt, idx) => {
          const px = m.boardLeft + pt.x * m.cellSize;
          const py = m.boardTop + pt.y * m.cellSize;
          if (idx === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        ctx.closePath();
        ctx.fillStyle = 'rgba(104, 174, 92, 0.21)';
        ctx.fill();
        ctx.strokeStyle = 'rgba(54, 130, 68, 0.24)';
        ctx.lineWidth = 1.5;
        ctx.stroke();
        ctx.restore();
      }
    }

    // Perimeter-only recessed top & left lip shadow (keeps all interior cells velvety matte)
    const topLipShadow = ctx.createLinearGradient(0, m.boardTop, 0, m.boardTop + 8);
    topLipShadow.addColorStop(0, 'rgba(68, 56, 36, 0.16)');
    topLipShadow.addColorStop(1, 'rgba(68, 56, 36, 0)');
    ctx.fillStyle = topLipShadow;
    ctx.fillRect(m.boardLeft, m.boardTop, boardW, 8);

    const leftLipShadow = ctx.createLinearGradient(m.boardLeft, 0, m.boardLeft + 7, 0);
    leftLipShadow.addColorStop(0, 'rgba(68, 56, 36, 0.12)');
    leftLipShadow.addColorStop(1, 'rgba(68, 56, 36, 0)');
    ctx.fillStyle = leftLipShadow;
    ctx.fillRect(m.boardLeft, m.boardTop, 7, boardH);

    // Crisp recessed rim hairline
    ctx.strokeStyle = 'rgba(82, 68, 44, 0.22)';
    ctx.lineWidth = 1.5;
    drawRoundedRect(ctx, m.boardLeft + 0.5, m.boardTop + 0.5, boardW - 1, boardH - 1, 11);
    ctx.stroke();

    ctx.restore();

    // 4. Obstacles (Rocks)
    for (const obs of curSession.obstacles) {
      drawRock(ctx, obs, m);
    }

    // 5. Dewdrops (uncollected)
    for (const dew of curSession.dewdrops) {
      if (!dew.collected) {
        drawDewdrop(ctx, dew, m);
      }
    }

    // 6. Flowers (Bud -> Blooming -> Bloomed + Harmony Badge)
    let needsMoreFrames = false;
    for (const flower of curSession.flowers) {
      const key = `${flower.col},${flower.row}`;
      let progress = flower.state === 'BLOOMED' ? 1 : 0;
      if (flower.state === 'BLOOMING') {
        const current = bloomAnimMapRef.current.get(key) ?? 0;
        const next = Math.min(1, current + dt * 2.1);
        bloomAnimMapRef.current.set(key, next);
        progress = next;
        if (next < 1) needsMoreFrames = true;
      }
      drawFlower(ctx, flower, progress, m);
    }

    // 7. Tactile Brass/Stone Trellis Intersection Pegs
    const activePts = activePointsRef.current;
    const lastActive = activePts.length > 0 ? activePts[activePts.length - 1] : null;
    const startActive = activePts.length > 0 ? activePts[0] : null;

    for (let gy = 0; gy <= rows; gy++) {
      for (let gx = 0; gx <= cols; gx++) {
        const px = m.boardLeft + gx * m.cellSize;
        const py = m.boardTop + gy * m.cellSize;
        const pt = { x: gx, y: gy };
        const isStart = startActive && pointEquals(pt, startActive);
        const isHover = hoverPointRef.current && pointEquals(pt, hoverPointRef.current);
        const isValidNext =
          lastActive &&
          isOrthogonallyAdjacent(lastActive, pt) &&
          canAppendPoint(activePts, pt, cols, rows).allowed;

        if (isStart) {
          const ringR = activePts.length >= 4 ? 13 : 10;
          const halo = ctx.createRadialGradient(px, py, 2, px, py, ringR);
          halo.addColorStop(0, 'rgba(54, 152, 82, 0.42)');
          halo.addColorStop(1, 'rgba(54, 152, 82, 0)');
          ctx.fillStyle = halo;
          ctx.beginPath();
          ctx.arc(px, py, ringR, 0, Math.PI * 2);
          ctx.fill();

          if (activePts.length >= 4) {
            ctx.strokeStyle = 'rgba(44, 132, 70, 0.72)';
            ctx.lineWidth = 1.6;
            ctx.beginPath();
            ctx.arc(px, py, 8.5, 0, Math.PI * 2);
            ctx.stroke();
          }
        } else if (isValidNext) {
          ctx.fillStyle = 'rgba(58, 150, 82, 0.24)';
          ctx.beginPath();
          ctx.arc(px, py, 7.2, 0, Math.PI * 2);
          ctx.fill();
        } else if (isHover && !isDrawingRef.current) {
          ctx.fillStyle = 'rgba(58, 150, 82, 0.24)';
          ctx.beginPath();
          ctx.arc(px, py, 7.5, 0, Math.PI * 2);
          ctx.fill();
        }

        // Socket shadow
        ctx.fillStyle = 'rgba(66, 56, 36, 0.22)';
        ctx.beginPath();
        ctx.arc(px + 0.5, py + 0.9, isStart ? 4.8 : 3.1, 0, Math.PI * 2);
        ctx.fill();

        // Peg body
        ctx.fillStyle = isStart
          ? '#246B39'
          : isValidNext
          ? '#4D9B61'
          : '#9D937A';
        ctx.beginPath();
        ctx.arc(px, py, isStart ? 4.6 : 2.9, 0, Math.PI * 2);
        ctx.fill();

        // Top-left peg specular glint
        ctx.fillStyle = isStart ? 'rgba(218, 252, 224, 0.75)' : 'rgba(255, 250, 236, 0.65)';
        ctx.beginPath();
        ctx.arc(px - 0.9, py - 0.9, isStart ? 1.5 : 1.0, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    // 8. Completed organic botanical vines
    curSession.completedLoops.forEach((loop, loopIdx) => {
      drawBotanicalVine(ctx, loop.points, m, 'COMPLETED', loopIdx, null);
    });

    // 9. Active growing vine
    if (activePts.length > 0) {
      const overBudget = activePts.length - 1 > curSession.remainingVine;
      drawBotanicalVine(
        ctx,
        activePts,
        m,
        overBudget ? 'OVER_BUDGET' : 'ACTIVE',
        curSession.completedLoops.length,
        pointerPxRef.current
      );
    }

    // 10. Flash feedback effect
    if (flashRef.current) {
      flashRef.current.progress += dt * 3.1;
      if (flashRef.current.progress >= 1) {
        flashRef.current = null;
      } else {
        needsMoreFrames = true;
        const alpha = 1 - flashRef.current.progress;
        ctx.save();
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        ctx.lineWidth = flashRef.current.kind === 'VALID' ? 10 : 7;
        ctx.strokeStyle =
          flashRef.current.kind === 'VALID'
            ? `rgba(110, 212, 130, ${alpha * 0.65})`
            : `rgba(214, 92, 78, ${alpha * 0.72})`;
        ctx.beginPath();
        flashRef.current.points.forEach((pt, idx) => {
          const px = m.boardLeft + pt.x * m.cellSize;
          const py = m.boardTop + pt.y * m.cellSize;
          if (idx === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        ctx.stroke();
        ctx.restore();
      }
    }

    // 11. Particles
    if (particlesRef.current.length > 0) {
      needsMoreFrames = true;
      const alive: Particle[] = [];
      for (const p of particlesRef.current) {
        p.life += dt;
        if (p.life < p.maxLife) {
          p.x += p.vx * dt;
          p.y += p.vy * dt;
          p.vy += 36 * dt;
          p.alpha = 1 - p.life / p.maxLife;
          ctx.save();
          ctx.globalAlpha = Math.max(0, p.alpha);
          ctx.fillStyle = p.color;
          ctx.beginPath();
          ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
          ctx.fill();
          ctx.restore();
          alive.push(p);
        }
      }
      particlesRef.current = alive;
    }

    // 12. Floating Dewdrop banners ("+4 Vine")
    if (bannersRef.current.length > 0) {
      needsMoreFrames = true;
      const aliveBanners: FloatingBanner[] = [];
      for (const b of bannersRef.current) {
        b.life += dt;
        if (b.life < b.maxLife) {
          const t = b.life / b.maxLife;
          const yOffset = -t * 28;
          ctx.save();
          ctx.globalAlpha = Math.max(0, 1 - Math.pow(t, 1.6));
          ctx.font = '700 13px "Plus Jakarta Sans", sans-serif';
          ctx.textAlign = 'center';
          ctx.strokeStyle = 'rgba(250, 246, 238, 0.95)';
          ctx.lineWidth = 3.5;
          ctx.strokeText(b.text, b.x, b.y + yOffset);
          ctx.fillStyle = b.color;
          ctx.fillText(b.text, b.x, b.y + yOffset);
          ctx.restore();
          aliveBanners.push(b);
        }
      }
      bannersRef.current = aliveBanners;
    }

    ctx.restore();

    if (needsMoreFrames) {
      rafRef.current = requestAnimationFrame(drawScene);
    } else {
      rafRef.current = null;
      lastTimeRef.current = 0;
    }
  }, []);

  const requestRender = useCallback(() => {
    if (rafRef.current === null) {
      rafRef.current = requestAnimationFrame(drawScene);
    }
  }, [drawScene]);

  useEffect(() => {
    const prev = sessionRef.current;
    sessionRef.current = session;

    if (
      prev.level.id !== session.level.id ||
      session.completedLoops.length < prev.completedLoops.length
    ) {
      bloomAnimMapRef.current.clear();
      particlesRef.current = [];
      bannersRef.current = [];
      flashRef.current = null;
      activePointsRef.current = [];
      isDrawingRef.current = false;
      prevCollectedDewRef.current = new Set(
        session.dewdrops.filter((d) => d.collected).map((d) => `${d.col},${d.row}`)
      );
      onActiveVineLengthChange(0);
    }

    const m = metricsRef.current;

    for (const f of session.flowers) {
      const key = `${f.col},${f.row}`;
      if (f.state === 'BLOOMING' && !bloomAnimMapRef.current.has(key)) {
        bloomAnimMapRef.current.set(key, 0);
        const cx = m.boardLeft + (f.col + 0.5) * m.cellSize;
        const cy = m.boardTop + (f.row + 0.5) * m.cellSize;
        const colors = [f.petalColor, '#F8DF7B', '#FFFFFF', '#A3D977'];
        for (let i = 0; i < 12; i++) {
          const angle = (Math.PI * 2 * i) / 12 + (i % 3) * 0.2;
          const speed = 28 + (i % 4) * 14;
          particlesRef.current.push({
            x: cx,
            y: cy,
            vx: Math.cos(angle) * speed,
            vy: Math.sin(angle) * speed - 18,
            radius: 2.2 + (i % 3) * 1.1,
            color: colors[i % colors.length],
            alpha: 1,
            life: 0,
            maxLife: 0.65 + (i % 3) * 0.14,
          });
        }
      } else if (f.state === 'BUD') {
        bloomAnimMapRef.current.delete(key);
      }
    }

    for (const d of session.dewdrops) {
      const key = `${d.col},${d.row}`;
      if (d.collected && !prevCollectedDewRef.current.has(key)) {
        prevCollectedDewRef.current.add(key);
        const cx = m.boardLeft + (d.col + 0.5) * m.cellSize;
        const cy = m.boardTop + (d.row + 0.5) * m.cellSize;
        const aquaColors = ['#4FB4D8', '#89D8F2', '#E2F8FF', '#58C4A0'];
        for (let i = 0; i < 10; i++) {
          const angle = (Math.PI * 2 * i) / 10;
          const speed = 24 + (i % 3) * 14;
          particlesRef.current.push({
            x: cx,
            y: cy,
            vx: Math.cos(angle) * speed,
            vy: Math.sin(angle) * speed - 16,
            radius: 2 + (i % 2) * 1.2,
            color: aquaColors[i % aquaColors.length],
            alpha: 1,
            life: 0,
            maxLife: 0.55 + (i % 3) * 0.12,
          });
        }
        bannersRef.current.push({
          x: cx,
          y: cy - m.cellSize * 0.15,
          text: `+${d.vineBonus} Vine`,
          color: '#196F8C',
          life: 0,
          maxLife: 1.05,
        });
      }
    }

    requestRender();
  }, [session, onActiveVineLengthChange, requestRender]);

  const computeMetrics = useCallback(() => {
    const canvas = canvasRef.current;
    const container = containerRef.current;
    if (!canvas || !container) return;

    const rect = container.getBoundingClientRect();
    const size = Math.max(240, Math.min(rect.width, rect.height));
    const dpr = Math.min(window.devicePixelRatio || 1, 2.5);

    canvas.width = Math.round(size * dpr);
    canvas.height = Math.round(size * dpr);
    canvas.style.width = `${size}px`;
    canvas.style.height = `${size}px`;

    const padding = Math.max(20, Math.round(size * 0.065));
    const usable = size - padding * 2;
    const cols = sessionRef.current.level.cols;
    const rows = sessionRef.current.level.rows;
    const cellSize = usable / Math.max(cols, rows);
    const boardW = cellSize * cols;
    const boardH = cellSize * rows;

    metricsRef.current = {
      width: size,
      height: size,
      boardLeft: (size - boardW) / 2,
      boardTop: (size - boardH) / 2,
      cellSize,
    };
  }, []);

  useEffect(() => {
    computeMetrics();
    requestRender();

    const container = containerRef.current;
    if (!container) return;
    const observer = new ResizeObserver(() => {
      computeMetrics();
      requestRender();
    });
    observer.observe(container);

    return () => {
      observer.disconnect();
      if (rafRef.current !== null) {
        cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
    };
  }, [computeMetrics, requestRender]);

  const getLocalCoords = (e: React.PointerEvent<HTMLCanvasElement>): { x: number; y: number } => {
    const canvas = canvasRef.current!;
    const rect = canvas.getBoundingClientRect();
    return {
      x: e.clientX - rect.left,
      y: e.clientY - rect.top,
    };
  };

  const findNearestIntersection = (
    px: number,
    py: number,
    toleranceFactor = 0.44
  ): GridPoint | null => {
    const m = metricsRef.current;
    const { cols, rows } = sessionRef.current.level;
    const gx = Math.round((px - m.boardLeft) / m.cellSize);
    const gy = Math.round((py - m.boardTop) / m.cellSize);
    if (gx < 0 || gx > cols || gy < 0 || gy > rows) return null;
    const ix = m.boardLeft + gx * m.cellSize;
    const iy = m.boardTop + gy * m.cellSize;
    const dist = Math.hypot(px - ix, py - iy);
    if (dist <= m.cellSize * toleranceFactor) {
      return { x: gx, y: gy };
    }
    return null;
  };

  const tryStepToward = (target: GridPoint): { closed: boolean; closedPoints?: GridPoint[] } => {
    const curSession = sessionRef.current;
    const { cols, rows } = curSession.level;
    const pts = activePointsRef.current;
    if (pts.length === 0) return { closed: false };

    const last = pts[pts.length - 1];
    if (pointEquals(last, target)) return { closed: false };

    if (last.x === target.x || last.y === target.y) {
      const dx = Math.sign(target.x - last.x);
      const dy = Math.sign(target.y - last.y);
      let cx = last.x;
      let cy = last.y;
      while (cx !== target.x || cy !== target.y) {
        const nextPt = { x: cx + dx, y: cy + dy };
        const check = canAppendPoint(activePointsRef.current, nextPt, cols, rows);
        if (!check.allowed) {
          if (check.reason === 'SELF_INTERSECTING' || check.reason === 'REPEATED_EDGE') {
            onFeedback(
              check.reason === 'REPEATED_EDGE'
                ? 'Cannot trace over the same vine edge.'
                : 'Vine paths cannot cross themselves.',
              true
            );
          }
          break;
        }
        activePointsRef.current = [...activePointsRef.current, nextPt];
        const segCount = activePointsRef.current.length - 1;
        onActiveVineLengthChange(segCount);

        if (check.closesLoop) {
          return { closed: true, closedPoints: activePointsRef.current };
        }
        soundManager.playDrawSegment(segCount);
        if (segCount > curSession.remainingVine) {
          onFeedback(`Vine budget exceeded (${segCount}/${curSession.remainingVine}).`, true);
        } else {
          onFeedback(null);
        }
        cx = nextPt.x;
        cy = nextPt.y;
      }
      return { closed: false };
    }

    const pointer = pointerPxRef.current;
    const candidates: GridPoint[] = [];
    const stepX = { x: last.x + Math.sign(target.x - last.x), y: last.y };
    const stepY = { x: last.x, y: last.y + Math.sign(target.y - last.y) };
    if (canAppendPoint(pts, stepX, cols, rows).allowed) candidates.push(stepX);
    if (canAppendPoint(pts, stepY, cols, rows).allowed) candidates.push(stepY);

    if (candidates.length === 1) {
      return tryStepToward(candidates[0]);
    } else if (candidates.length === 2 && pointer) {
      const m = metricsRef.current;
      const d0 = Math.hypot(
        pointer.x - (m.boardLeft + candidates[0].x * m.cellSize),
        pointer.y - (m.boardTop + candidates[0].y * m.cellSize)
      );
      const d1 = Math.hypot(
        pointer.x - (m.boardLeft + candidates[1].x * m.cellSize),
        pointer.y - (m.boardTop + candidates[1].y * m.cellSize)
      );
      return tryStepToward(d0 <= d1 ? candidates[0] : candidates[1]);
    }

    return { closed: false };
  };

  const finishClosedLoop = (closedPoints: GridPoint[]) => {
    isDrawingRef.current = false;
    pointerPxRef.current = null;
    activePointsRef.current = [];
    onActiveVineLengthChange(0);

    const result = onSubmitLoop(closedPoints);
    if (result.valid) {
      flashRef.current = { points: closedPoints, kind: 'VALID', progress: 0 };
      onFeedback(null);
    } else {
      flashRef.current = { points: closedPoints, kind: 'INVALID', progress: 0 };
      soundManager.playInvalidPath();
      onFeedback(result.message ?? 'Invalid vine loop.', true);
    }
    requestRender();
  };

  const cancelActivePath = () => {
    if (!isDrawingRef.current) return;
    const pts = activePointsRef.current;
    isDrawingRef.current = false;
    pointerPxRef.current = null;
    activePointsRef.current = [];
    onActiveVineLengthChange(0);

    if (pts.length >= 3) {
      const snapCheck = validateClosedLoop(pts, {
        cols: sessionRef.current.level.cols,
        rows: sessionRef.current.level.rows,
        unbloomedFlowerKeys: new Set(),
        allFlowerGroupSizes: new Map(),
        dewdropsByKey: new Map(),
        obstacleKeys: new Set(),
        remainingLoops: sessionRef.current.remainingLoops,
        remainingVine: sessionRef.current.remainingVine,
      });
      if (snapCheck.reason === 'NOT_CLOSED') {
        onFeedback('Return to the starting dot to close the loop.', false);
      }
    }
    requestRender();
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (disabled || sessionRef.current.status !== 'PLAYING') return;
    const { x, y } = getLocalCoords(e);
    const pt = findNearestIntersection(x, y, 0.45);
    if (!pt) return;

    e.currentTarget.setPointerCapture(e.pointerId);
    isDrawingRef.current = true;
    activePointsRef.current = [pt];
    pointerPxRef.current = { x, y };
    hoverPointRef.current = pt;
    onActiveVineLengthChange(0);
    onFeedback(null);
    soundManager.playStartVine();
    requestRender();
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const { x, y } = getLocalCoords(e);
    const nearest = findNearestIntersection(x, y, isDrawingRef.current ? 0.48 : 0.42);
    hoverPointRef.current = nearest;

    if (!isDrawingRef.current) {
      requestRender();
      return;
    }

    pointerPxRef.current = { x, y };
    if (nearest) {
      const outcome = tryStepToward(nearest);
      if (outcome.closed && outcome.closedPoints) {
        if (e.currentTarget.hasPointerCapture(e.pointerId)) {
          e.currentTarget.releasePointerCapture(e.pointerId);
        }
        finishClosedLoop(outcome.closedPoints);
        return;
      }
    }
    requestRender();
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (e.currentTarget.hasPointerCapture(e.pointerId)) {
      e.currentTarget.releasePointerCapture(e.pointerId);
    }
    cancelActivePath();
  };

  const handlePointerCancel = () => {
    cancelActivePath();
  };

  return (
    <div
      ref={containerRef}
      className="relative flex items-center justify-center w-full h-full min-h-[260px] select-none touch-none"
    >
      <canvas
        ref={canvasRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerCancel}
        className="block touch-none cursor-crosshair"
        aria-label={`Bloombound ${session.level.cols} by ${session.level.rows} garden board`}
      />
    </div>
  );
};

// --- Canvas Botanical Drawing Helpers ---

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
): void {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.lineTo(x + w - r, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + r);
  ctx.lineTo(x + w, y + h - r);
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  ctx.lineTo(x + r, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - r);
  ctx.lineTo(x, y + r);
  ctx.quadraticCurveTo(x, y, x + r, y);
  ctx.closePath();
}

function drawRock(
  ctx: CanvasRenderingContext2D,
  obs: ObstacleEntity,
  m: BoardMetrics
): void {
  const cx = m.boardLeft + (obs.col + 0.5) * m.cellSize;
  const cy = m.boardTop + (obs.row + 0.5) * m.cellSize;
  const r = m.cellSize * 0.34;

  ctx.save();
  ctx.fillStyle = 'rgba(46, 44, 38, 0.2)';
  ctx.beginPath();
  ctx.ellipse(cx + 1.5, cy + r * 0.58, r * 0.95, r * 0.42, 0, 0, Math.PI * 2);
  ctx.fill();

  ctx.beginPath();
  if (obs.variant === 0) {
    ctx.moveTo(cx - r * 0.85, cy + r * 0.35);
    ctx.quadraticCurveTo(cx - r * 0.92, cy - r * 0.45, cx - r * 0.2, cy - r * 0.72);
    ctx.quadraticCurveTo(cx + r * 0.65, cy - r * 0.78, cx + r * 0.88, cy - r * 0.05);
    ctx.quadraticCurveTo(cx + r * 0.92, cy + r * 0.55, cx + r * 0.2, cy + r * 0.62);
    ctx.quadraticCurveTo(cx - r * 0.55, cy + r * 0.64, cx - r * 0.85, cy + r * 0.35);
  } else if (obs.variant === 1) {
    ctx.moveTo(cx - r * 0.88, cy + r * 0.25);
    ctx.quadraticCurveTo(cx - r * 0.72, cy - r * 0.68, cx + r * 0.1, cy - r * 0.68);
    ctx.quadraticCurveTo(cx + r * 0.9, cy - r * 0.52, cx + r * 0.82, cy + r * 0.32);
    ctx.quadraticCurveTo(cx + r * 0.35, cy + r * 0.66, cx - r * 0.4, cy + r * 0.58);
    ctx.closePath();
  } else {
    ctx.moveTo(cx - r * 0.8, cy + r * 0.4);
    ctx.quadraticCurveTo(cx - r * 0.95, cy - r * 0.32, cx - r * 0.08, cy - r * 0.74);
    ctx.quadraticCurveTo(cx + r * 0.82, cy - r * 0.6, cx + r * 0.86, cy + r * 0.22);
    ctx.quadraticCurveTo(cx + r * 0.4, cy + r * 0.65, cx - r * 0.8, cy + r * 0.4);
  }
  ctx.closePath();

  const grad = ctx.createLinearGradient(cx - r, cy - r, cx + r, cy + r);
  grad.addColorStop(0, '#9E9C93');
  grad.addColorStop(0.55, '#7F7D75');
  grad.addColorStop(1, '#64625B');
  ctx.fillStyle = grad;
  ctx.fill();

  // Matte chiseled upper stone plane + natural mineral flecks (no plastic glare)
  ctx.fillStyle = 'rgba(244, 239, 226, 0.20)';
  ctx.beginPath();
  ctx.ellipse(cx - r * 0.18, cy - r * 0.28, r * 0.48, r * 0.22, -0.25, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = 'rgba(64, 60, 54, 0.28)';
  ctx.beginPath();
  ctx.arc(cx - r * 0.34, cy + r * 0.18, 1.3, 0, Math.PI * 2);
  ctx.arc(cx + r * 0.12, cy + r * 0.32, 1.1, 0, Math.PI * 2);
  ctx.arc(cx - r * 0.06, cy - r * 0.05, 1.0, 0, Math.PI * 2);
  ctx.fill();

  // Dual-tone botanical moss cushion
  ctx.fillStyle = '#4E7840';
  ctx.beginPath();
  ctx.arc(cx + r * 0.34, cy - r * 0.35, r * 0.19, 0, Math.PI * 2);
  ctx.arc(cx + r * 0.51, cy - r * 0.22, r * 0.13, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#77A65C';
  ctx.beginPath();
  ctx.arc(cx + r * 0.31, cy - r * 0.38, r * 0.10, 0, Math.PI * 2);
  ctx.arc(cx + r * 0.48, cy - r * 0.25, r * 0.07, 0, Math.PI * 2);
  ctx.fill();

  ctx.restore();
}

function drawDewdrop(
  ctx: CanvasRenderingContext2D,
  dew: DewdropEntity,
  m: BoardMetrics
): void {
  const cx = m.boardLeft + (dew.col + 0.5) * m.cellSize;
  const cy = m.boardTop + (dew.row + 0.5) * m.cellSize;
  const r = m.cellSize * 0.27;

  ctx.save();
  // Soft aqua aura
  const halo = ctx.createRadialGradient(cx, cy, r * 0.2, cx, cy, r * 1.55);
  halo.addColorStop(0, 'rgba(92, 198, 232, 0.32)');
  halo.addColorStop(1, 'rgba(92, 198, 232, 0)');
  ctx.fillStyle = halo;
  ctx.beginPath();
  ctx.arc(cx, cy, r * 1.55, 0, Math.PI * 2);
  ctx.fill();

  // Contact shadow
  ctx.fillStyle = 'rgba(36, 54, 34, 0.2)';
  ctx.beginPath();
  ctx.ellipse(cx + 1, cy + r * 0.62, r * 0.96, r * 0.35, -0.08, 0, Math.PI * 2);
  ctx.fill();

  // Resting cupped leaf pad beneath droplet
  const padGrad = ctx.createLinearGradient(cx - r, cy + r * 0.2, cx + r, cy + r * 0.8);
  padGrad.addColorStop(0, '#6FB36A');
  padGrad.addColorStop(1, '#448248');
  ctx.fillStyle = padGrad;
  ctx.beginPath();
  ctx.ellipse(cx, cy + r * 0.52, r * 0.96, r * 0.38, -0.1, 0, Math.PI * 2);
  ctx.fill();

  // Teardrop crystal water droplet
  ctx.beginPath();
  ctx.moveTo(cx, cy - r * 1.04);
  ctx.bezierCurveTo(cx + r * 0.96, cy - r * 0.15, cx + r * 0.9, cy + r * 0.65, cx, cy + r * 0.65);
  ctx.bezierCurveTo(cx - r * 0.9, cy + r * 0.65, cx - r * 0.96, cy - r * 0.15, cx, cy - r * 1.04);
  ctx.closePath();

  const grad = ctx.createLinearGradient(cx - r * 0.5, cy - r, cx + r * 0.5, cy + r);
  grad.addColorStop(0, '#BCEFFF');
  grad.addColorStop(0.5, '#41B4DA');
  grad.addColorStop(1, '#1E7294');
  ctx.fillStyle = grad;
  ctx.fill();

  ctx.strokeStyle = 'rgba(255,255,255,0.68)';
  ctx.lineWidth = 1.25;
  ctx.stroke();

  // Lower internal caustic crescent
  ctx.fillStyle = 'rgba(198, 246, 255, 0.45)';
  ctx.beginPath();
  ctx.ellipse(cx + r * 0.12, cy + r * 0.32, r * 0.38, r * 0.14, -0.25, 0, Math.PI * 2);
  ctx.fill();

  // Glossy top-left specular catchlight
  ctx.fillStyle = 'rgba(255, 255, 255, 0.88)';
  ctx.beginPath();
  ctx.ellipse(cx - r * 0.25, cy - r * 0.14, r * 0.15, r * 0.28, -0.35, 0, Math.PI * 2);
  ctx.fill();

  // Enamel "+N" badge with subtle drop shadow
  const pillY = cy + r * 0.86;
  ctx.save();
  ctx.shadowColor = 'rgba(22, 68, 86, 0.22)';
  ctx.shadowBlur = 4;
  ctx.shadowOffsetY = 1.5;
  ctx.fillStyle = '#FCF9F2';
  ctx.strokeStyle = '#2B7D9E';
  ctx.lineWidth = 1.35;
  drawRoundedRect(ctx, cx - 13.5, pillY - 7.5, 27, 15, 7.5);
  ctx.fill();
  ctx.restore();
  ctx.strokeStyle = '#2B7D9E';
  ctx.lineWidth = 1.35;
  drawRoundedRect(ctx, cx - 13.5, pillY - 7.5, 27, 15, 7.5);
  ctx.stroke();

  ctx.fillStyle = '#155670';
  ctx.font = `700 ${Math.max(10, Math.round(m.cellSize * 0.17))}px "Plus Jakarta Sans", sans-serif`;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(`+${dew.vineBonus}`, cx, pillY + 0.5);

  ctx.restore();
}

function easeOutBack(t: number): number {
  const c1 = 1.70158;
  const c3 = c1 + 1;
  return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
}

function drawFlower(
  ctx: CanvasRenderingContext2D,
  flower: FlowerEntity,
  progress: number,
  m: BoardMetrics
): void {
  const cx = m.boardLeft + (flower.col + 0.5) * m.cellSize;
  const cy = m.boardTop + (flower.row + 0.5) * m.cellSize;
  const maxR = m.cellSize * 0.33;

  ctx.save();

  ctx.fillStyle = 'rgba(38, 50, 30, 0.18)';
  ctx.beginPath();
  ctx.ellipse(cx + 0.8, cy + maxR * 0.67, maxR * 0.74, maxR * 0.3, 0, 0, Math.PI * 2);
  ctx.fill();

  // Calyx leaves with sunlit upper edge
  ctx.fillStyle = progress > 0.3 ? '#4B8B4E' : '#61965B';
  ctx.beginPath();
  ctx.ellipse(cx - maxR * 0.46, cy + maxR * 0.28, maxR * 0.38, maxR * 0.18, -0.5, 0, Math.PI * 2);
  ctx.ellipse(cx + maxR * 0.46, cy + maxR * 0.28, maxR * 0.38, maxR * 0.18, 0.5, 0, Math.PI * 2);
  ctx.fill();

  if (progress <= 0.02) {
    const budR = maxR * 0.52;
    ctx.strokeStyle = '#4B7D46';
    ctx.lineWidth = Math.max(2.2, m.cellSize * 0.045);
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(cx, cy + maxR * 0.45);
    ctx.lineTo(cx, cy + budR * 0.2);
    ctx.stroke();

    const budGrad = ctx.createLinearGradient(cx - budR * 0.3, cy - budR, cx + budR * 0.3, cy + budR * 0.4);
    budGrad.addColorStop(0, mixHexWithWhite(flower.petalColor, 0.34));
    budGrad.addColorStop(1, flower.petalColor);
    ctx.fillStyle = budGrad;
    ctx.beginPath();
    ctx.moveTo(cx, cy - budR * 1.05);
    ctx.quadraticCurveTo(cx + budR * 0.9, cy - budR * 0.15, cx, cy + budR * 0.45);
    ctx.quadraticCurveTo(cx - budR * 0.9, cy - budR * 0.15, cx, cy - budR * 1.05);
    ctx.fill();

    // Soft botanical fold line on bud
    ctx.strokeStyle = mixHexWithWhite(flower.petalColor, -0.18);
    ctx.lineWidth = 1.0;
    ctx.beginPath();
    ctx.moveTo(cx, cy - budR * 0.92);
    ctx.quadraticCurveTo(cx + budR * 0.14, cy - budR * 0.25, cx, cy + budR * 0.18);
    ctx.stroke();

    ctx.fillStyle = '#457944';
    ctx.beginPath();
    ctx.moveTo(cx - budR * 0.68, cy - budR * 0.05);
    ctx.quadraticCurveTo(cx, cy + budR * 0.72, cx + budR * 0.68, cy - budR * 0.05);
    ctx.quadraticCurveTo(cx, cy + budR * 0.34, cx - budR * 0.68, cy - budR * 0.05);
    ctx.fill();
  } else {
    const glowAlpha = progress < 1 ? 0.34 * Math.sin(progress * Math.PI) + 0.12 : 0.14;
    const glow = ctx.createRadialGradient(cx, cy, maxR * 0.1, cx, cy, maxR * 1.28);
    glow.addColorStop(0, `rgba(255, 240, 176, ${glowAlpha})`);
    glow.addColorStop(1, 'rgba(255, 240, 176, 0)');
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(cx, cy, maxR * 1.28, 0, Math.PI * 2);
    ctx.fill();

    ctx.save();
    const scale = 0.58 + 0.42 * easeOutBack(progress);
    ctx.translate(cx, cy);
    ctx.scale(scale, scale);

    const petalCount = flower.variety === 'daisy' ? 7 : flower.variety === 'lavender' ? 6 : 5;
    const openAngle = (Math.PI * 2) / petalCount;
    const petalSpread = 0.25 + 0.75 * progress;

    for (let i = 0; i < petalCount; i++) {
      ctx.save();
      ctx.rotate(i * openAngle - Math.PI / 2);
      const pLen = maxR * (0.55 + 0.38 * petalSpread);
      const pWid = maxR * (flower.variety === 'daisy' ? 0.34 : 0.46);

      const pGrad = ctx.createLinearGradient(0, -pLen * 1.1, 0, 0);
      pGrad.addColorStop(0, mixHexWithWhite(flower.petalColor, 0.22));
      pGrad.addColorStop(0.75, flower.petalColor);
      pGrad.addColorStop(1, mixHexWithWhite(flower.petalColor, -0.08));
      ctx.fillStyle = pGrad;

      ctx.beginPath();
      ctx.ellipse(0, -pLen * 0.56, pWid, pLen * 0.54, 0, 0, Math.PI * 2);
      ctx.fill();

      // Delicate silky petal center vein
      ctx.strokeStyle = 'rgba(255, 250, 236, 0.26)';
      ctx.lineWidth = 1.0;
      ctx.beginPath();
      ctx.moveTo(0, -pLen * 0.22);
      ctx.lineTo(0, -pLen * 0.86);
      ctx.stroke();
      ctx.restore();
    }

    // Center stamen crown + golden dots
    ctx.fillStyle = flower.centerColor;
    ctx.beginPath();
    ctx.arc(0, 0, maxR * 0.31, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = 'rgba(255, 238, 170, 0.68)';
    for (let s = 0; s < 6; s++) {
      const sa = (s * Math.PI) / 3;
      ctx.beginPath();
      ctx.arc(Math.cos(sa) * maxR * 0.2, Math.sin(sa) * maxR * 0.2, maxR * 0.045, 0, Math.PI * 2);
      ctx.fill();
    }

    ctx.fillStyle = 'rgba(255, 246, 200, 0.6)';
    ctx.beginPath();
    ctx.arc(-maxR * 0.08, -maxR * 0.08, maxR * 0.1, 0, Math.PI * 2);
    ctx.fill();

    ctx.restore();
  }

  // Glazed porcelain Harmony Bud exact flower-count medallion
  if (flower.requiredGroupSize !== null) {
    const badgeR = Math.max(8.5, m.cellSize * 0.155);
    const bx = cx + maxR * 0.62;
    const by = cy + maxR * 0.58;
    const isOne = flower.requiredGroupSize === 1;

    ctx.save();
    ctx.shadowColor = 'rgba(30, 44, 28, 0.24)';
    ctx.shadowBlur = 4;
    ctx.shadowOffsetY = 1.5;
    ctx.fillStyle = progress > 0.5 ? '#E9F5E5' : '#FCF8EE';
    ctx.beginPath();
    ctx.arc(bx, by, badgeR, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();

    ctx.strokeStyle = isOne ? '#B76838' : '#3C6E47';
    ctx.lineWidth = 1.65;
    ctx.beginPath();
    ctx.arc(bx, by, badgeR, 0, Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = isOne ? '#8F461B' : '#1E3F28';
    ctx.font = `700 ${Math.max(10, Math.round(badgeR * 1.25))}px "Plus Jakarta Sans", sans-serif`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(String(flower.requiredGroupSize), bx, by + 0.5);
  }

  ctx.restore();
}

/**
 * Draws an organic botanical climbing vine with wavy stem, intertwined secondary tendril,
 * spiral curlicues at corners, veined leaves, and tiny blossoms on completed loops.
 */
function drawBotanicalVine(
  ctx: CanvasRenderingContext2D,
  points: GridPoint[],
  m: BoardMetrics,
  mode: 'COMPLETED' | 'ACTIVE' | 'OVER_BUDGET',
  seedOffset: number,
  pointerPx?: { x: number; y: number } | null
): void {
  if (points.length === 0) return;

  ctx.save();
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';

  const baseWidth = Math.max(3.8, m.cellSize * 0.088);
  const waveAmp = m.cellSize * 0.042;
  const braidAmp = m.cellSize * 0.062;
  const subSteps = 6;

  if (points.length >= 2) {
    // Build organic wavy main stem & intertwined tendril coordinates
    const mainPts: Array<{ x: number; y: number }> = [];
    const braidPts: Array<{ x: number; y: number }> = [];

    for (let i = 0; i < points.length - 1; i++) {
      const a = points[i];
      const b = points[i + 1];
      const ax = m.boardLeft + a.x * m.cellSize;
      const ay = m.boardTop + a.y * m.cellSize;
      const bx = m.boardLeft + b.x * m.cellSize;
      const by = m.boardTop + b.y * m.cellSize;

      // Unit normal perpendicular to edge
      const len = Math.hypot(bx - ax, by - ay) || 1;
      const nx = -(by - ay) / len;
      const ny = (bx - ax) / len;

      const startIdx = i === 0 ? 0 : 1;
      for (let s = startIdx; s <= subSteps; s++) {
        const t = s / subSteps;
        const px = ax + (bx - ax) * t;
        const py = ay + (by - ay) * t;
        // Sin(pi * t) is 0 at grid intersections so segments meet cleanly at dots
        const sign = (i + seedOffset) % 2 === 0 ? 1 : -1;
        const mainOffset = Math.sin(t * Math.PI) * waveAmp * sign;
        const braidOffset = Math.sin(t * Math.PI * 2) * braidAmp * -sign;

        mainPts.push({ x: px + nx * mainOffset, y: py + ny * mainOffset });
        braidPts.push({ x: px + nx * braidOffset, y: py + ny * braidOffset });
      }
    }

    // 1. Ground shadow under vine
    ctx.strokeStyle = 'rgba(26, 48, 28, 0.2)';
    ctx.lineWidth = baseWidth + 2;
    ctx.beginPath();
    mainPts.forEach((p, idx) => {
      if (idx === 0) ctx.moveTo(p.x, p.y + 2);
      else ctx.lineTo(p.x, p.y + 2);
    });
    ctx.stroke();

    // 2. Main woody-green vine stem
    ctx.strokeStyle =
      mode === 'OVER_BUDGET'
        ? '#B84A3E'
        : mode === 'ACTIVE'
        ? '#2F7D43'
        : '#266137';
    ctx.lineWidth = baseWidth;
    ctx.beginPath();
    mainPts.forEach((p, idx) => {
      if (idx === 0) ctx.moveTo(p.x, p.y);
      else ctx.lineTo(p.x, p.y);
    });
    ctx.stroke();

    // 3. Soft sun highlight along main stem
    ctx.strokeStyle =
      mode === 'OVER_BUDGET'
        ? '#DF8478'
        : mode === 'ACTIVE'
        ? '#5BB067'
        : '#4A8D56';
    ctx.lineWidth = Math.max(1.5, baseWidth * 0.36);
    ctx.stroke();

    // 4. Intertwined climbing secondary tendril
    ctx.strokeStyle =
      mode === 'OVER_BUDGET'
        ? 'rgba(219, 128, 114, 0.85)'
        : mode === 'ACTIVE'
        ? 'rgba(116, 198, 110, 0.9)'
        : 'rgba(92, 166, 98, 0.88)';
    ctx.lineWidth = Math.max(1.5, baseWidth * 0.42);
    ctx.beginPath();
    braidPts.forEach((p, idx) => {
      if (idx === 0) ctx.moveTo(p.x, p.y);
      else ctx.lineTo(p.x, p.y);
    });
    ctx.stroke();

    // 5. Lush veined leaves along every segment + curled tendrils at corners
    for (let i = 0; i < points.length - 1; i++) {
      const a = points[i];
      const b = points[i + 1];
      const ax = m.boardLeft + a.x * m.cellSize;
      const ay = m.boardTop + a.y * m.cellSize;
      const bx = m.boardLeft + b.x * m.cellSize;
      const by = m.boardTop + b.y * m.cellSize;
      const angle = Math.atan2(by - ay, bx - ax);

      // Alternating leaf pair along segment
      const t1 = 0.34;
      const t2 = 0.72;
      const side1 = (i + seedOffset) % 2 === 0 ? 1 : -1;
      drawVeinedLeaf(
        ctx,
        ax + (bx - ax) * t1,
        ay + (by - ay) * t1,
        angle + side1 * 0.82,
        baseWidth * 1.45,
        mode === 'OVER_BUDGET'
      );

      if (mode === 'COMPLETED' || i % 2 === 0) {
        drawVeinedLeaf(
          ctx,
          ax + (bx - ax) * t2,
          ay + (by - ay) * t2,
          angle - side1 * 0.88,
          baseWidth * 1.25,
          mode === 'OVER_BUDGET'
        );
      }

      // Curled spiral tendril at 90-degree corners
      if (i > 0) {
        const prev = points[i - 1];
        const prevDx = a.x - prev.x;
        const prevDy = a.y - prev.y;
        const curDx = b.x - a.x;
        const curDy = b.y - a.y;
        if (prevDx !== curDx || prevDy !== curDy) {
          const outAngle = Math.atan2(-(prevDy + curDy), -(prevDx + curDx));
          drawSpiralTendril(
            ctx,
            ax,
            ay,
            outAngle,
            m.cellSize * 0.13,
            mode === 'OVER_BUDGET' ? '#D2796A' : '#58A360'
          );
        }
      }

      // Tiny cream vine blossoms on completed loops
      if (mode === 'COMPLETED' && (i + seedOffset) % 3 === 1) {
        const fx = (ax + bx) * 0.5 + Math.cos(angle + Math.PI / 2) * (baseWidth * 0.8);
        const fy = (ay + by) * 0.5 + Math.sin(angle + Math.PI / 2) * (baseWidth * 0.8);
        drawTinyVineBlossom(ctx, fx, fy, Math.max(2.6, baseWidth * 0.55));
      }
    }
  }

  // Growing tendril tip toward pointer while dragging
  if (mode !== 'COMPLETED' && pointerPx) {
    const last = points[points.length - 1];
    const lx = m.boardLeft + last.x * m.cellSize;
    const ly = m.boardTop + last.y * m.cellSize;
    const dist = Math.hypot(pointerPx.x - lx, pointerPx.y - ly);
    if (dist > 4 && dist < m.cellSize * 1.4) {
      ctx.strokeStyle = 'rgba(58, 145, 80, 0.42)';
      ctx.lineWidth = 2.4;
      ctx.setLineDash([4, 4]);
      ctx.beginPath();
      ctx.moveTo(lx, ly);
      ctx.lineTo(pointerPx.x, pointerPx.y);
      ctx.stroke();
      ctx.setLineDash([]);
    }
  }

  ctx.restore();
}

function drawVeinedLeaf(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  angle: number,
  size: number,
  isWarn: boolean
): void {
  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(angle);

  // Leaf body
  ctx.fillStyle = isWarn ? '#D67B6C' : '#4E9E58';
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.quadraticCurveTo(size * 0.55, -size * 0.52, size * 1.12, 0);
  ctx.quadraticCurveTo(size * 0.55, size * 0.52, 0, 0);
  ctx.fill();

  // Lighter top half highlight
  ctx.fillStyle = isWarn ? '#E89D90' : '#6CBF72';
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.quadraticCurveTo(size * 0.55, -size * 0.52, size * 1.12, 0);
  ctx.lineTo(0, 0);
  ctx.fill();

  // Delicate center vein
  ctx.strokeStyle = isWarn ? '#A64D40' : '#2C6A38';
  ctx.lineWidth = 0.9;
  ctx.beginPath();
  ctx.moveTo(size * 0.08, 0);
  ctx.lineTo(size * 0.9, 0);
  ctx.stroke();

  ctx.restore();
}

function drawSpiralTendril(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  angle: number,
  maxR: number,
  color: string
): void {
  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(angle);
  ctx.strokeStyle = color;
  ctx.lineWidth = 1.4;
  ctx.beginPath();
  const turns = 1.45;
  const steps = 16;
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const theta = t * turns * Math.PI * 2;
    const r = maxR * (0.25 + 0.75 * t) * (1 - 0.55 * Math.pow(t, 2));
    const px = maxR * 0.55 * t + Math.cos(theta) * r;
    const py = Math.sin(theta) * r;
    if (i === 0) ctx.moveTo(0, 0);
    else ctx.lineTo(px, py);
  }
  ctx.stroke();
  ctx.restore();
}

function drawTinyVineBlossom(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  r: number
): void {
  ctx.save();
  ctx.fillStyle = '#FFF9EA';
  for (let p = 0; p < 4; p++) {
    const a = (p * Math.PI) / 2;
    ctx.beginPath();
    ctx.arc(x + Math.cos(a) * r * 0.65, y + Math.sin(a) * r * 0.65, r * 0.48, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.fillStyle = '#F3C74D';
  ctx.beginPath();
  ctx.arc(x, y, r * 0.42, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

function mixHexWithWhite(hex: string, amount: number): string {
  const clean = hex.replace('#', '');
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  const clamp = (v: number) => Math.max(0, Math.min(255, Math.round(v)));
  const mr = clamp(amount >= 0 ? r + (255 - r) * amount : r * (1 + amount));
  const mg = clamp(amount >= 0 ? g + (255 - g) * amount : g * (1 + amount));
  const mb = clamp(amount >= 0 ? b + (255 - b) * amount : b * (1 + amount));
  return `rgb(${mr}, ${mg}, ${mb})`;
}
