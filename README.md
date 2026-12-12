# GardenWines

Bloombound: a native Android botanical puzzle game. The project lives in `Code/` and builds a debug APK
on GitHub Actions for every push to `main` or `experimental`.

## Build and install

- **On GitHub:** open the **Actions** tab, pick the latest green run, download the `app-debug` artifact and
  install the APK on a phone (Android 7.0 or newer).
- **Local copy of `Code/`:** `gradle assembleDebug` (or open `Code/` in Android Studio), then
  `Code/app/build/outputs/apk/debug/app-debug.apk`.
- **Tests:** `gradle testDebugUnitTest`. The workflow runs them before it builds the APK.

## How it plays

Draw a vine along the trellis edges, one finger, and return to your start to close a loop. Every flower
whose cell centre lies inside the loop opens. Rocks may never be enclosed, and each level has a limited
number of loops and a limited vine length.

- **Special flowers:** rainbow (bonus pollen), golden (bonus pollen), sunflower (half opens on the first
  loop, blooms on the second) and sleeping (closed until a neighbouring flower blooms).
- **Combos:** blooming two or more flowers in one loop labels the move a Bloom Combo, Great Bloom,
  Wonderful Bloom or Super Bloom.
- **Pollen meter:** blooms, combos and special flowers fill it; each fill earns a garden charge.
- **Garden charges** pay for three optional abilities: Butterfly Assist, Vine Extension and Flower Boost.
- **Objectives:** every level asks for every flower in bloom, and most add one bonus goal (a big combo,
  the rainbow flower, the golden flower, a sunflower, or finishing within a loop limit).
- **Stars:** one for finishing, one for meeting every objective, one for finishing efficiently.

## Layout

`Code/app/src/main/java/com/bloombound/` holds `board` (model and canvas renderer), `drawing` (vine
input, loop validation, polygon geometry), `entities` (flowers, dewdrops, obstacles), `game` (session,
rules, controller), `gameplay` (combos, chain reactions, pollen, boosters, objectives), `levels`
(generator, repository, validator), `progression` and `ui`.
