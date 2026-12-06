# Markdown Tray — mobile design system

## Direction and reference audit

Seven local references in `/home/trinhquyetchien/Pictures/markdowntray_ui` were opened and visually inspected before editing code. Approximate visual colors below are interpretations, not sampled brand specifications.

| Reference | Observed principles | Adaptation |
| --- | --- | --- |
| `024fd550700dd71f58f392c0cb34e797.jpg` | Deep petrol, warm amber, white canvas; clear daily summary and calendar hierarchy | Restrained teal actions, readable task progress; omit illustration tiles, shadows and oversized promotional summary |
| `2adc13e63d3cb18ce08f969906c8d585.jpg` | Sage day selector, quiet timeline, reminders alongside time, minimal bottom navigation | Distinct selected day, separate time column, labeled alarm state; omit decorative leaves |
| `4707420700a057f6289f4657917ccf20.jpg` | Strong title, compact week strip, activity timeline, tinted event surfaces | Clear title/date hierarchy, soft event tint; omit gradients, decorative activity illustrations and floating dock |
| `55f8d2478d75e6006958591f6a9456bf.jpg` | Neutral calendar, restrained selection, compact rows, sparse icons | Calm backgrounds, visible selected state; retain the app's existing week/day navigation rather than inventing a month screen |
| `759cec6d2c40484eae3117784ad5878c.jpg` | Content-first notes, section headings, task circles, little container chrome | Flat task and file rows, one overflow menu per task; preserve Markdown hierarchy and all edit/delete actions |
| `7f012347bf042ec8f79253129503b8db.jpg` | Cream canvas, sage surfaces, slate text, generous spacing | Warm paper and botanical palette; omit unrelated progress heatmaps and decorative mascot |
| `f6d877adc9b2eeebf16dfb97b2eacc4b.jpg` | Large Today heading, separate hour gutter, soft event colors, comfortable text | Time gutter and multiline event notes; smaller practical radii and type that fits Vietnamese text |

