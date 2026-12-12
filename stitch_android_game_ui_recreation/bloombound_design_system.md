---
name: "BloomBound"
description: "Tactile, sunlit casual mobile puzzle game design system for BloomBound on Android, featuring carved wood plaques, warm parchment surfaces, glossy meadow-green CTAs, and vibrant botanical accents."
---

## Overview

BloomBound is a cozy, sunlit casual puzzle game for native Android. Its interface embraces a **Tactile / Skeuomorphic** craft aesthetic: carved oak-wood title plaques draped in leafy vines, warm cream-parchment buttons with beveled edges, glossy emerald-green primary actions, and rich garden-soil tiles bursting with colorful blossoms. The mood is cheerful, approachable, and handcrafted—designed for effortless one-handed portrait play.

## Colors

The palette anchors on sunlit meadow greens (`primary`), warm carved wood and amber (`secondary`), and vibrant sakura-pink blossoms (`tertiary`), balanced against warm parchment cream surfaces (`surface-container`) and deep espresso-brown ink (`on-surface`) for crisp outdoor legibility.

```yaml
colors:
  wood-dark: "#5C3317"
  wood-mid: "#8F4E00"
  wood-light: "#C97A2B"
  parchment: "#FBF0D9"
  parchment-edge: "#E6CFA3"
  parchment-ink: "#4A2C11"
  gold-shine: "#FFD84D"
  gold-deep: "#E59400"
  leaf-bright: "#60C044"
  leaf-deep: "#186E00"
  soil-light: "#8B5A2B"
  soil-dark: "#5C3818"
  blossom-pink: "#F55690"
  sky-blue: "#7CC6FE"
  light:
    primary: "#176B00"
    on-primary: "#FFFFFF"
    primary-container: "#248707"
    on-primary-container: "#F8FFEF"
    secondary: "#8F4E00"
    on-secondary: "#FFFFFF"
    secondary-container: "#FDA552"
    on-secondary-container: "#703C00"
    tertiary: "#AF1C5B"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#D03974"
    on-tertiary-container: "#FFFBFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFF8F5"
    on-background: "#25190F"
    surface: "#FFF8F5"
    surface-dim: "#ECD6C4"
    surface-bright: "#FFF8F5"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FFF1E8"
    surface-container: "#FFEADA"
    surface-container-high: "#FBE4D2"
    surface-container-highest: "#F5DECD"
    on-surface: "#25190F"
    surface-variant: "#DBE6D1"
    on-surface-variant: "#3F4A3A"
    outline: "#6F7A68"
    outline-variant: "#BFCAB5"
    inverse-surface: "#3B2E22"
    inverse-on-surface: "#FFEEE1"
    inverse-primary: "#7ADD5C"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#7ADD5C"
    on-primary: "#083900"
    primary-container: "#44A42A"
    on-primary-container: "#052B00"
    secondary: "#FFB779"
    on-secondary: "#4C2700"
    secondary-container: "#995400"
    on-secondary-container: "#FFDEC5"
    tertiary: "#FFB1C5"
    on-tertiary: "#650030"
    tertiary-container: "#F55690"
    on-tertiary-container: "#4E0023"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#1C1107"
    on-background: "#F5DECD"
    surface: "#1C1107"
    surface-dim: "#1C1107"
    surface-bright: "#44372A"
    surface-container-lowest: "#160C04"
    surface-container-low: "#25190F"
    surface-container: "#291D12"
    surface-container-high: "#34271C"
    surface-container-highest: "#403226"
    on-surface: "#F5DECD"
    surface-variant: "#3F4A3A"
    on-surface-variant: "#BFCAB5"
    outline: "#899481"
    outline-variant: "#3F4A3A"
    inverse-surface: "#F5DECD"
    inverse-on-surface: "#3B2E22"
    inverse-primary: "#186E00"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

**Boogaloo** brings playful, hand-lettered game character to wooden sign titles, level headers, and primary Play buttons. **Capriola** provides friendly, rounded legibility for menu buttons, hints, and objective banners. **Sono** renders tabular numeric counters (`0 / 25`, `40`, `12`) with crisp alignment.

```yaml
typography:
  display-lg:
    fontFamily: "Boogaloo"
    fontSize: 48px
    fontWeight: 400
    lineHeight: 52px
    letterSpacing: 0.5px
  display-lg-mobile:
    fontFamily: "Boogaloo"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 36px
    letterSpacing: 0.25px
  headline-lg:
    fontFamily: "Boogaloo"
    fontSize: 34px
    fontWeight: 400
    lineHeight: 38px
    letterSpacing: 0.25px
  headline-lg-mobile:
    fontFamily: "Boogaloo"
    fontSize: 26px
    fontWeight: 400
    lineHeight: 30px
    letterSpacing: 0.2px
  headline-md:
    fontFamily: "Boogaloo"
    fontSize: 22px
    fontWeight: 400
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Capriola"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Capriola"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Capriola"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Capriola"
    fontSize: 11px
    fontWeight: 400
    lineHeight: 14px
    letterSpacing: 0.1px
  mono-md:
    fontFamily: "Sono"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0px
```

## Layout & Spacing

Designed for portrait Android viewports (`390dp` baseline) using a fluid vertical column layout with `16px` horizontal safe margins and an `8px` spacing rhythm (`4px` half-step for tight icon-label pairs). Touch targets for all interactive buttons meet or exceed `48px` height/width.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Depth is achieved through tactile 3D bevels and warm espresso-tinted drop shadows (`0 4px 0 #3D2008` for wooden/parchment buttons, `0 6px 14px rgba(37, 25, 15, 0.35)` for floating plaques) paired with crisp top-edge specular highlights so every interactive control feels pressable against the sunlit meadow backdrop.

## Shapes

Pill-shaped buttons (`9999px`) define navigation and menu CTAs, rounded wooden plaques (`16px`) frame titles and signposts, and soft-cornered tiles (`12px`) structure the 5x5 garden soil board and bottom power-up dock.

```yaml
rounded:
  sm: 6px
  DEFAULT: 12px
  md: 14px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel springy and organic: buttons compress downward by `2px` on press, flowers bounce gently when looped to bloom, and map nodes pulse softly on unlock.

```yaml
motion:
  button-press:
    duration: 90ms
    delay: 0ms
    timingFunction: ease-out
  bloom-pop:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  panel-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Copy is warm, encouraging, and concise. Title-case labels name destinations and actions clearly (`Select Level`, `Garden Collection`, `Garden Map`), while gameplay hints use friendly imperative sentences (`Draw a loop around flowers to make them bloom!`). Numeric counters use tabular alignment (`0 / 25`, `Loops 3`, `Vine 40`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
