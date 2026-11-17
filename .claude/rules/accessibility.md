---
paths:
  - "app/src/main/java/**/core/ui/**"
  - "app/src/main/java/**/core/theme/**"
  - "app/src/main/java/**/feature/**"
---

# Accessibility (Compose UI)

The users have speech, motor or vision impairments, so these are product requirements, not polish.

- **Every clickable surface needs an explicit `role = Role.Button`.** Material 3's
  `Card(onClick = ...)` / `Surface(onClick = ...)` set no semantic role by default (the M3 KDoc
  says so).
- **Announce a row as one clean unit:**
  - If the merged text is exactly what's already visible (e.g. `SettingsRow`, `VoiceRow`): wrap
    with `Modifier.semantics(mergeDescendants = true) {}` as the *outer* modifier, with
    `.clickable(role = Role.Button)` nested inside it.
  - If the announcement must differ from the visible text (e.g. `QuickPhraseRow`, `VoiceRow`):
    `Modifier.clearAndSetSemantics { contentDescription = …; role = Role.Button }`. Apply it to
    the clickable row only, never to a container that also holds content that should stay
    independently readable. An early `HelpCard` put it on the whole `Card` and silently hid the
    expanded body text from TalkBack.
- **No "Tap to …" hints in `contentDescription`.** TalkBack users double-tap and Switch Access
  users select, so "tap" is wrong for both. Pass `onClickLabel` (`clickable(onClickLabel = …)`)
  instead: TalkBack reads it as "Double-tap to <label>", so labels are lowercase verb phrases
  ("say it out loud"; Polish infinitives, "wypowiedzieć na głos"). State goes in
  `stateDescription` (`HelpCard`'s Expanded/Collapsed, a phrase row's "Speaking"), and selection
  in `selected` (`VoiceRow`), which TalkBack announces in its own language.
- **Never set `contentDescription` or `stateDescription` on a text field.** Compose's
  accessibility delegate overwrites a text field's `stateDescription`. A `contentDescription`
  replaces the placeholder that TalkBack otherwise reads as the hint, and switches off reading
  the typed text by line or page. The placeholder (merged into the field) is the label.
- **`heading()` goes on the `Text`, not a wrapping `Box`.** TalkBack focuses the text node and
  never lands on a non-focusable parent, so a heading flag set there is never announced.
  Headings: top-bar titles, "Quick access", Settings section titles, voice-picker language groups.
- **Every screen root sets `semantics { paneTitle = … }`** so TalkBack announces the screen on
  navigation; Compose Navigation doesn't do this by itself.
- **Sliders (`SliderRow`) carry a `label` and announce their value as a percentage of the
  default** ("100%" = normal). Material's own announcement is the raw "1.0", or 50% of the range.
- **Text containers use `heightIn(min = …)`, never a fixed `height`**, or text clips at large font
  sizes. Touch targets are ≥ 48dp.

## Contrast: decided, don't "fix" it unprompted

Light-mode contrast fails WCAG AA **on purpose for now (2026-11-17 decision).** Secondary text
`blueDark` #889DAC is 2.5–2.8:1 (needs 4.5:1). Orange `orangeMain` #FF792E icons and text are
2.0–2.6:1 (icons need 3:1, small text 4.5:1), including the Speak badge icon, which shows the
volume level. Dark mode passes. If revisited, keep the hues: #5B7282 (5.0:1), #E05100 for icons
(≥3:1, including on `orangeLight`), #CF4A00 for small orange text (4.5:1).

## Checking your work

`uiautomator dump` under-reports Compose semantics, and a real TalkBack pass by a human is the
definitive check. See `docs/manual-verification.md` for how to dump the merged semantics tree.
