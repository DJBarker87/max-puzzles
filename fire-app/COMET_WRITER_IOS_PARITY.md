# Comet Writer — iOS parity contract

This port treats the SwiftUI Comet Writer implementation as the source of truth. It does not use
the former Fire free-drawing evaluator or a manual “Check flight” action.

## Formation engine

- All 62 authored iOS glyphs are shipped in `comet_glyphs.json`, preserving lowercase, capitals,
  numbers, stroke order, dot strokes, examples, and the seven movement families.
- The live validator uses the iOS production tolerances: start `0.13`, corridor `0.105`, endpoint
  `0.14`, reverse movement `0.055`, maximum look-ahead `0.28`, baseline `0.82`, and baseline
  tolerance `0.08`.
- Follow Glow and Connect Stars must start at the taught star, move forward through their visible
  path corridor, obey a visible writing line, and finish at the taught endpoint.
- Fly Solo captures the full gesture and fits the child's translation plus uniform scale before
  checking shape and direction. The first touch may be anywhere and becomes the invariant anchor;
  it never rejects a correct formation for missing an invisible corridor, endpoint, baseline, or
  exact template size.
- Descender space is enabled only for paths authored below the baseline.

## Child flow

- The default lesson has the same three rounds: Follow the Glow, Connect the Stars, and Fly Solo.
- In Fly Solo the initial canvas has no fixed start marker. The first successful stroke establishes
  the child's chosen position and scale; later start stars and requested hints follow the same
  transform so multi-stroke letters remain coherent.
- Each round has the iOS prompt, UK Reception formation cue, writing lines, current/future stroke
  markers, animated-style comet trace, correction overlays, trail-complete overlay, and next-round
  transition.
- Result scoring uses the iOS `40/25/15/10/10` breakdown, 50-point completion floor, score-to-Comet
  point conversion, and 25-point completed-word bonus.
- Quick Practice contains the authored teaching order, three symbol tabs, adaptive recommendations,
  mastery state, and all seven movement-family routes.
- Word Mission, six-route Flight School, Today’s Mission, Paper Mission, My Constellation, and
  Writing Pad Tools are available from the same expandable practice hierarchy as iOS.

## Presentation and input

- Portrait uses the iOS vertical hierarchy. Landscape uses a sidebar plus maximised trace surface;
  the saved writing hand controls which side receives the trace surface.
- Model units render at equal physical X/Y scale, so glyphs cannot stretch with aspect ratio.
- Finger and Android stylus input are supported. Stylus-only mode accepts `PointerType.Stylus` and
  ignores direct touch.
- Touch targets remain at least 48dp, interactive controls expose accessibility names, system
  navigation insets are respected, and critical state is never communicated by colour alone.

## Verification

- Unit tests cover start enforcement, baseline rejection, automatic forward-path completion,
  completion-score flooring, score-breakdown integrity, and the word bonus.
- The debug APK was exercised on the Fire tablet emulator in portrait and landscape. An exact
  sampled `c` path advanced through all three rounds without a Check action; a wrong start produced
  the start-star correction; the final score breakdown and persisted Comet points were verified.
