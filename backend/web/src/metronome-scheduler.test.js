import { describe, expect, it } from 'vitest';
import { collectScheduledBeats } from './metronome-scheduler.js';

describe('collectScheduledBeats', () => {
  it('uses the current BPM for each beat scheduled in the lookahead window', () => {
    const beats = collectScheduledBeats({
      now: 1,
      nextTime: 1,
      bpm: 120,
      beatsPerBar: 4,
      accentBeats: [0],
      beatIndex: 0,
      lookahead: 1.6,
    });

    expect(beats.map((beat) => beat.time)).toEqual([1, 1.5, 2, 2.5]);
    expect(beats.map((beat) => beat.accent)).toEqual([true, false, false, false]);
  });

  it('applies changed tempo and meter without resetting the beat position', () => {
    const beats = collectScheduledBeats({
      now: 2,
      nextTime: 2,
      bpm: 60,
      beatsPerBar: 3,
      accentBeats: [0, 2],
      beatIndex: 1,
      lookahead: 2.1,
    });

    expect(beats.map((beat) => beat.time)).toEqual([2, 3, 4]);
    expect(beats.map((beat) => beat.accent)).toEqual([false, true, true]);
  });
});
