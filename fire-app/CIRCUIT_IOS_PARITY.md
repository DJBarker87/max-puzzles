# Circuit Challenge — iOS/Fire parity contract

The Swift implementation in `ios-app/MaxPuzzles/Modules/CircuitChallenge` is the source of truth.
Fire work is complete only when every row below is verified on-device.

| Area | iOS contract | Fire status |
|---|---|---|
| Module menu | Splash artwork, custom icons, exact copy/order, portrait/landscape layouts, music control | Verified |
| Quick Play | 10 canonical presets, custom settings, tables 1–12, Hidden Mode, exact validation/copy | Verified |
| Story chapters | Ten named alien cards, 3D carousel, locks, progress, stars, swipe/arrows | Verified |
| Story levels | Six outer 3D hexes plus central Hidden Mode alien hex, connectors, unlock/current/completed states | Verified |
| Story intro | Alien artwork, personalised speech, hidden-mode explanation, tap/auto dismiss | Verified |
| Gameplay | iOS grid geometry, 3D hex layers, connector badges/states, exact move rules | Verified |
| Gameplay chrome | Quick Play/Hidden/alien title, music, lives, timer, points, Reset/New/Solution/Continue | Verified |
| Gameplay overlays | First-run tutorial, exit confirmation, story new-puzzle confirmation, loading/error/retry | Verified |
| Rewards | +10 per correct move, no deductions, hidden until finish in Hidden Mode | Verified |
| Terminal timing | Hidden reveal 0.5s; normal win/loss summary 1.2s; solution remains on board until Continue | Verified |
| Summary | Character reveal, win/loss/hidden variants, stars/stats/points, story/quick actions | Verified |
| Story progression | Seven levels/chapter, level 7 Hidden Mode, next-level/chapter flow and persistence | Verified |
| Puzzle Maker | Preset/custom settings, 2–50 even count, answers toggle, batch preview, PDF/share, parental gate | Verified |
| Print output | Two puzzles per A4 page plus optional answer-key pages | Verified |
| Accessibility | 44dp targets, visible Fire focus, D-pad/Enter activation, useful labels, reduced motion | Verified |
| Responsive | Portrait plus iOS-equivalent compact landscape composition | Verified |
| Verification | Unit/property tests, lint, build, paired iOS/Fire screenshots for representative states | Verified |

## Verification evidence

- Engine property tests exercise all ten presets across 40 seeds each, including connector ranges,
  unique answers, expression evaluation, path validity, and diagonal constraints.
- On-device checks cover menu, Quick Play, story chapter/level selection, tutorial, correct and wrong
  moves, win reveal, result summary, Puzzle Maker preview, parental verification, D-pad activation,
  portrait gameplay, and landscape Puzzle Maker.
- `testDebugUnitTest`, `lintDebug`, and `assembleDebug` pass for the final implementation.
