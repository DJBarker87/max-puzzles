# Dot-to-Dot Discovery — iOS / Fire parity contract

The SwiftUI implementation under `ios-app/MaxPuzzles/Modules/DotToDot/` is the source of truth. The Fire implementation is considered complete only when the same child-facing flow, rules, persistence boundaries, artwork, and responsive states are present.

| Area | iOS contract | Fire implementation | Verification |
|---|---|---|---|
| Module menu | Progress header, explanatory hero, Tap/Trace picker, four numbered tiers, adaptive picture gallery | `DotToDotParityScreen.kt` gallery | Verified on 1600×2560 emulator |
| Catalogue | 84 pictures split across 1–10, 1–15, 1–20 and 1–25 tiers | `DotCatalog.kt` plus the shared JSON catalogue | Verified: 84 art assets loaded |
| Artwork | Every picture uses its shipped reveal art, dot coordinates and semantic colour plan | `dot_art_*`, `dot_mask_*`, catalogue resource lookup | Verified: 84 art images and 406 semantic masks |
| Tap mode | Only the expected number advances; a wrong number gives friendly feedback; first target is 1 | `DotToDotBoard.kt` and play state in `DotToDotParityScreen.kt` | Verified on-device through a full 1–10 picture |
| Trace mode | Tap 1 to begin, then drag from the previously connected dot to the expected next dot; crossing the target from elsewhere must not advance | `DotTracePolicy` and trace input in `DotToDotBoard.kt` | Unit tested and verified on-device from 1→2 |
| Connected trail | Completed segments remain visible with the tier colour and glow; the current target is visually distinct | `DotToDotBoard.kt` | Verified in Tap and Trace screenshots |
| Dot readability | Number buttons retain at least a 48dp target and labels are de-overlapped without changing the puzzle geometry | `DotNumberLabelLayout` and `DotToDotBoard.kt` | Unit tested and verified visually |
| Guidance | Spoken target, Hear button, manual Hint button and assistance-dependent automatic hint delay | TTS and delayed hint logic in `DotToDotParityScreen.kt` | Verified in UI and code |
| Progress | Per-picture progress resumes independently for Tap and Trace; interaction choice persists | `PlayerStore.kt` | Verified across navigation and rotation |
| Restart / exit | Restart confirms before clearing; leaving retains progress | `DotToDotParityScreen.kt` | Verified in UI semantics and state flow |
| Reveal transition | The completed line drawing and shipped art are revealed before colouring begins | completion state in `DotToDotBoard.kt`, delayed route to colouring | Verified on-device |
| Semantic colouring | Numbered pots map to exact per-picture masks; a pot only colours its matching semantic region | `DotToDotColouringScreen.kt` and 406 mask resources | Unit tested and verified through Cherries |
| Tap colouring | Tapping either a numbered label or its actual masked region fills the complete matching region | mask hit testing and `DotColouringInteractionPolicy` | Verified on-device for all five Cherries regions |
| Shade colouring | Finger/stylus strokes are clipped to the selected matching region; short/invalid strokes do not count | `DotColourStrokeSampler`, mask hit testing and canvas gesture handling | Unit tested; interactive control verified |
| Shade completion | A shaded region completes at the iOS 18% semantic-mask coverage threshold; tap and shade progress combine | `DotCoverageEvaluator` and `DotColouringProgress` | Unit tested |
| Colour persistence | Filled regions and bounded vector strokes persist; leaving explicitly confirms work is saved | `PlayerStore.kt` and leave dialog | Verified in code and UI |
| Colour completion | Finished remains disabled until every semantic region is complete; puzzle completion is awarded here, not after joining dots | colouring header and `markDotPuzzleComplete` callback | Verified on-device, 0/5 → 5/5 |
| Result | Coloured artwork, More pictures, Play again, and untimed Star Spot subitising bonus | `DotCompletionScreen` | Verified on-device |
| Writer milestone | Every fourth newly finished picture offers the same 1–9 Comet Writer pit stop and returns to Dot-to-Dot | Dot router in `MaxPuzzlesApp.kt` and optional entry in `CometWriterModuleScreen.kt` | Verified by routing inspection |
| Accessibility | Meaningful labels for numbered dots, regions, pots, modes, controls and artwork; keyboard/D-pad focus follows real buttons | Compose semantics and focusable Material controls | Verified with UI dump and hardware Tab focus |
| Reduced motion | Hint and reveal animation respects the Android animator-duration accessibility setting | `DotToDotBoard.kt` | Verified by implementation inspection |
| Responsive layout | Portrait stacks prompt, board and controls; landscape uses guidance rail + maximised board. Colouring uses a bounded square canvas and side controls in landscape | `BoxWithConstraints` layouts in game and colouring screens | Verified in portrait and landscape |

## Automated checks

`DotToDotParityRulesTest.kt` covers trace endpoint rules, semantic pot matching, combined tap/shade progress, coverage union, persisted-stroke bounds, and Star Spot answer construction. The full Fire debug test, lint and APK assembly tasks are the release gate for this port.

Last verified on 2026-08-01 with:

```text
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```
