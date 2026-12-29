# Dropzone UI Reference Analysis

**Status:** UI audit and implementation direction only. This is not an app implementation spec; screen contents and pane roles will be finalized after the feature list is supplied.

## Reference priority

1. **Veyra v0.7.0 debug is the primary reference.** Reuse its visual language and interaction principles: glass surfaces, soft borders, rounded cards, raised icon buttons, gradient accents, compact option chips, live customization, and deliberate motion.
2. **LastWave Native is the secondary reference.** Borrow the flexibility of its skin/navigation system: floating navigation, configurable active indicators, tab labels/icons, blur/glass controls, and per-element appearance settings.
3. Implement these as Dropzone-native components. Do not transplant Veyra or LastWave application code or couple Dropzone to either app's internal classes.

## Veyra elements to carry over

- **Surfaces:** rounded glass panels with a subtle border and adjustable fill density. Use the stronger liquid-lens/refractive treatment only when enabled and supported; keep lighter and off modes for performance.
- **Buttons:** raised circular/rounded icon buttons, gradient-accent primary actions, readable disabled states, and clear selected/pressed states.
- **Chips:** compact pill controls for filters, choices, and quick actions. Selected chips use the current accent gradient; inactive chips use a quiet translucent fill and border.
- **Touch response:** selectable Water ripple, Glow, Press, or Off behavior. Keep interactions immediate and make the selected state visible without relying on animation alone.
- **Accent system:** live hue, vibrance, and gradient-spread controls, with preset moods and a live preview.
- **Motion system:** Smooth, Snappy, Bouncy, and Minimal motion profiles; separate page transitions and touch effects; optional haptics.
- **Settings composition:** grouped cards with a short explanation, direct controls, and previews. On wide screens, use a category/navigation column plus the active settings page.

## Appearance and customization options

All appearance presets remain available in Settings. They are presets, not mutually exclusive app editions; the user can change them at any time and further tune the controls.

### Background presets
- Liquid
- Aurora
- Plain
- AMOLED black

### Liquid controls
- Palette: Theme colour, Ocean, Lava, Forest, Candy, Ink
- Flow speed, including a still/off position

### Surface controls
- Glass: Auto, Full, Light, Off
- Glass density/intensity
- Button corner radius
- Ambient glow toggle

### Motion and interaction controls
- Motion: Smooth, Snappy, Bouncy, Minimal
- Touch: Water ripple, Glow, Press, None
- Page transition: Slide, Fade, Scale
- Splash: Classic, Minimal, Off
- Haptic feedback toggle

### LastWave-inspired navigation and skin controls
- Floating navigation island with adjustable height, inset/margins, corner radius, fill/gradient, border, and glass/blur.
- Tab icon and active-icon variants.
- Label visibility: Never, Selected only, Always.
- Active marker: Pill, Dot, Line, Glow, or None.
- Optional press/select/idle tab motion.
- Preset palette tiles with previews; typography/font preview and selection.
- Customization controls should be grouped and discoverable, not scattered across unrelated settings pages.

## Form-factor direction

### Phone portrait
Keep the approved phone concept as the baseline. Use a single-column hierarchy, generous touch targets, clear primary actions, compact chips, rounded surfaces, and a floating navigation treatment where it fits without covering content. Do not redesign it into a tablet interface squeezed into a narrow width.

### Tablet landscape
Design for a **wide rectangular canvas**, not a square composition. Use three independent content panes in a horizontal arrangement. Each pane must be collapsible into a narrow labelled/icon handle so the remaining panes can expand smoothly. Do not decide the final purpose of each pane until the feature list defines the app's screens.

Use a floating-island tab selector for top-level destinations. It should feel like a capsule sitting above the content, with a clearly visible active indicator and configurable labels/icons. The island must not consume the width of a permanent full-height sidebar.

Pane behavior:
- Each pane has its own collapse/expand state.
- Collapsing one pane must not squeeze its child content during the animation; animate the pane width and preserve readable content.
- Keep minimum usable widths and allow the primary pane to claim remaining space.
- Use wide cards and horizontal information groupings appropriate to the tablet aspect ratio.

### Tablet portrait
Use a separate adaptive tablet layout, not a scaled landscape screenshot and not a square layout. Keep the same design tokens and controls, but reflow into a primary content area with a secondary panel/drawer or responsive two-column sections where width allows. The floating navigation remains reachable and must not obscure actions.

## Implementation guardrails

- Establish one shared design-token layer for colors, shapes, elevation, glass, and motion. All screens should read from the same settings.
- Changing a preset or control should update the UI live and persist across app restarts.
- The Plain and AMOLED modes must avoid expensive background effects. Minimal motion and reduced-glass settings must remain genuine performance options.
- Every interactive surface needs clear pressed, selected, disabled, and focus/accessibility states.
- Keep the phone, tablet portrait, and tablet landscape as deliberate layouts. Share components and tokens, not a single rigid screen arrangement.
- Do not finalize pane contents, navigation destinations, or screen inventory until the feature list is reviewed.

## Source audit locations

### Veyra
Repository: https://github.com/ironlogic34/Veyra  
Reference branch: `veyra-v0.7.0-debug`  
Audited areas:
- `ui/components/Surfaces.kt`
- `ui/components/Liquid.kt`
- `ui/screens/CustomButtons.kt`
- `ui/screens/PhoneScreen.kt`
- `ui/screens/TabletScreen.kt`
- `ui/screens/SettingsScreen.kt`
- `ui/theme/Colors.kt`
- `ui/theme/Motion.kt`
- `data/Models.kt`

### LastWave Native
Repository: https://github.com/Clash-Projects/LastWave-Native  
Reference branch: `feat/app-skins`  
Audited areas:
- `data/skin/SkinChrome.kt`
- `data/skin/SkinSet.kt`
- `data/skin/SkinSettings.kt`
- `ui/settings/SettingsAppearanceSection.kt`
- `ui/player/BottomNavigationOverlay.kt`

