export function collectScheduledBeats({
  now,
  nextTime,
  bpm,
  beatsPerBar,
  accentBeats,
  beatIndex,
  lookahead = 0.12,
}) {
  const beats = [];
  let scheduledTime = nextTime;
  let scheduledIndex = beatIndex;

  while (scheduledTime < now + lookahead) {
    const beatInBar = scheduledIndex % beatsPerBar;
    beats.push({
      time: scheduledTime,
      accent: beatInBar === 0 || accentBeats.includes(beatInBar),
    });
    scheduledTime += 60 / bpm;
    scheduledIndex += 1;
  }

  return beats;
}
