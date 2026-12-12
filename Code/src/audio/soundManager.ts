class SoundManager {
  private ctx: AudioContext | null = null;
  private soundEnabled = true;
  private musicEnabled = true;
  private lastSegmentAt = 0;
  private unlockBound = false;

  // Natural garden ambience state
  private ambienceRunning = false;
  private ambienceMaster: GainNode | null = null;
  private waterSource: AudioBufferSourceNode | null = null;
  private airSource: AudioBufferSourceNode | null = null;
  private waterLfo: OscillatorNode | null = null;
  private airLfo: OscillatorNode | null = null;
  private dropletTimer: number | null = null;
  private birdTimer: number | null = null;

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx =
        window.AudioContext ||
        (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return null;
      this.ctx = new AudioCtx();
      this.ctx.addEventListener('statechange', () => {
        if (this.ctx?.state === 'running' && this.musicEnabled && !this.ambienceRunning) {
          this.beginAmbienceGraph();
        }
      });
    }
    this.bindUserGestureUnlock();
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  private bindUserGestureUnlock(): void {
    if (this.unlockBound || typeof window === 'undefined') return;
    this.unlockBound = true;
    const unlock = () => {
      if (this.ctx && this.ctx.state === 'suspended') {
        this.ctx
          .resume()
          .then(() => {
            if (this.musicEnabled && !this.ambienceRunning) {
              this.beginAmbienceGraph();
            }
          })
          .catch(() => {});
      } else if (this.musicEnabled && !this.ambienceRunning) {
        this.beginAmbienceGraph();
      }
      if (this.ctx?.state === 'running') {
        window.removeEventListener('pointerdown', unlock);
        window.removeEventListener('keydown', unlock);
      }
    };
    window.addEventListener('pointerdown', unlock, { passive: true });
    window.addEventListener('keydown', unlock, { passive: true });
  }

  public setSoundEnabled(enabled: boolean): void {
    this.soundEnabled = enabled;
  }

  public setMusicEnabled(enabled: boolean): void {
    this.musicEnabled = enabled;
    if (enabled) {
      this.startAmbientMusic();
    } else {
      this.stopAmbientMusic();
    }
  }

  public isSoundEnabled(): boolean {
    return this.soundEnabled;
  }

  public isMusicEnabled(): boolean {
    return this.musicEnabled;
  }

  private playTone(
    freq: number,
    duration: number,
    type: OscillatorType = 'sine',
    volume = 0.12,
    delay = 0,
    freqEnd?: number
  ): void {
    if (!this.soundEnabled) return;
    const ctx = this.ensureContext();
    if (!ctx) return;

    const now = ctx.currentTime + delay;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, now);
    if (freqEnd !== undefined) {
      osc.frequency.exponentialRampToValueAtTime(Math.max(40, freqEnd), now + duration);
    }

    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(volume, now + Math.min(0.02, duration * 0.25));
    gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);

    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + duration + 0.02);
  }

  public playStartVine(): void {
    this.playTone(392, 0.09, 'triangle', 0.09, 0, 466);
  }

  public playDrawSegment(stepIndex: number): void {
    const now = performance.now();
    if (now - this.lastSegmentAt < 35) return;
    this.lastSegmentAt = now;
    const pentatonic = [329.63, 392.0, 440.0, 523.25, 587.33, 659.25];
    const freq = pentatonic[stepIndex % pentatonic.length];
    this.playTone(freq, 0.065, 'sine', 0.06, 0, freq * 1.03);
  }

  public playCloseLoop(): void {
    this.playTone(523.25, 0.14, 'triangle', 0.11, 0);
    this.playTone(659.25, 0.18, 'sine', 0.11, 0.05);
  }

  public playFlowerBloom(count: number): void {
    const notes = [523.25, 659.25, 783.99, 1046.5];
    const chimeCount = Math.min(Math.max(1, count), 4);
    for (let i = 0; i < chimeCount; i++) {
      this.playTone(notes[i], 0.28, 'sine', 0.09, i * 0.055);
    }
  }

  public playDewdropCollect(): void {
    this.playTone(880, 0.14, 'sine', 0.09, 0.03, 1174.66);
    this.playTone(1318.5, 0.2, 'sine', 0.08, 0.09);
  }

  public playInvalidPath(): void {
    this.playTone(220, 0.11, 'triangle', 0.08, 0, 165);
  }

  public playButtonClick(): void {
    this.playTone(480, 0.045, 'sine', 0.055, 0, 540);
  }

  public playVictory(): void {
    const chord = [523.25, 659.25, 783.99, 1046.5];
    chord.forEach((f, idx) => {
      this.playTone(f, 0.42, 'triangle', 0.1, idx * 0.08);
    });
  }

  public playFailure(): void {
    this.playTone(349.23, 0.2, 'triangle', 0.08, 0, 311.13);
    this.playTone(293.66, 0.3, 'triangle', 0.08, 0.14, 246.94);
  }

  public startAmbientMusic(): void {
    if (typeof window === 'undefined' || !this.musicEnabled) return;
    const ctx = this.ensureContext();
    if (!ctx) return;
    if (ctx.state === 'running' && !this.ambienceRunning) {
      this.beginAmbienceGraph();
    }
  }

  private createSoftNoiseBuffer(ctx: AudioContext, seconds: number): AudioBuffer {
    const sampleRate = ctx.sampleRate;
    const length = sampleRate * seconds;
    const buffer = ctx.createBuffer(1, length, sampleRate);
    const data = buffer.getChannelData(0);
    let b0 = 0;
    let b1 = 0;
    let b2 = 0;
    for (let i = 0; i < length; i++) {
      const white = Math.random() * 2 - 1;
      b0 = 0.997 * b0 + white * 0.029;
      b1 = 0.985 * b1 + white * 0.032;
      b2 = 0.950 * b2 + white * 0.048;
      data[i] = (b0 + b1 + b2 + white * 0.015) * 0.34;
    }
    return buffer;
  }

  private beginAmbienceGraph(): void {
    if (this.ambienceRunning || !this.musicEnabled || !this.ctx) return;
    const ctx = this.ctx;
    if (ctx.state !== 'running') return;

    this.ambienceRunning = true;
    const now = ctx.currentTime;

    const master = ctx.createGain();
    master.gain.setValueAtTime(0.0001, now);
    master.gain.linearRampToValueAtTime(1.0, now + 1.4);
    master.connect(ctx.destination);
    this.ambienceMaster = master;

    const noiseBuffer = this.createSoftNoiseBuffer(ctx, 5);

    // 1. Natural Flowing Garden Brook (warm modulated low-mid water stream)
    const waterSrc = ctx.createBufferSource();
    waterSrc.buffer = noiseBuffer;
    waterSrc.loop = true;

    const waterBand = ctx.createBiquadFilter();
    waterBand.type = 'bandpass';
    waterBand.frequency.setValueAtTime(420, now);
    waterBand.Q.setValueAtTime(0.65, now);

    const waterLowpass = ctx.createBiquadFilter();
    waterLowpass.type = 'lowpass';
    waterLowpass.frequency.setValueAtTime(1150, now);

    const waterGain = ctx.createGain();
    waterGain.gain.setValueAtTime(0.017, now);

    const waterLfo = ctx.createOscillator();
    waterLfo.type = 'sine';
    waterLfo.frequency.setValueAtTime(0.14, now);
    const waterFreqMod = ctx.createGain();
    waterFreqMod.gain.setValueAtTime(110, now);
    const waterAmpMod = ctx.createGain();
    waterAmpMod.gain.setValueAtTime(0.005, now);
    waterLfo.connect(waterFreqMod);
    waterFreqMod.connect(waterBand.frequency);
    waterLfo.connect(waterAmpMod);
    waterAmpMod.connect(waterGain.gain);

    waterSrc.connect(waterBand);
    waterBand.connect(waterLowpass);
    waterLowpass.connect(waterGain);
    waterGain.connect(master);
    waterSrc.start(now);
    waterLfo.start(now);
    this.waterSource = waterSrc;
    this.waterLfo = waterLfo;

    // 2. Very Light Air / Leaf Breeze (whisper-soft, airy drift)
    const airSrc = ctx.createBufferSource();
    airSrc.buffer = noiseBuffer;
    airSrc.loop = true;
    airSrc.loopStart = 1.1;

    const airFilter = ctx.createBiquadFilter();
    airFilter.type = 'bandpass';
    airFilter.frequency.setValueAtTime(660, now);
    airFilter.Q.setValueAtTime(0.5, now);

    const airGain = ctx.createGain();
    airGain.gain.setValueAtTime(0.0085, now);

    const airLfo = ctx.createOscillator();
    airLfo.type = 'sine';
    airLfo.frequency.setValueAtTime(0.075, now);
    const airFreqMod = ctx.createGain();
    airFreqMod.gain.setValueAtTime(160, now);
    const airAmpMod = ctx.createGain();
    airAmpMod.gain.setValueAtTime(0.0038, now);
    airLfo.connect(airFreqMod);
    airFreqMod.connect(airFilter.frequency);
    airLfo.connect(airAmpMod);
    airAmpMod.connect(airGain.gain);

    airSrc.connect(airFilter);
    airFilter.connect(airGain);
    airGain.connect(master);
    airSrc.start(now);
    airLfo.start(now);
    this.airSource = airSrc;
    this.airLfo = airLfo;

    // 3. Delicate Water Droplets & Stream Bubbles
    const scheduleWaterDroplet = () => {
      if (!this.ambienceRunning || !this.ambienceMaster || !this.ctx) return;
      if (this.ctx.state === 'running') {
        const t = this.ctx.currentTime;
        const burst = Math.random() < 0.35 ? 2 : 1;
        for (let i = 0; i < burst; i++) {
          this.triggerWaterBubble(t + i * (0.09 + Math.random() * 0.08), this.ambienceMaster);
        }
      }
      const nextMs = 260 + Math.random() * 520;
      this.dropletTimer = window.setTimeout(scheduleWaterDroplet, nextMs);
    };
    this.dropletTimer = window.setTimeout(scheduleWaterDroplet, 350);

    // 4. Natural Garden Birds Chirping
    const scheduleBirdCall = () => {
      if (!this.ambienceRunning || !this.ambienceMaster || !this.ctx) return;
      if (this.ctx.state === 'running') {
        this.triggerNaturalBirdCall(this.ctx.currentTime, this.ambienceMaster);
      }
      const nextMs = 1900 + Math.random() * 2900;
      this.birdTimer = window.setTimeout(scheduleBirdCall, nextMs);
    };
    this.birdTimer = window.setTimeout(scheduleBirdCall, 1100);
  }

  private triggerWaterBubble(t: number, dest: GainNode): void {
    if (!this.ctx) return;
    const osc = this.ctx.createOscillator();
    const g = this.ctx.createGain();
    const baseFreq = 480 + Math.random() * 560;
    const dur = 0.026 + Math.random() * 0.022;

    osc.type = 'sine';
    osc.frequency.setValueAtTime(baseFreq, t);
    osc.frequency.exponentialRampToValueAtTime(baseFreq * (1.85 + Math.random() * 0.45), t + dur);

    const vol = 0.006 + Math.random() * 0.006;
    g.gain.setValueAtTime(0.0001, t);
    g.gain.linearRampToValueAtTime(vol, t + dur * 0.25);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);

    osc.connect(g);
    g.connect(dest);
    osc.start(t);
    osc.stop(t + dur + 0.01);
  }

  private triggerNaturalBirdCall(t: number, dest: GainNode): void {
    if (!this.ctx) return;
    const style = Math.random();

    if (style < 0.45) {
      // Double / triple cheerful garden sparrow chirp
      const chirps = Math.random() < 0.6 ? 2 : 3;
      const base = 2400 + Math.random() * 800;
      for (let i = 0; i < chirps; i++) {
        const start = t + i * (0.11 + Math.random() * 0.05);
        const dur = 0.065 + Math.random() * 0.03;
        const osc = this.ctx.createOscillator();
        const g = this.ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(base, start);
        osc.frequency.exponentialRampToValueAtTime(base * 1.32, start + dur * 0.45);
        osc.frequency.exponentialRampToValueAtTime(base * 1.06, start + dur);

        g.gain.setValueAtTime(0.0001, start);
        g.gain.linearRampToValueAtTime(0.009, start + dur * 0.3);
        g.gain.exponentialRampToValueAtTime(0.0001, start + dur);

        osc.connect(g);
        g.connect(dest);
        osc.start(start);
        osc.stop(start + dur + 0.015);
      }
    } else if (style < 0.8) {
      // Soft melodious songbird warble with gentle FM trill
      const dur = 0.16 + Math.random() * 0.09;
      const carrier = this.ctx.createOscillator();
      const mod = this.ctx.createOscillator();
      const modGain = this.ctx.createGain();
      const g = this.ctx.createGain();

      const centerFreq = 2650 + Math.random() * 550;
      carrier.type = 'sine';
      carrier.frequency.setValueAtTime(centerFreq, t);
      carrier.frequency.exponentialRampToValueAtTime(centerFreq * 1.12, t + dur * 0.6);
      carrier.frequency.exponentialRampToValueAtTime(centerFreq * 0.94, t + dur);

      mod.type = 'sine';
      mod.frequency.setValueAtTime(24 + Math.random() * 10, t);
      modGain.gain.setValueAtTime(190, t);
      mod.connect(modGain);
      modGain.connect(carrier.frequency);

      g.gain.setValueAtTime(0.0001, t);
      g.gain.linearRampToValueAtTime(0.0075, t + dur * 0.25);
      g.gain.exponentialRampToValueAtTime(0.0001, t + dur);

      carrier.connect(g);
      g.connect(dest);
      carrier.start(t);
      mod.start(t);
      carrier.stop(t + dur + 0.02);
      mod.stop(t + dur + 0.02);
    } else {
      // Distant sweet single tweet
      const dur = 0.085 + Math.random() * 0.03;
      const base = 3050 + Math.random() * 550;
      const osc = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(base, t);
      osc.frequency.exponentialRampToValueAtTime(base * 1.24, t + dur * 0.5);
      osc.frequency.exponentialRampToValueAtTime(base * 1.02, t + dur);

      g.gain.setValueAtTime(0.0001, t);
      g.gain.linearRampToValueAtTime(0.006, t + dur * 0.3);
      g.gain.exponentialRampToValueAtTime(0.0001, t + dur);

      osc.connect(g);
      g.connect(dest);
      osc.start(t);
      osc.stop(t + dur + 0.015);
    }
  }

  public stopAmbientMusic(): void {
    this.ambienceRunning = false;

    if (this.dropletTimer !== null) {
      window.clearTimeout(this.dropletTimer);
      this.dropletTimer = null;
    }
    if (this.birdTimer !== null) {
      window.clearTimeout(this.birdTimer);
      this.birdTimer = null;
    }

    const master = this.ambienceMaster;
    const water = this.waterSource;
    const air = this.airSource;
    const wLfo = this.waterLfo;
    const aLfo = this.airLfo;
    this.ambienceMaster = null;
    this.waterSource = null;
    this.airSource = null;
    this.waterLfo = null;
    this.airLfo = null;

    if (master && this.ctx) {
      const now = this.ctx.currentTime;
      master.gain.cancelScheduledValues(now);
      master.gain.setValueAtTime(master.gain.value, now);
      master.gain.linearRampToValueAtTime(0.0001, now + 0.35);
      window.setTimeout(() => {
        try {
          water?.stop();
          air?.stop();
          wLfo?.stop();
          aLfo?.stop();
          master.disconnect();
        } catch {
          // Ignore cleanup errors on already-stopped nodes
        }
      }, 420);
    } else {
      try {
        water?.stop();
        air?.stop();
        wLfo?.stop();
        aLfo?.stop();
      } catch {
        // Ignore cleanup errors
      }
    }
  }
}

export const soundManager = new SoundManager();
