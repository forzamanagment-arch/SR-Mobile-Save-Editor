# Glasmio complete integration matrix

This matrix is the acceptance checklist for the Glasmio rebuild. The Showcase is a diagnostic screen, not a substitute for using the library's native components in production screens.

## Rendering and materials
- [x] GlasmioTheme and GlasmioBackdropHost are used by the new launcher and Showcase.
- [x] Regular and Prominent GlassSurface materials are demonstrated.
- [x] All six published Glasmio artifacts are explicit app dependencies: core, glass, ui, scaffold, preference, icons.
- [ ] Clear material and per-surface frost/color-preservation options demonstrated.
- [ ] Backdrop sampling, blur, inner/outer refraction, highlight, shadow, tint, SDF edge, and HDR behavior visually checked on API 33+ hardware.
- [ ] API 31/32 fallback checked; AGSL refraction is not expected on those versions.
- [ ] Reduce Transparency behavior and dark/light appearance checked.

## Motion and interaction
- [ ] Native spring motion and retargeting.
- [ ] Liquid menu and source-preview morph.
- [ ] Popover/tooltip presentation and dismissal.
- [ ] Alert entrance/dismissal.
- [ ] Sheet medium/large detents, drag resistance, scroll handoff, and compact-height behavior.
- [ ] Navigation push/pop, parallax, dimming, shadows, swipe-back.
- [ ] Collapsing page title and progressive toolbar blur.
- [ ] Pull-to-refresh rebound, overscroll, and navigation-bar compaction.

## Component families
- [x] Button, switch, slider, stepper, segmented control, text field, search bar.
- [ ] Icon button and SF Symbols provider/resolver.
- [ ] Volume/adaptive slider and color picker.
- [ ] Picker view, date picker, calendar.
- [ ] Page control, progress view/indicator, unavailable-content view, badges.
- [ ] Editable text, selection host/menu, magnifier/loupe.
- [ ] Message bubbles, context menu, reactions.
- [ ] Cards, grouped lists, list rows, swipe actions, reorderable groups, scrollbars.
- [ ] Top/bottom toolbars, navigation bar, tab items, floating search.
- [ ] Menus, cascading menus, pop-up buttons, tooltips, popovers.
- [ ] Alerts, alert fields, bottom sheets, action sheets, modal overlays.
- [ ] Preference entry, switch preference, edit preference, list and enum preferences.

## Production integration rules
1. Prefer Glasmio's component when a matching component exists. Do not recreate it with Material 3 or custom Compose drawing.
2. Keep application state, persistence, file access, parsing, Shizuku, conversion and backup logic outside UI components.
3. Preserve existing behavior and data formats. UI migration must not change save-writing semantics.
4. Keep a working API 31 fallback where Glasmio intentionally degrades effects; do not claim shader parity below API 33.
5. The rebuild is not complete until every checklist item is implemented or explicitly documented as unsupported by the published API, and CI plus physical-device checks pass.

## Current implementation snapshot
- New Compose launcher uses the Glasmio theme/backdrop and glass surfaces.
- Home screen links to an interactive Showcase screen.
- Showcase currently demonstrates regular/prominent glass and core controls/input.
- Feature screens still use compatibility routes; editor, converter, analyzer and backup UI are not yet fully migrated.
- main remains untouched. legacy/mechanics-preserved remains the pre-rebuild snapshot.
