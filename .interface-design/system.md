# Nagham Music (نغم ميوزك) — Interface Design System

> Follows the `interface-design` contract: *Craft · Memory · Consistency*.
> All UI surfaces, spacings, radii, and motion tokens are anchored here.

## Brand Identity
- **App Name (AR):** نغم ميوزك
- **App Name (EN):** Nagham Music
- **Package ID:** `com.nagham.music`
- **Core Aesthetic:** Nocturnal Obsidian Studio — calm deep midnight surfaces paired with Sonic Emerald accents and subtle Warm Amber highlights for live radio, queue, and lyrics focus.

## Color Tokens
| Role | Dark Mode | Light Mode |
| --- | --- | --- |
| Primary | `#1DB984` (Sonic Emerald) | `#0F7E59` |
| On Primary | `#062118` | `#FFFFFF` |
| Secondary | `#F5B041` (Warm Amber) | `#D48B1C` |
| Background | `#090B10` (Obsidian) | `#F8F9FB` |
| Surface | `#121620` | `#EEF1F6` |
| Elevated Surface | `#1A202E` | `#FFFFFF` |
| On Surface | `#F2F5FA` | `#121620` |
| On Surface Variant | `#9AA6BD` | `#525E75` |
| Outline / Hairline | `#2A3244` | `#D6DCE8` |
| Error | `#EF5350` | `#C62828` |

## Spatial Grid (4dp base unit)
- **Horizontal screen padding:** `16dp`
- **Section vertical spacing:** `24dp`
- **Item gap:** `12dp`
- **Track list row height:** `68dp`
- **Track list thumbnail:** `52dp` (radius `12dp`)
- **Card corner radius:** `16dp`
- **Mini-player pill radius:** `20dp`
- **Bottom sheet top radius:** `28dp`
- **Player horizontal padding:** `24dp`

## Motion Language (critically damped, zero overshoot)
- **Page slide:** spring (`damping = NoBouncy`, `stiffness = 3400f`)
- **Low-RAM / Battery saver slide:** spring (`stiffness = 6000f`)
- **Tab fade-through:** `180ms` total (`55ms` out, `125ms` in)

## RTL Arabic First
- Ships with `localeFilters += listOf("ar")` matching the full Arabic translation suite in `app/src/main/res/values-ar/strings.xml`.
