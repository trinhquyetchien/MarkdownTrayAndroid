# Design research and decisions

All 13 images in `/home/trinhquyetchien/Pictures/markdowntray_ui` were opened on 2026-12-08. This is a design audit, not permission to reuse the imagery.

| Reference | Useful pattern | Decision |
| --- | --- | --- |
| `Pasted image.png` | Todoist widget adapts flat task rows to large, medium and small sizes; overdue has its own heading | Prioritize readable title, count and first tasks; keep actual widget sizes compact |
| `Pasted image (2).png` | Bottom destinations have a clear active icon and label | Preserve labels and selection semantics, avoid oversized raised cutouts |
| `Pasted image (3).png` | Calm navigation and warm highlighted daily task card | Use a single emphasis per screen |
| `Pasted image (4).png` | Flame, current count and week strip establish streak hierarchy | Add monthly history and numeric progress alongside flame |
| `Pasted image (5).png` | Intentional light/dark atmosphere | Use distinct semantic palettes rather than inversion; no copied landscape art |
| `Pasted image (6).png` | Compact weekly completion indicators | Use small check/flame indicators with accessible text |
| `024fd550700dd71f58f392c0cb34e797.jpg` | Petrol and amber, clear day summary | Teal for action, amber for achievement |
| `2adc13e63d3cb18ce08f969906c8d585.jpg` | Day strip plus time spine and reminder status | Separate time from event content |
| `4707420700a057f6289f4657917ccf20.jpg` | Week strip and softly tinted event cards | Match visual density without oversized illustrations |
| `55f8d2478d75e6006958591f6a9456bf.jpg` | Reserved calendar selection and compact event list | Selected date should be obvious without obscuring event data |
| `759cec6d2c40484eae3117784ad5878c.jpg` | Content-first tasks and section headings | Reduce card chrome in task lists |
| `7f012347bf042ec8f79253129503b8db.jpg` | Muted sage progress grid | Keep history calendar readable in both themes |
| `f6d877adc9b2eeebf16dfb97b2eacc4b.jpg` | Clear hourly gutter and colored event blocks | Preserve consistent scale across 1/3-day views |

Official Android references:

- [Android widget style](https://developer.android.com/design/ui/mobile/guides/widgets/style): responsive hierarchy and separate light/dark widget surfaces.
- [Compose gesture guidance](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures): long press drag should coordinate with scroll and use separate input handlers where needed.
- [Compose drag API](https://developer.android.com/reference/kotlin/androidx/compose/foundation/gestures/package-summary): `detectDragGesturesAfterLongPress` has start, move, end and cancel callbacks.

Existing [`DESIGN.md`](DESIGN.md) records earlier public Mobbin, Dribbble, Behance and accessibility research. The local references above guide this iteration; no proprietary asset is copied.