External research: [Framebin / Todoist](https://framebin.co/apps/todoist) describes real task, due-date and calendar flows; [Mobbin](https://mobbin.com) is a library of shipped screens. Only their public pages were readable, not full authenticated screen collections. [Apple accessibility guidance](https://developer.apple.com/design/human-interface-guidelines/accessibility.md) informed scalable text, contrast and redundant state cues. [Dribbble calendar results](https://dribbble.com/search/mobile-calendar) and [Behance calendar results](https://www.behance.net/search/projects/mobile%20calendar) were secondary concept discovery, not copied layouts. Flutter Awesome was accessible but did not justify changing the native stack. Material 3 returned a JavaScript shell; Figma Community, Refero and Pageflows were inaccessible through the available browser tool.

## Existing architecture and preserved flows

Kotlin, Jetpack Compose, Material 3, a single `MainActivity`, and five primary tabs: Today, Calendar, Alarms, Deadline, Settings. The file library opens from Settings; individual notes and the Markdown editor are dialogs. Screen state comes from ViewModels / StateFlow, with local files and directory observers in the data layer. Calendar supports agenda, draggable timeline, recurrence and alarm configuration. Alarms support standalone and calendar reminders. Three RemoteViews widgets display tasks and calendar data.

The redesign does not change data formats, storage paths, recurrence calculations, scheduling, sync, permission contracts or repository/ViewModel methods. Existing write feedback and confirmation flows remain. Initial weaknesses: excessive floating/navigation chrome; repeated bordered cards; small choice controls; full date competing with navigation actions; alarm summary/permissions outside scrolling content; fixed dialog widths; missing surface-role definitions; saturated calendar blocks with white text regardless of user color; hardcoded light widget/native-dialog colors.

## Color roles

| Role | Light | Dark |
| --- | --- | --- |
| Background | `#F7F7F2` | `#101713` |
| Surface | `#FFFEFA` | `#141D19` |
| Primary / action | `#176B63` | `#9DD4C7` |
| On primary | `#FFFFFF` | `#07382F` |
| Primary container | `#DCECE5` | `#234D44` |
| On primary container | `#183F39` | `#C5EDE1` |
| Text | `#20352F` | `#E4EBE4` |
| Secondary text | `#4D5B54` | `#B9C8BE` |
| Outline | `#D8DED7` | `#3D4B42` |
| Error | `#BA1A1A` | `#FFB4AB` |

Teal is used for actions/selection/completion; amber for attention; red for destructive actions. Complete Material surface roles are defined in `Theme.kt` rather than inheriting unrelated default purple tones. User event colors remain data and are rendered as low-opacity tints over the theme surface, with theme text for legibility. Widget XML tokens mirror the Compose palette, with `values-night` variants. No wallpaper-dependent colors or gradients.

## Typography

Bundled Be Vietnam Pro: regular, medium, semibold and bold. Use Material typography roles rather than ad hoc text sizes. Display 32/40 for alarm times; headline 28/36 or 24/32 for screen titles; title 20/26 and 16/22; body 16/24 and 14/20; secondary 12/16. Use sentence case. Do not lower secondary text opacity. Long task and agenda text wraps. Existing 24-hour timeline remains a compact spatial overview; agenda/detail views provide full text.

## Dimensions and components

`TraySpace`: **4, 8, 12, 16, 24, 32 dp**. Typical screen margin 16; content padding 16–24; item gaps 8–12; section gaps 24. `TraySize` centralizes 48dp touch targets, 24dp icons, 20/16dp secondary icons, 560dp dialog cap, 840dp content cap, 600dp rail breakpoint and 96dp list clearance for FABs. Timeline hour/column geometry is independent of the spacing scale.

Radii: 8dp extra-small, 12dp small, 16dp medium, 24dp dialog/large. Circles only for selected icon controls, color choices and FABs. Static surfaces use no shadows; drag elevation communicates movement. Material buttons, inputs, switches and menus retain native ripple, semantics and disabled states.

Reusable components in `ui/components/TrayComponents.kt`:

- `TrayTopBar`: common background and native navigation/action layout.
- `TrayEmptyState`: one icon, heading, useful next-step text, optional action.
- `TrayChoice`: minimum-height selectable control with selected semantics.
- `TrayDialog`: capped width, safe area, keyboard padding, natural height and scrolling.

Task actions are in a single labeled overflow menu; the row is a semantic checkbox. Agenda entries use a time gutter plus an unbordered softly tinted event surface. Alarm time is the focal point, with title and repeat information on separate lines. Alarm summaries and permission prompts scroll with the alarms. Date, color and repeat choices scroll/wrap instead of compressing into tiny targets. Settings keeps functional groups; file rows have less chrome.

## Navigation, adaptation and accessibility

Five labeled bottom destinations on compact windows; navigation rail at 600dp and above. Selection survives recreation; saveable tab content retains supported state. Root consumes system insets before child scaffolds; IME padding protects task input. Full-screen editors account for IME and consumed padding. Calendar/alarm dialogs scroll and cap width. Agenda and file/alarm lists reserve space below the final item for their FAB.

Use 48dp minimum for interactive targets, full-opacity secondary text, TalkBack names on actions/switches, selected/check states, and icons/text alongside color. State is never conveyed only by event color. Color choices include a semantic label; repeated days and week dates expose selection. Test 320/360/412/600+dp, portrait/landscape, 1.0/1.5/2.0 font scales, and both themes before release.

## State and motion

Empty notes/calendar/library/alarms use the shared empty component. Missing file state uses the actual `SyncStatusInfo` message, not a fake synced indicator. Existing Toast feedback and destructive confirmations remain. Task completion uses a short animated progress update; native ripple and switches carry other micro-interactions. No looping decoration, fake loading delays, placeholder tasks or invented server states. Current repositories load synchronously and do not expose a loading/error state for every screen; this UI change does not pretend otherwise.

## Verification and remaining release gate

See `docs/verification/RESULTS.md` for executed checks and explicit environment limitations. A real device/emulator screenshot comparison is required before calling this release-ready. No screenshots or rendered results should be inferred from source changes alone.
