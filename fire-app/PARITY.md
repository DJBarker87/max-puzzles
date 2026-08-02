# Amazon Fire parity contract

Source of truth: the shipping iOS 1.5 application and its App Store description.

## Shared platform

- [x] Offline native app with no adverts, purchases, analytics, or developer account
- [x] Branded launch splash, first-run child setup, and multiple local profiles
- [x] Profile switching and per-child basic totals
- [x] Portrait/landscape Fire-tablet shell with touch and D-pad controls
- [x] Local backup/device transfer
- [x] Left/right writing hand, detailed histories, and profile deletion
- [x] Parent play timer, passcode, lock overlay, and recovery gate
- [x] Independent sound-effects, voice, and music controls with matching live volumes
- [x] Parent Mission Control and local PDF report/share
- [x] Custom word list, contextual prompts, optional local recordings

## Circuit Challenge

- [x] Connector-valued puzzle engine with +, −, ×, ÷
- [x] Story chapters, seven levels per chapter, unlocks, stars, best time, mission card
- [x] Quick Play presets and custom operations, ranges, grid, hidden mode, times tables
- [x] Five lives, timer, reset safeguard, solution reveal, summary
- [x] Puzzle Maker and local printable/shareable PDF with answer page

## Dot-to-Dot Discovery

- [x] Exact 84-picture audited catalogue grouped into 1–10, 1–15, 1–20, and 1–25 tiers
- [x] Tap dots and trace lines interaction modes
- [x] Spoken next number, timed hint, restart confirmation, and per-mode resume
- [x] Finished artwork, zoom, completion progress, and More Pictures flow
- [x] Picture-specific semantic tap-to-fill and shade colouring
- [x] Subitising Star Spot bonus and number-writing bridge

## Comet Writer

- [x] Exact lowercase, capital, and number glyph paths (62 symbols)
- [x] Start, direction, stroke order, path, line-placement, and smoothness validation
- [x] Follow the Glow, Connect the Stars, and Fly Solo stages
- [x] Quick Practice, letter families, British sound prompts, recall, and one-off word missions
- [x] Flight School, Paper Mission, Daily Mission, and My Constellation
- [x] Writing size, line visibility, handedness, and finger/stylus controls
- [x] Per-attempt score breakdown, mastery, points, replay, and recommendations

## Star Speller

- [x] Complete built-in England Year 1 word pool and device speech
- [x] Practice groups and 3/5/10-word session setup
- [x] Context prompts, hidden input, three-letter hints, and 100-minus-hints scoring
- [x] Resumable/adaptive sessions and per-word mastery
- [x] Mandatory Comet Writer handwriting stage for every correctly typed word
- [x] Custom family words, optional context/recording playback, and progress summary

Automated parity gates cover the generated Circuit path, scoring, exact-table constraints,
Comet validation, spelling hints, catalogue generation, lint, and all release build variants.
The physical-device checklist in `README.md` remains the release-candidate sign-off.
