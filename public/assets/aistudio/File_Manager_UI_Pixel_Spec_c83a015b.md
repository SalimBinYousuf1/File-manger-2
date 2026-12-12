# File Manager: UI Pixel Specification

This document describes the user interface only: how every screen looks, how every component is built, and how it moves. It contains no storage, indexing, encryption, or file operation logic. Those are specified separately.

It is matched to the six reference images on a 412 × 915 dp screen (Pixel 8). Every value is in dp unless marked sp (text size) or % (opacity). Coordinates are measured from the top-left corner of the screen, with y = 0 at the very top of the display, including the status bar area. The status bar is drawn by the system and is never recreated in the app.

---

## 0. Scope and Accuracy

- Covered: design tokens, components, all 13 screens shown in the references, the UI-only states that the references do not show (onboarding pages 2 and 3, empty, loading, error, Trash, Safe Folder lock, Favorites, dialogs, snackbars), motion, icons, illustrations, and a verification procedure.
- Measurements were taken from the supplied reference images, scaled to 412 dp wide. Expect a deviation of about ±2 dp on positions and ±1 sp on text sizes until the overlay check in Section 12 is run against the screens.
- If the original design file (Figma, Sketch, or Adobe XD) is available, it takes precedence over this document. Export the frames and run the overlay check; any difference beyond tolerance is corrected in the design file first, then in this document.

---

## 1. Design Principles

1. **Quiet surfaces, one accent.** Backgrounds are cool off-white. Cards are white. Orange is the only accent and is reserved for actions, toggles, selection, and the active tab.
2. **Soft depth, no hard edges.** Cards use a 20 to 24 dp radius and a faint two-layer shadow. Dividers are hairlines, never boxes.
3. **Large, confident type.** Screen titles are large and bold. Secondary information is small, grey, and always on one line where possible.
4. **Icons carry meaning, text confirms it.** Every icon button has a label in the tooltip and in accessibility. Category tiles always show a label.
5. **Motion is short and physical.** Transitions take 250 to 350 ms. Nothing bounces more than once.
6. **Empty space is intentional.** Top and bottom margins are generous; lists breathe with 12 dp between cards.

---

## 2. Design Tokens

### 2.1 Colour (light theme)

| Token | Hex | Used for |
|---|---|---|
| `bg.app` | #F2F2F7 | Screen background |
| `bg.card` | #FFFFFF | Cards, rows, tab bar, sheets |
| `bg.field` | #E9E9EE | Home search pill, grey chips, segmented track |
| `bg.fieldSoft` | #F2F2F6 | Search screen input, Permission rows, neutral tiles |
| `bg.selectedRow` | #FFF0E0 | Selected row tint (orange at 12% on white) |
| `text.primary` | #0B0B0F | Titles, file names, values |
| `text.secondary` | #8A8A93 | Metadata, subtitles, placeholders in fields |
| `text.tertiary` | #B9B9C2 | Hints, unselected check rings |
| `divider` | #E4E4EA | Row separators, card strokes |
| `accent` | #FF9500 | Links, active tab, toggles on, selection, selected chip |
| `accent.gradient.start` | #FFA640 | Primary button gradient start (left) |
| `accent.gradient.end` | #FF8200 | Primary button gradient end (right) |
| `accent.soft` | #FFF1DF | Badge background, selected Move to row |
| `toggle.off` | #E5E5EA | Toggle track when off |
| `toggle.knob` | #FFFFFF | Toggle knob |
| `destructive` | #FF3B30 | Delete, Empty, validation error text |
| `folder.body` | #FFCB45 → #F7AE1C | Folder icon, top to bottom gradient |
| `folder.tab` | #F5A623 | Folder tab shade |
| `type.blue` | #2F7BF6 | Documents (DOCX), Downloads icon, Move to Documents |
| `type.violet` | #7C5CF5 | Videos category, Favorites collection star, JPEG badge |
| `type.purple` | #7B5CFA | Audio files and audio category |
| `type.green` | #2DBE60 | Images in search tiles, Apps category |
| `type.red` | #FF3B30 | Video thumbnail play square |
| `type.pdf` | #FF9500 | PDF file icon |
| `type.black` | #0B0B0F | Trash icon, SD card glyph |
| `scrim` | #000000 at 40% | Bottom sheet scrim |
| `pill.dark` | #2B3550 at 85% | Page counter pill in File Details |
| `shadow.card` | #141428 at 6% (y 6, blur 18) plus #000000 at 4% (y 1, blur 2) | Cards |
| `shadow.bar` | #141428 at 10% (y 8, blur 24) | Bottom tab bar and action bar |

### 2.2 Colour (dark theme, required for release)

| Token | Hex |
|---|---|
| `bg.app` | #000000 |
| `bg.card` | #1C1C1E |
| `bg.field` | #2C2C2E |
| `bg.fieldSoft` | #1C1C1E |
| `bg.selectedRow` | #3A2A17 |
| `text.primary` | #FFFFFF |
| `text.secondary` | #8E8E93 |
| `text.tertiary` | #48484A |
| `divider` | #38383A |
| `accent` | #FF9F0A |
| `toggle.off` | #39393D |
| `shadow` | none (use `divider` strokes instead) |

Folder, type, and accent gradients keep their light values.

### 2.3 Typography (Inter, bundled, OFL)

| Token | Size / line | Weight | Colour | Used for |
|---|---|---|---|---|
| `display` | 40sp / 46sp | Bold 700 | text.primary | Splash title "File Manager" |
| `largeTitle` | 32sp / 38sp | Bold 700 | text.primary | Home, Recent, Files titles |
| `title1` | 26sp / 32sp | Bold 700 | text.primary | Allow Access, Create Folder hero title, onboarding titles |
| `titleCentered` | 17sp / 22sp | SemiBold 600 | text.primary | Centred top bar titles ("Internal Storage", "Move to", "3 Selected") |
| `sectionHeader` | 22sp / 28sp | SemiBold 600 | text.primary | "Today", "Collections", "Storage Locations", "Choose Destination" |
| `sectionHeaderSmall` | 17sp / 22sp | Regular 400 | text.secondary | "Choose Destination" (reference 6), "Location" |
| `rowTitle` | 17sp / 22sp | Regular 400 | text.primary | Settings rows, More Options rows, folder names |
| `rowTitleStrong` | 17sp / 22sp | SemiBold 600 | text.primary | File names in lists |
| `rowMeta` | 13sp / 18sp | Regular 400 | text.secondary | Size and date lines |
| `cardTitle` | 15sp / 20sp | Medium 500 | text.primary | Category tile labels, collection titles |
| `chip` | 15sp / 20sp | Medium 500 | text.primary (selected: white) | Filter chips, Date/Size/Type dropdowns |
| `button` | 17sp / 22sp | SemiBold 600 | white | Primary buttons |
| `link` | 15sp / 20sp | Medium 500 | accent | "See all", "Clear", "Not Now" is text.secondary |
| `tabLabel` | 11sp / 14sp | Medium 500 | accent (active) / text.secondary | Bottom tab labels |
| `storageNumber` | 22sp / 26sp | Bold 700, tabular | text.primary | "72.3 GB" |
| `storageUnit` | 17sp / 22sp | Regular 400 | text.secondary | "/ 128 GB" |
| `caption` | 12sp / 16sp | Regular 400 | text.secondary | Helper text under fields |
| `counter` | 13sp / 16sp | SemiBold 600 | white | Page counter "1 / 1" |

### 2.4 Shape and spacing

| Token | Value |
|---|---|
| `space.screenH` | 24 |
| `space.sectionGap` | 28 (between major blocks) |
| `space.cardGap` | 12 (between cards in a stack) |
| `space.rowInset` | 16 (horizontal padding inside card rows) |
| `space.iconText` | 12 |
| `radius.card` | 20 |
| `radius.cardLarge` | 24 (storage card, tab bar, sheets top) |
| `radius.row` | 16 (search-by-type tiles, move-to rows) |
| `radius.chip` | 18 (height 36 pill) |
| `radius.pill` | full |
| `radius.thumb` | 14 |
| `radius.field` | 22 (search pill 44 high) |
| `radius.button` | 28 (56 high) |
| `height.topBarButton` | 44 (circle) |
| `height.row` | 72 (list rows with thumbnail), 64 (settings rows), 56 (short history rows) |
| `height.field` | 44 (home search), 52 (create folder name field), 56 (search screen field) |
| `height.button` | 56 |
| `height.chip` | 36 |
| `height.tabBar` | 64 content + navigation inset, floating 16 dp from left and right and 12 dp above the navigation inset |

### 2.5 Iconography

- Style: outlined, 1.6 dp stroke, rounded caps and joins, 24 dp grid.
- Sizes: 24 dp in tab bar and rows; 22 dp inside 44 dp round buttons; 28 dp in category tiles; 20 dp inside chips and field leading icons; 14 dp for chevrons (`chevron.right`, 1.6 dp stroke, `text.tertiary`).
- Colour follows the type tokens in Section 2.1 unless the icon sits on a neutral surface, then `text.primary`.
- Full list used in the screens: search, more (three vertical dots), back chevron, close, trash, share, open-in-new, folder, folder-plus, paste, move (folder with arrow), copy, pencil, archive box, info, image-frame, star (outline and filled), gear, clock, calendar, dimensions (corner brackets), box size, phone, SD card, drive, download, play-frame, note, document, image, grid view, list view, sort chevron, home, checkmark, plus, radio ring, shield with keyhole, bell, folder with shield, broom, two-document duplicate, question mark, eye, lock, sliders, keyboard.

### 2.6 Elevation and blur
- Cards: `shadow.card`. No elevation on the background.
- Tab bar and action bar: `shadow.bar` plus a 0.5 dp `divider` stroke at 50% and a background of `bg.card` at 92% with a 20 dp backdrop blur where the platform supports it. Without blur, use solid `bg.card`.
- Round top buttons: `bg.card` fill, shadow `shadow.card` at half strength.

---

## 3. Grid and Layout Rules

- Screen is 412 wide. Horizontal margin is 24 on both sides for all content. Tab bar and floating bars sit 16 dp from the left and right.
- Content width is 364 dp.
- Three-column grid (Folder grid mode): column width 112 with 12 dp gutter, aligned to the 24 dp margins.
- Four-column grid (Home categories): tiles 88 wide with a 4 dp horizontal gap, starting at x 24 (x 24, 116, 208, 300). Rows are 12 dp apart. This is the final rule and overrides the tile sizes in Section 4.5 and 5.5.
- Two-column grid (Collections): 176 each, gutter 12.
- Top safe area: content starts 8 dp below the system status bar inset on screens with a top bar.
- Bottom safe area: content stops 16 dp above the tab bar or action bar; floating bars sit above the navigation inset.
- When the keyboard is shown (Create Folder, Search), the scroll view reduces height so the focused field stays at least 16 dp above the keyboard top.

---

## 4. Components

Each component lists anatomy, dimensions, and states. Variants are named exactly as used in screens.

### 4.1 Top bar

Three variants:

**A. Large title (Home, Recent, Files, Me, Favorites, Trash)**
- Row: height 44, top offset 8 below status inset.
- Left: title in `largeTitle`, baseline 6 dp under the row top, left edge at 24.
- Right: up to two round buttons (44 × 44) with 12 dp gap; right edge of the right-most button at 388 (24 from the screen edge).
- Title occupies the row; buttons are vertically centred on the title's x-height.
- Scrolling: title stays; on scroll past 40 dp the bar gains `bg.app` at 92% with a 0.5 dp bottom divider and the title shrinks to `titleCentered` at the left.

**B. Centred title with back (Internal Storage, Move to, Create Folder, Storage, About, Settings)**
- Row: height 44, top offset 8.
- Left: round back button 44 × 44 at x 24. Chevron-left 22 dp.
- Centre: title `titleCentered`, centred horizontally on the screen (x 206), vertically centred on the 44 row.
- Right: optional round button(s), same as A.
- Fill of round buttons: `bg.card`, shadow `shadow.card` at half strength, 0.5 dp `divider` stroke at 40%.

**C. Selection bar (3 Selected)**
- Left: close button (X), round 44, same fill.
- Centre: "3 Selected" in `titleCentered`; for one item "1 Selected".
- Right: trash button (round 44) and more button (round 44), 12 dp gap.

**D. Form bar (Create Folder)**
- Left: round back button.
- Centre: "Create Folder" `titleCentered`.
- Right: "Done" in `accent` `button` style (17sp SemiBold), no background, touch target 44 × 44. Disabled state: `text.tertiary`.

### 4.2 Search fields

**Home search pill**
- Position: 16 dp below the large title row.
- Size: width 364, height 44, radius 22.
- Fill `bg.field`. No stroke. No shadow.
- Leading magnifier 20 dp at x 40 (16 inset), colour `text.secondary`.
- Placeholder "Search files..." in `rowTitle` at x 70, colour `text.secondary`.
- Tap opens Search with focus.

**Search screen field**
- Position: top offset 8, to the left of the "Cancel" label.
- Size: width 288 (364 minus 76 for Cancel), height 56, radius 28.
- Fill `bg.field` at 100%, shadow `shadow.card` at half strength.
- Leading magnifier 22 dp at x 22 from the field's left edge, colour `text.secondary`.
- Placeholder "Search in Files..." in `rowTitle`, colour `text.secondary`.
- Trailing clear (20 dp circle, `text.tertiary` fill, white X) appears when text is non-empty.
- "Cancel" to the right at the field's vertical centre, `rowTitle`, colour accent, width 56, right-aligned at x 388.

**Create Folder name field**
- Width 364, height 52, radius 20, fill `bg.card`, shadow `shadow.card`.
- Text in `rowTitle` 17sp, left inset 16. Cursor 2 dp wide, 22 dp tall, accent.
- Trailing clear: 22 dp circle, fill `text.tertiary` at 80%, white X 12 dp.

### 4.3 Chips

- Height 36, radius 18, horizontal padding 16, gap between chips 10.
- Unselected: fill `bg.field`, label `chip` in `text.primary`.
- Selected: fill accent gradient (accent to accent darker 10%) or solid accent, label white `chip`.
- Dropdown chips (Advanced Search): trailing chevron-down 12 dp inside the chip, 6 dp after the label.
- Tap animation: fill cross-fades 200 ms.
- Horizontal scroll: chips start at x 24 and the row bleeds to the right screen edge; the last visible chip is cropped at x 412 by design.

### 4.4 Storage card (Home)

- Size: width 364, height 104, radius 24, fill `bg.card`, shadow `shadow.card`.
- Inner padding 20.
- Donut at left: outer diameter 88, stroke 10, track `bg.field`, arc `accent`, arc starts at 12 o'clock and runs clockwise to the used fraction (56%). Round line caps. Centre: drive icon 24 dp, `text.primary`.
- Text block at x 128 from card left: "72.3 GB" in `storageNumber`, followed on the same line by " / 128 GB" in `storageUnit`.
- Below it, "56% used" in `rowMeta`.
- Progress bar below that: height 4, radius 2, width 136, track `bg.field`, fill accent, 56% filled. Starts 8 dp under the meta line.
- Trailing chevron-right 14 dp, vertically centred, 20 dp from the right edge.
- Tap: opens storage details. Pressed state: card scales to 0.985 over 120 ms.

### 4.5 Category tile (Home)

- Size: 88 × 84, radius 20, fill `bg.card`, shadow `shadow.card`.
- Icon 28 dp centred at top offset 16.
- Label `cardTitle` centred at top offset 52, one line, may truncate with ellipsis.
- Row of two rows, four tiles each, row gap 12, column gap 8.
- Pressed: fill `bg.field` at 60% for 120 ms.

Tile content (reference 2, left):

| Row | Tile | Icon | Icon colour | Label |
|---|---|---|---|---|
| 1 | 1 | image (landscape) | #FF9500 | Images |
| 1 | 2 | play in rounded square | #7C5CF5 | Videos |
| 1 | 3 | document page with lines | #2F7BF6 | Documents |
| 1 | 4 | music note | #2DBE60 | Audio |
| 2 | 1 | download arrow into tray | #2F7BF6 | Downloads |
| 2 | 2 | cube | #2DBE60 | Apps |
| 2 | 3 | star | #FF9500 | Favorites |
| 2 | 4 | trash can | #0B0B0F | Trash |

### 4.6 Collection card (Home)

- Size: 176 × 80, radius 20, fill `bg.card`, shadow `shadow.card`.
- Icon 32 dp at x 16, vertically centred. Recent Files uses a blue clock (#2F7BF6). Favorites uses a violet star (#7C5CF5).
- Title `cardTitle` at x 60, top offset 22.
- Meta "24 items" / "12 items" in `rowMeta` under the title.
- Trailing chevron-right 14 dp, 14 dp from the right edge.

### 4.7 Section header

- Text in `sectionHeader` at x 24, baseline 24 dp below the previous block's bottom.
- Trailing link "See all" in `link` accent with chevron-right 14 dp, right edge at 388, vertically aligned with the header's x-height.
- Spacing: 28 above (between blocks), 12 below (to the card).

### 4.8 List card and rows

- List card: width 364, radius 20, fill `bg.card`, shadow `shadow.card`. Rows stacked inside; no gap between rows; separators inset.
- Row (file with thumbnail): height 72, horizontal padding 16.
  - Thumbnail 56 × 56, radius 14, at x 16 from the card's left edge, vertically centred.
  - Name `rowTitleStrong`, at x 84 (16 + 56 + 12), top offset 16 within the row.
  - Meta `rowMeta` at x 84, top offset 40 within the row.
  - Trailing kebab (three dots, 20 dp, `text.secondary`) in a 44 × 44 touch target, centred at x 362 (24 inset from card edge minus 16 pad, aligned to the design).
- Separator: 0.5 dp `divider`, starts at x 84 and ends at the right padding edge (x 348).
- Pressed: row fill `bg.field` at 60%.
- Folder row: same geometry, with a folder icon 56 × 52 at x 16 (folder icons are wider than tall, so the icon is 56 wide and 52 high).
- Settings row: height 56, leading icon 24 at x 16, label `rowTitle` at x 56, value `rowMeta` or `rowTitle` in `text.secondary` at right, chevron after value 14 dp with 8 dp gap, right edge at 348.

### 4.9 Thumbnails and file icons

- Media thumbnail: 56 × 56, radius 14, `object-fit: cover`. Shows the real media; placeholder while loading is a `bg.field` square with a 20 dp icon of the file type in `text.tertiary`.
- Video thumbnail: a media thumbnail with a 22 dp white play glyph centred inside a 26 dp circle, fill black 35%. In Recent, reference shows a plain red square (#FF3B30) with a white play glyph for VID files without a poster frame; use that style when no frame is available.
- Document file icon (DOCX): 56 × 56, rounded 14, fill `type.blue`, white document glyph 28 dp with three horizontal lines, centred. Matches reference 1 "Notes.docx" (blue).
- PDF file icon: the red-orange PDF sheet from the references (`type.pdf` #FF9500) with a folded top-right corner and the white "PDF" label at the lower third, 56 × 56 in list rows. In Study Material the icon is the orange PDF sheet.
- Audio file icon: 56 × 56, no fill; a purple note glyph (`type.purple`) at 40 dp, centred, as in reference 1 (Song.mp3).
- JPEG badge in File Details: 52 × 52, radius 12, fill `type.violet` with a white landscape glyph, matching reference 5 (left).
- Folder icon: 56 × 52. Yellow body `folder.body` gradient, with a back tab `folder.tab` on the upper left. A 1 dp inner highlight along the top edge at white 35%.

### 4.10 Selection check

- Selected: 24 dp circle, fill accent, white checkmark 14 dp, 1.6 dp stroke.
- Unselected: 24 dp circle, stroke 1.6 dp `text.tertiary`, no fill.
- Placement: trailing, 16 dp from card right edge, vertically centred in the row.
- Transition: selected state scales 0.6 → 1.0 over 180 ms with a spring (damping 0.8).

### 4.11 Breadcrumb

- Row height 28, top offset 8 below the chips row, horizontal padding 24.
- Items: home glyph 18 dp (`text.secondary`), chevron 10 dp between items (`text.tertiary`), labels `rowMeta` at 15sp in `text.secondary`; the current item is `text.primary` SemiBold.
- Overflow: long paths scroll horizontally with a 24 dp fade at the edges.

### 4.12 Segmented toggle (view mode)

- Size: 80 × 40, radius 14, fill `bg.field`, padding 3.
- Two segments of 37 × 34, radius 11.
- Selected: fill accent, icon white 20 dp (grid icon in reference 2 right).
- Unselected: no fill, icon `text.secondary`.
- Transition: fill slides 200 ms.

### 4.13 Sort chip (Internal Storage)

- Height 40, radius 20, fill `bg.field`, padding 16 horizontal.
- Label "Name" in `chip` in `text.primary`, chevron-down 12 dp after a 6 dp gap.
- Position: top offset 12 below the top bar, x 24.

### 4.14 Toggle

- Size 51 × 31, radius 16 (fully rounded), track `toggle.off` when off, accent when on.
- Knob 27 dp, white, shadow 0 2 4 at 15%.
- Animation: 200 ms ease-out slide and track colour change.

### 4.15 Buttons

**Primary (gradient)**
- Size: width 364 (or as specified), height 56, radius 28.
- Fill linear gradient left to right: `accent.gradient.start` to `accent.gradient.end`.
- Label `button` white, centred.
- Shadow: 0 8 18 at #FF8200 at 28%.
- Pressed: scale 0.98 over 120 ms, shadow shrinks.
- Disabled: fill `bg.field`, label `text.tertiary`, no shadow.
- Used by: Allow, Search, Move, Done in Create Folder is text (not primary), Get Started, Continue, Unlock.

**Secondary (grey)**
- Same size as primary, fill `bg.field`, label `text.primary`. Used by Cancel in sheets and Reset Settings.

**Text button**
- Label `link` (accent) or `rowTitle` in `text.secondary` for Not Now.
- Touch target 44 × 44 minimum.

**Done (form bar)**
- Text button `button` accent, no background.

### 4.16 Bottom tab bar

- Floating, width 364 (16 inset from screen edges), height 64 content, radius 26, fill `bg.card` at 92% with blur 20, `shadow.bar`, 0.5 dp `divider` border at 60%.
- Position: 12 dp above the navigation inset.
- Four equal items, centred icons 24 dp at top offset 10, labels `tabLabel` at top offset 38.
- Active: icon and label `accent`. Indicator is the icon itself plus label; no pill background (matches references).
- Items: Home (house), Files (folder), Recent (clock), Me (person). Label "Recent" (decision D3).
- Tap: icon scales 1.0 → 1.08 → 1.0 over 220 ms; cross-fades colour.

### 4.17 Bottom action bar

- Same geometry as the tab bar (364 wide, height 64, radius 26, floating).
- Items: four equal columns. Icon 24 dp at top offset 10, label `caption` (12sp) at top offset 38.
- Disabled items: icon and label `text.tertiary`.
- Used by: Internal Storage (New Folder, Paste, Sort, More) and Selection (Share, Move, Delete, More) and File Details (Open, Share, Delete, More).
- Delete label uses `destructive`.

### 4.18 Bottom sheet

- Top radius 24, fill `bg.app` (sheet body uses `bg.card` for the list card and `bg.app` behind).
- Drag handle: 36 × 5, radius 3, fill `text.tertiary` at 60%, 8 dp from the top edge, centred.
- Title "More Options" in `sectionHeader` at x 24, 20 dp below the handle.
- Scrim: `scrim` 40% over the screen behind; the top bar and rows remain visible under it.
- Open: spring from the bottom, 350 ms. Dismiss: swipe or scrim tap, 250 ms.

### 4.19 Dialogs

- Width 300, radius 20, fill `bg.card`, centred, scrim 40%.
- Title `rowTitleStrong` 17sp SemiBold centred, top padding 20.
- Body `rowMeta` 13sp, centred, 8 dp below title, max 3 lines.
- Buttons: two side by side, each 50% width, height 44, separated by 0.5 dp `divider`. Left cancel in `text.primary`, right confirm in accent (or `destructive` when destructive).

### 4.20 Snackbar and toast

- Position: 12 dp above the tab bar (or above the action bar), width 340, height 48, radius 16, fill `text.primary` at 92% (dark), label white `rowMeta` 15sp.
- Optional action label in accent, right side.
- Enter: slide up 16 dp + fade 200 ms. Exit: fade 150 ms. Auto-dismiss after 4 s.

### 4.21 Dropdown menu (Date, Size, Type)

- Anchored under the chip, width 200, radius 16, fill `bg.card`, shadow `shadow.card` at full strength.
- Rows 44 high, label `rowTitle`, checkmark accent on the selected option.

### 4.22 Progress

- Linear: height 4, radius 2, track `bg.field`, fill accent.
- Circular (for loading inside a card): 24 dp, 2.5 dp stroke, accent arc.

### 4.23 Empty state

- Vertically centred in the content area, 48 dp top offset from the content start.
- Illustration 160 × 160 (vector, Section 6.4).
- Title `title1` centred, 24 dp below illustration.
- Body `rowMeta` (15sp) centred, max width 260, 8 dp below title.
- Optional primary button, 220 wide, 16 dp below body.

### 4.24 Loading skeleton

- Used in lists while the first page loads.
- Rows: same geometry as list rows. Thumbnail placeholder `bg.field` 56 × 56, two text bars: 180 × 14 and 120 × 12, `bg.field`, radius 6.
- Shimmer: a 40% white band moves left to right across the skeleton every 1.2 s, looping.

### 4.25 Permission row (Allow Access)

- Height 72, horizontal padding 16.
- Icon 24 dp at x 16, colour `text.primary`.
- Title `rowTitleStrong` at x 56; subtitle `rowMeta` below.
- Toggle at right, 16 dp from the right edge.
- Separator inset 56.

---

## 5. Screens

Each screen gives: purpose, top-to-bottom layout with positions (y from screen top, x from left), text in exact strings, states, and the visual response to interaction.

### 5.1 Splash (reference 4, left)

- Background: `bg.app` with two soft wave shapes. Wave 1: from left edge at y 130 rising to the right edge at y 40, fill `#FFFFFF` at 60%, blur 1 dp. Wave 2: from the left edge at y 620 curving down to the right edge at y 720, fill `#E5E5EA` at 35%. Waves are vector paths with smooth cubic curves; no photographic texture.
- Hero folder: 220 × 200 vector at x 96, y 230 (top-left). Composition:
  - Back sheet: rounded rectangle 176 × 128, fill white at 75%, stroke 0.5 `divider`, at x 118, y 258.
  - Folder back body: 160 × 118 with the tab (top-left, 56 × 18), gradient `#FFB347` to `#FF9500`.
  - Front sheet: 170 × 100 at x 120, y 276, fill white at 55%, with a 1 dp white highlight on the top edge.
  - Front folder body: 176 × 110 at x 116, y 288, gradient from `#FFB648` (top-left) to `#FF8A00` (bottom-right), with an inner curve highlight (white at 25%) rising from the lower left.
  - Soft ground shadow: ellipse 200 × 24 at x 106, y 418, fill `#FF9500` at 14%, blur 14.
- Title "File Manager": `display`, centred, baseline at y 592.
- Subtitle "Organize • Manage • Explore": `sectionHeaderSmall` (17sp regular), centred, y 642. Bullets are `text.secondary` dots 4 dp with 8 dp spacing.
- Page dots: three dots at y 700, centred. Dot 1 accent 8 dp; dots 2 and 3 `text.tertiary` at 60%, 8 dp, spacing 12.
- Footer: "Smarter File Management" and "for a Better Experience" in `caption` at 15sp, centred, two lines, y 806 and y 828.
- Behaviour (visual only): fade-in of hero 400 ms, then the title and subtitle slide up 12 dp and fade in over 350 ms. Page transition to page 2 is a horizontal slide 300 ms.

### 5.2 Onboarding page 2 (not in references, same system)

- Background and waves as page 1.
- Hero: vector magnifier (lens 150 dp diameter, ring 12 dp stroke gradient orange) over three stacked file cards (each 120 × 150, radius 16, white, shadow), placed at y 220.
- Title "Find anything fast": `title1`, centred, y 470.
- Body "Search names, types and dates across every folder and drive." `rowMeta` at 15sp, centred, two lines, max width 280, y 512.
- Dots: page 2 active.
- Top right: "Skip" `link` `text.secondary`, at y 56, right edge at 388.
- Bottom: a text button "Next" in `link` accent, right-aligned at x 388, y 840. Swipe left also moves to page 3.

### 5.3 Onboarding page 3 (not in references)

- Hero: vector padlock (96 dp) on a folder (180 × 130), accent gradient, placed at y 220.
- Title "Keep private files safe" (`title1`, two lines allowed, centred, y 470).
- Body "Lock sensitive files in Safe Folder, protected by your fingerprint or device lock." (`rowMeta`, centred, y 540).
- Primary button "Continue" at y 672, width 340, centred.
- Dots: page 3 active.
- "Skip" link top right.

### 5.4 Allow Access (reference 4, right)

- Background `bg.app` with the same soft wave at the top right (white at 60%).
- Top bar: round back button (44) at x 24, y 56. Chevron-left 22 dp.
- Hero group: centred, top at y 176, width 200, height 200.
  - Back folder: grey (`#D7D7DE` to `#C7C7CF`), 176 × 130, behind.
  - Front sheet: white card 150 × 116 at x 40 (within hero), radius 18, with shadow.
  - Shield: black outline shield 56 × 66 with a white keyhole, centred on the front sheet, fill white inside a 96 × 96 rounded square (radius 26) with shadow.
  - Check badge: orange circle 36 dp at the bottom-right of the shield (offset x +40, y +24 from the shield centre), white check 16 dp.
- Title "Allow Access": `title1`, centred, top at y 452.
- Body: "To manage your files, allow File Manager to access your storage." `rowMeta` 15sp, centred, max width 300, two lines, top at y 494. Colour `text.secondary`.
- Permission card: x 24, y 548, width 364, height 216, radius 20, fill `bg.card`, shadow `shadow.card`.
  - Row 1 (y 548–620): folder-outline icon, "Storage Access" `rowTitleStrong`, "Manage files and folders" `rowMeta`, toggle on.
  - Divider at y 620, inset 56.
  - Row 2 (y 620–692): image-frame icon, "Photos & Media", "View your media files", toggle on.
  - Divider at y 692.
  - Row 3 (y 692–764): bell icon, "Notifications", "Get important alerts", toggle on.
- Primary button "Allow": x 24, y 796, width 364, height 56, gradient fill, radius 28. Reference shows it wider than the card edge alignment: keep 364.
- "Not Now": text button centred, y 868, colour `text.secondary`, `rowTitle` 17sp Medium.
- States:
  - Toggle off: rows show the subtitle unchanged; under the row a `caption` line appears in `text.secondary`: "Turn on in Settings to manage files."
  - Denied: toggle returns to off.
- Behaviour (visual): tapping Allow shows the system permission dialog; the screen does not animate beyond the system dialog.

### 5.5 Home (reference 2, left)

- Status bar: system.
- Large title "File Manager": `largeTitle`, x 24, top y 60 (text box top), baseline y 98.
- Top-right round buttons: search (44, centre x 332, y 74) and more (44, centre x 376, y 74). Icons 22 dp. Buttons 12 dp apart.
- Home search pill: x 24, y 130, width 364, height 44, radius 22, fill `bg.field`. Magnifier 20 dp at x 40, placeholder "Search files..." in `text.secondary`, x 70, vertically centred.
- Storage card: x 24, y 190, width 364, height 104 (Section 4.4). Values: "72.3 GB" / "/ 128 GB", "56% used", progress 56%.
- Category grid: y 318. Row 1 tiles at y 318, height 84. Row 2 tiles at y 414 (12 gap). Columns at x 24, 114, 204, 294 (82 wide, 8 gap, positions as computed from 82 + 8 = 90 step, starting x 24+… use step 90: x 24, 114, 204, 294). Tile widths 82 means right edge of last tile at 376, leaving 36 dp at right. Reference tiles align to 24 and 388 with width ~88; so use tile width 88, step 92 (4×88 + 3×... 4*88=352 + 3*4=12 → 364): x 24, 116, 208, 300 with width 88 and gap 4. Final: category tiles are 88 × 84, gap 4 horizontally, 12 vertically. (This overrides Section 3 and 4.5 width 82.)
- Section "Collections": header at y 532 (sectionHeader), "See all" link at right, y 540.
- Collection cards: y 576, height 80, two cards x 24 (width 176) and x 212 (width 176), gap 12.
- Section "Storage Locations": header at y 688.
- Storage card list: x 24, y 728, width 364, height 124 (two rows of 62, separator at 62). Rows:
  - Internal Storage: phone icon 24 at x 40, name `rowTitleStrong` at x 84 (y 740), meta "72.3 GB / 128 GB" `rowMeta` at y 764, chevron right.
  - SD Card: SD glyph (black), name "SD Card", meta "12.6 GB / 64 GB".
- Tab bar: floating, y 829 top (915 bottom minus 64 content minus 12 nav inset minus about 10). Home active.
- Bottom margin: last content element ends at 852; the tab bar starts at 829 so the list scrolls under it with 16 dp blur.
- Scroll: content scrolls beneath the tab bar with a fade mask of 24 dp.

### 5.6 Recent (reference 1, left)

- Large title "Recent Files": `largeTitle`, x 24, top y 60.
- Top-right: search (44) and more (44) buttons aligned with title.
- Filter chips: y 136 (top), height 36. Chips: "All" (selected, accent fill, white label), "Images", "Videos", "Documents", "Audio", "Downloads" (cropped at right). Chip x positions: All at 24 (width 88), Images at 122, Videos at 224, Documents at 319 (cropped at the edge: "Documents" chip width 116 ends at 435; screen cuts at 412). Use dynamic widths from text and 10 dp gap.
- Section "Today": header at y 196 (sectionHeader), "See all" link at right.
- Today card: x 24, y 232, width 364, height 216 (three rows of 72).
  - Row 1: thumbnail photo "IMG_20251205_094112.jpg" meta "2.4 MB • 9:41 AM". Photo: a mountain lake landscape from the reference (licensed sample).
  - Row 2: video thumb (red square with white play) "VID_20251205_093502.mp4" meta "12.8 MB • 9:35 AM".
  - Row 3: document icon (blue) "Notes.docx" meta "432 KB • 8:20 AM".
  - Kebab 44 × 44 touch targets on each row.
- Section "Yesterday": header at y 472, "See all".
- Yesterday card: x 24, y 508, height 216.
  - Row 1: sunset screenshot thumb "Screenshot_20251204_210124.png" meta "1.6 MB • Dec 4".
  - Row 2: PDF icon (orange) "Study Material.pdf" meta "3.2 MB • Dec 4".
  - Row 3: purple audio icon "Song.mp3" meta "5.7 MB • Dec 4".
- Quick Access card: x 24, y 748, width 364, height 124, radius 20, `bg.card`.
  - Title "Quick Access" `sectionHeader` 17sp? Reference shows ~20sp semibold: use `sectionHeader`-small 20sp SemiBold, at x 40, top 760.
  - Four tiles, y 796, height 60 each: width 76, gap 12, starting x 40: Favorites (star), Safe Folder (padlock), Trash (trash), Manage (grid). Labels `caption` 12sp below icons (icon 22 dp at tile top 10, label at tile top 38).
  - Tile fill `bg.field` at 60%? In reference the tiles are white with soft shadow on the white card: fill `bg.app` (#F2F2F7) at 100%, radius 14.
- Tab bar: Recent active.
- Note: the Quick Access card is the last element before the tab bar; scrolling reveals it on small screens.

### 5.7 Search (reference 1, right)

- Search field: x 24, y 56, width 288, height 56, radius 28 (Section 4.2). Cancel at x 332 to 388, vertical centre y 84.
- Section "Search by Type": header at y 136 (sectionHeader, x 24).
- Type tiles: y 172, height 96, width 82, gap 12, starting at x 24 (x 24, 118, 212, 306; last tile ends at 388). Radius 16, fill `bg.card`, shadow `shadow.card`.
  - Icon 32 dp at top 20 (centred).
  - Label `cardTitle` at top 66, centred.
  - Icons: Images green (#2DBE60), Videos blue (#2F7BF6), Documents orange (#FF9500), Audio purple (#7B5CFA).
- Section "Search History": header at y 294, "Clear" link at right, accent.
- History card: x 24, y 330, width 364, height 224 (four rows of 56).
  - Row: clock-with-arrow icon 24 dp at x 40, term `rowTitle` at x 80, chevron-right at right 14 dp.
  - Terms: "Screenshot", "Study Material", "IMG_2025", "Download".
  - Separator inset 80.
- Section "Advanced Search": header at y 578 (sectionHeader, weight Bold in reference → use Bold 700 here).
- Dropdown chips: y 616, height 40, chips "Date ⌄" at x 24, "Size ⌄" at x 130, "Type ⌄" at x 240. Chip style: `bg.field`, label `chip`, chevron-down 12 dp.
- Filter card: x 24, y 668, width 364, height 168 (three rows of 56).
  - Row From: calendar icon (24) at x 40, label "From" `rowTitle` at x 80, value "Select Date" `rowMeta` right-aligned before chevron.
  - Row To: same, "To".
  - Row Size: stack icon, "Size", value "Any Size".
  - Separators inset 80.
- Primary button "Search": x 24, y 856, width 364, height 56, gradient, magnifier icon 20 dp white, label "Search". This is near the bottom; on smaller screens the content scrolls.
- States: field focused shows keyboard; typing shows results (5.7.1).

#### 5.7.1 Search results
- Replaces the lower content from y 136 downward.
- Header line: "128 results" `rowMeta` at x 24, y 136. Filter summary chip at right if active.
- List card with rows as Section 4.8, name with matched substring in accent SemiBold.
- Path line under name in `rowMeta` instead of the date.
- Empty: illustration (magnifier with question mark, 120 dp) centred at y 300, title "No matches" `title1`, body "Try a different name or remove a filter." `rowMeta`.

### 5.8 Files tab (roots)

- Large title "Files".
- Card "Storage" with rows 64: Internal Storage, SD Card (when mounted), each cloud provider the system lists. Trailing free space `rowMeta` and chevron.
- "Add location" row with plus icon in accent.
- Tab bar: Files active.

### 5.9 Internal Storage folder browser (reference 2, right)

- Top bar variant B: back round button at x 24, y 56 (44 × 44). Title "Internal Storage" `titleCentered` centred at y 78. Right: search (44) and more (44) at x 332 and 376 (centres y 78).
- Toolbar row: y 124, height 40.
  - Sort chip "Name ⌄" at x 24, width 96 (Section 4.13).
  - Segmented toggle at right: x 308 to 388, width 80, y 124.
- Divider? Reference shows no divider; the folder list starts directly.
- Folder list: no card; rows are on the screen background? In reference 2 right, folder rows sit on a white-ish `bg.app` with separators; the list rows have no card stroke. Specify: list container fill `bg.app`, rows height 76, folder icon 56 × 52 at x 24, name `rowTitleStrong` at x 96, metadata `rowMeta` below, chevron-right 14 at x 388 minus. Separator at x 96 to 388, 0.5 dp.
- Rows (y start 180, each 76):
  1. Android — "12 items • Dec 1, 2025"
  2. DCIM — "8 items • Nov 29, 2025"
  3. Download — "24 items • Dec 3, 2025"
  4. Movies — "6 items • Nov 28, 2025"
  5. Music — "10 items • Nov 27, 2025"
  6. Pictures — "32 items • Dec 2, 2025"
  7. Documents — "14 items • Nov 25, 2025"
  8. Other — "7 items • Nov 24, 2025"
- Bottom action bar: floating at y 812 (bar 364 × 64), items: New Folder (folder-plus), Paste (paste, disabled grey when clipboard empty), Sort (sort icon), More (three dots). Labels `caption`.
- Visual difference from reference: the reference shows the bar overlapping the last row; keep that overlap by letting rows scroll under the bar.

Grid mode (when toggled):
- Three columns, tiles 112 wide, folder icon 56 at tile top 20, name `rowMeta` 13sp `text.primary` below at top 84, max 2 lines centred, row gap 16.

### 5.10 Selection mode (reference 3, left)

- Selection top bar variant C: close button x 24 y 56; "3 Selected" centred y 78; trash (x 332) and more (x 376).
- Chips row at y 124: "All" (selected), "Images", "Videos", "Documents", "Au…" cropped at right edge (x 580 in reference → cropped). Chip height 36 at y 124. (Chips row sits at y 124 with 36 height.)
- Breadcrumb row: y 176, home glyph at x 24, chevron, "Internal Storage", chevron, "Download" (current, SemiBold).
- Item cards: each row is its own card: x 24, width 364, height 76, radius 18, fill `bg.card` (unselected) or `bg.selectedRow` (selected), spacing 12 between cards starting y 212.
  - Card 1 "IMG_20251205_094112.jpg" meta "2.4 MB • Dec 5, 9:41 AM" — selected.
  - Card 2 "VID_20251205_093502.mp4" meta "12.8 MB • Dec 5, 9:35 AM" — selected.
  - Card 3 "Notes.docx" meta "432 KB • Dec 5, 8:20 AM" — unselected.
  - Card 4 "Screenshot_20251204_210124.png" meta "1.6 MB • Dec 4, 9:10 PM" — selected.
  - Card 5 "Study Material.pdf" meta "3.2 MB • Dec 4, 7:45 PM" — unselected.
  - Card 6 "Song.mp3" meta "5.7 MB • Dec 4, 5:30 PM" — unselected.
  - Thumbnail 56 at card x 16; name at x 88; check at right (x 318–342, 24 dp, 16 from right).
- Bottom action bar: y 812, Share, Move, Delete (destructive label), More.
- Selected card border: none; tint only.
- Behaviour: selection check transition per 4.10.

#### 5.10.1 More Options sheet (reference 3, right)
- Scrim `scrim` at 40%, screen behind shows the selection screen dimmed.
- Sheet: top at y 396, to bottom, radius 24 top, fill `bg.app`.
- Handle at y 404 (36 × 5 centred at x 206).
- Title "More Options" `sectionHeader`, x 24, y 432.
- Card: x 24, y 476, width 364, height 560 total? Ten rows: 10 × 52 = 520 with 1 divider each. Card height 520, from y 476 to 996 → beyond 915. Reference shows rows visible to y ~1030px cut by cancel; the sheet is partially cut. So the card is scrollable inside the sheet. Specify: sheet height 480 dp (top y 396 to 876?), card rows 52 each, card scrolls with height visible 360.
  Correction: sheet occupies y 396–915 (height 519). Title at y 432; card from y 476 to y 800 (visible area, scrolls internally); Cancel button at y 816, height 56, width 364, secondary style.
- Rows (52 each) with icon 24 at x 40, label `rowTitle` at x 80:
  1. Open — open-in-new
  2. Share — share
  3. Move to — folder with arrow
  4. Copy to — copy
  5. Rename — pencil
  6. Compress — archive box
  7. Details — info circle
  8. Set as Wallpaper — image-frame
  9. Add to Favorites — star outline
  10. Properties — gear
- Separators inset 80, 0.5 dp.
- Cancel: secondary button.
- States: Set as Wallpaper hidden for non-images (visual: row removed); Open disabled for multi-select (row shown with `text.tertiary`).

### 5.11 File Details (reference 5, left)

- Top bar: back round button at x 24, y 56. Right: share (44, centre x 332) and more (44, centre x 376) at y 78. Transparent background.
- Preview card: x 24, y 132, width 364, height 360, radius 24, clipped image, shadow `shadow.card`.
  - Image: the mountain lake photo, `object-fit: cover`.
  - Page counter pill: top-right inside the card, 12 dp from top and right, width 44, height 26, radius 13, fill `pill.dark`, label "1 / 1" `counter`, white.
- File summary card: x 24, y 508, width 364, height 84, radius 20, fill `bg.card`.
  - JPEG badge 52 × 52 at x 40, y 524 (violet, white landscape glyph).
  - Name "IMG_20251202_094112.jpg" `rowTitleStrong` at x 108, y 530.
  - Meta "4.8 MB • JPEG Image" `rowMeta` at x 108, y 556.
- Details card: x 24, y 608, width 364, height 232 (four rows of 58).
  - Location: icon play-frame at x 40 (in reference icon looks like video play frame; use folder icon instead? keep reference icon: play-frame), label "Location" `rowTitle`, value "Internal Storage / Pictures" `rowMeta` under label, chevron-right.
  - Modified: calendar icon, "Modified", "Dec 2, 2025 • 9:41 AM", chevron.
  - Dimensions: corner-bracket icon, "Dimensions", "4032 × 3024", chevron.
  - Size: box icon, "Size", "4.8 MB", chevron.
  - Separators inset 80.
  - Label column at x 80 (icons at 40).
- Bottom action bar: y 812 (floating), Open (open-in-new), Share, Delete (destructive), More.

### 5.12 Storage (reference 5, right; title per decision D5)

- Top bar variant B: back at x 24, title "Storage" centred (reference reads "File Details"; decision D5 applies), more round button at x 376.
- Donut block: y 120.
  - Donut 200 dp diameter, stroke 16, track `bg.field`, arc accent 72%, starts at 12 o'clock.
  - Centre: "72%" in `storageNumber` at 34sp Bold (larger), "Used" `rowMeta` below.
  - Donut centre at x 130, y 220.
  - Right block at x 252 (from left), top y 180: "Internal Storage" `rowTitleStrong` 17sp, "72.3 GB / 128 GB" `storageUnit` 15sp, progress bar (4 dp, width 120, 72% filled) at y 240.
  - Note: reference donut is ~190 dp wide at left; use 196 dp diameter.
- Manage Storage row: x 24, y 372, width 364, height 56, radius 20, fill `bg.card`; label "Manage Storage" `rowTitle` at x 40; chevron right.
- Section "File Properties": `sectionHeaderSmall`-style 17sp SemiBold? Reference shows ~20sp semibold grey; use `sectionHeader` 20sp regular `text.secondary`. Position y 452, x 24.
- Properties card: x 24, y 484, width 364, height 336 (six rows of 56).
  - Rows: Total Files 2,843; Folders 412; Images 1,245; Videos 278; Audio 193; Documents 402. Icons: document-page, folder, image-frame, play-frame, note, document. Label `rowTitle` at x 80, value `rowTitle` right-aligned at x 348.
  - Separators inset 80.
- Clean Up Space card: x 24, y 836, width 364, height 84, radius 20, fill `bg.card`.
  - Broom illustration 48 × 48 at x 40 (vector: orange-gradient broom with dark handle).
  - "Clean Up Space" `sectionHeaderSmall` 17sp SemiBold at x 100, y 848.
  - "Free up space by removing junk files." `rowMeta` at x 100, two lines.
  - Chevron-right at right.
- Note: reference order is Manage Storage, File Properties, Clean Up Space. Keep.

### 5.13 Create Folder (reference 6, left)

- Form bar variant D: back at x 24, y 56; title "Create Folder" centred at y 78; "Done" right at x 348–388, colour accent (or text.tertiary disabled).
- Hero folder: vector folder 150 × 130 centred at x 131 (centre 206), top y 176. Same geometry as splash folder, scaled to 0.68.
- Ground shadow ellipse under the folder: 180 × 16 at y 306, accent at 12%.
- Name field: x 24, y 332, width 364, height 52, radius 20, `bg.card`, shadow `shadow.card`.
  - Text "New Folder" `rowTitle` at x 40, vertically centred, with a 2 × 22 accent cursor immediately after the last letter (cursor blinks 500 ms).
  - Clear button (22 dp circle, `text.tertiary` 80%, white X) at x 352.
- Section "Location": `sectionHeaderSmall` (17 regular, text.secondary), x 24, y 404.
- Location card: x 24, y 432, width 364, height 64, radius 20, `bg.card`.
  - Home glyph 24 at x 40, label "Internal Storage" `rowTitle` at x 80, value "72.3 GB / 128 GB" `rowMeta` under it, chevron-right at right.
- Keyboard area: system keyboard from y 555 to 915 (height ~360 on a 915 dp screen). The suggestion strip above the keyboard shows system suggestions; the app does not draw it.
- Behaviour: field focused on open; keyboard shown; Done enabled when name is valid; validation error appears under the field as `caption` in `destructive`, 6 dp below the field, and pushes the Location section down by 18 dp with a 200 ms animation.

### 5.14 Move to (reference 6, right)

- Top bar variant B: back at x 24, y 56; title "Move to" centred; search button at x 332? Reference shows search at right (x 376). Use search at x 376.
- Source card: x 24, y 116, width 364, height 84, radius 20, `bg.card`, shadow.
  - Thumbnail 56 × 56 at x 40, y 130 (mountain photo, radius 14).
  - "IMG_20251205_094112.jpg" `rowTitleStrong` at x 108, y 136.
  - "2.4 MB" `rowMeta` at x 108, y 162.
  - Chevron-right at x 364.
- Section "Choose Destination": `sectionHeaderSmall` 17sp regular, x 24, y 228.
- Destination rows (each its own card, x 24, width 364, height 72, radius 18, gap 10):
  - Y positions: 256 (Internal Storage, selected), 338, 420, 502, 584, 666.
  - Row content: icon 28 dp at x 40 (device/drive, SD card, folder, download arrow, play-frame, note), name `rowTitleStrong` at x 88, meta `rowMeta` at x 88 under it, radio at right (24 dp at x 340; unselected radio stroke `text.tertiary`).
  - Selected row: fill `bg.selectedRow`, icon orange (drive icon in #FF9500), radio filled accent with white check.
  - Rows: Internal Storage "72.3 GB / 128 GB"; SD Card "12.6 GB / 64 GB"; Documents "3.2 GB"; Download "8.1 GB"; Movies "6.4 GB"; Music "4.8 GB".
  - Note: rows use 72 height with 10 gap, so the list ends at y 738.
- Move button: x 24, y 758, width 364, height 56, gradient, label "Move" (copy mode: "Copy"). Hmm reference Move at ~y 790 after list; list end 738 + 16 = 754 → button at 754.
- Cancel: text button centred at y 828, `rowTitle`, `text.primary` (reference shows Cancel in dark text).
- Behaviour: selecting a row changes the radio with 180 ms transition; Move enables.

### 5.15 Favorites

- Large title "Favorites" with back button (variant B? use A with back in top-left above title: back round button at x 24 y 56, title below at y 108).
- Chips: All, Images, Videos, Documents, Folders.
- List card rows as Recent; trailing filled star in accent (tap removes).
- Empty state: star illustration (vector, 160), "No favorites yet", body "Tap More on a file and choose Add to Favorites."

### 5.16 Trash

- Large title "Trash" with back button; right text button "Empty" in `destructive`.
- Summary card: x 24, y 140, width 364, height 64, radius 20: "24 items • 1.2 GB" `rowTitleStrong`; "Items are kept for 30 days." `rowMeta`.
- List rows as Recent with meta line 2: "Deleted Dec 3 • from Download" and a days chip at right: "27 days left", chip style small (height 24, radius 12, `bg.field`, `caption`).
- Bottom action bar when selecting: Restore, Delete (destructive), Empty.
- Empty state: trash illustration (vector), "Trash is empty", body "Deleted files are kept here for 30 days so you can restore them."

### 5.17 Safe Folder lock

- Top bar: back round button; title "Safe Folder" centred.
- Hero: vector padlock 120 dp over a folder 180 × 130, centred at y 200.
- Title "Safe Folder" `title1` at y 360.
- Body "Unlock to view your private files." `rowMeta`, y 404.
- Primary button "Unlock" at y 452, width 240, centred, with fingerprint glyph 20 dp.
- Caption under button: "Protected by your fingerprint or device lock." `caption` at y 524.
- Visual only: unlock triggers the system authentication sheet; the screen shows a 300 ms fade when it opens unlocked.

### 5.18 Me

- Large title "Me".
- Storage summary card (same as Home storage card, height 104) at y 130.
- Tools card (rows 64): Safe Folder (padlock), Trash (trash, count badge "24"), Favorites (star), Duplicates ("Find identical files"), Large Files ("Files over 100 MB"), Clean Up ("Free up space"). Labels `rowTitle`, subtitles `rowMeta`.
- Settings card (rows 64): Settings (gear), Help (question), Rate App (star outline), Share App (share), About (info).
- Footer "Files stay on this device." `caption`, centred.
- Tab bar: Me active.

### 5.19 Settings

- Top bar variant B "Settings".
- App header card: x 24, y 120, width 364, height 96, radius 20. App icon 64 dp at x 40 (orange folder on white rounded square, radius 16, shadow). Name "File Manager" `sectionHeader` 20sp at x 120, version "Version 1.0.0" `rowMeta` below.
- Section headers `sectionHeaderSmall` (17 regular, text.secondary), 24 above each card, 12 below.
- Cards: rows 56, leading icon 24 at x 40, label `rowTitle` at x 80, value at right in `text.secondary` with chevron.
- Sections and rows exactly as listed in the functional spec (Appearance, Browsing, Safety, Operations, Storage, General, About). Toggles where specified.
- Reset Settings: secondary full-width button at the bottom with reset icon, label "Reset Settings".

### 5.20 About

- Top bar B "About".
- App icon 96 dp centred at y 130 (orange folder on white, radius 22).
- Name "File Manager" `largeTitle`-ish 28sp Bold centred, y 246.
- Tagline "Smarter File Management for a Better Experience" `rowMeta` 15sp centred, y 280, two lines.
- Info card rows: Version, Build number, Developer "Salim Bin Yousuf", Copyright "© {year} Salim Bin Yousuf. All rights reserved." Each row 52.
- Links card: Privacy Policy, Terms of Use, Open Source Licenses, Help & Feedback (chevron).
- Footer text "Your files stay on this device." `caption` centred.

---

## 6. Additional UI States and Illustrations

### 6.1 Loading
- Lists show the skeleton (4.24) for the first 300 ms or until data arrives, whichever is longer, to avoid flicker.
- Storage donut shows a grey ring pulse when the value is loading.

### 6.2 Empty states
- Folder empty: folder illustration, "This folder is empty", body "Add files here or create a new folder.", secondary button "New Folder".
- Recent empty: clock over folder illustration, "Nothing opened yet", body "Files you open or change appear here."
- Favorites empty: star illustration, title and body in section 5.15.
- Trash empty: trash illustration, title and body in section 5.16.
- Search no results: magnifier with question mark, "No matches".

### 6.3 Errors
- Inline error text: `caption` in `destructive`, below the related field.
- Full-screen error: illustration (folder with exclamation), title "Can't open this folder", body "Check that the storage is connected and try again.", secondary button "Try again".
- Snackbar errors: dark snackbar with a red leading dot 6 dp.

### 6.4 Illustration set (vector, no raster, no AI-style renders)
Each drawn as vector paths with a 2-tone gradient and soft shadow, consistent with the splash folder:
- `folder.hero` (used on splash and Create Folder).
- `shield.allow` (Allow Access): folder grey back, white sheet, black shield with keyhole, orange check badge.
- `magnifier.onboard` (page 2).
- `padlock.onboard` (page 3 and Safe Folder lock).
- `empty.folder`, `empty.recent`, `empty.star`, `empty.trash`, `empty.search`, `error.folder`: 160 dp, single accent colour with grey support.
- `broom.cleanup` (48 dp).
- `app.icon`: orange folder on white rounded square (64, 96, and launcher sizes).

### 6.5 Photos used in the design
- The reference thumbnails (mountain lake, sunset screenshot) are sample images. Replace with licensed or user content in production. Size and crop rules are fixed (`cover`, 14 dp radius).

---

## 7. Motion

| Interaction | Motion |
|---|---|
| Screen push | Horizontal slide 300 ms, ease-out, with 0.3 parallax on the outgoing screen |
| Modal sheet open | Spring from bottom, 350 ms, damping 0.85 |
| Sheet dismiss | 250 ms ease-in |
| Scrim | Fade 200 ms |
| Button press | Scale 0.98 over 120 ms, release 160 ms |
| Card press | Scale 0.985 over 120 ms |
| Chip select | Fill cross-fade 200 ms |
| Toggle | Knob slide and track colour 200 ms |
| Selection check | Scale 0.6 → 1.0, spring 180 ms |
| Tab switch | Icon scale 1.0 → 1.08 → 1.0 over 220 ms; label colour cross-fade 200 ms |
| Segmented toggle | Fill slide 200 ms |
| Snackbar | Slide up 16 dp + fade in 200 ms; exit fade 150 ms |
| Splash | Hero fade 400 ms; text rises 12 dp and fades 350 ms |
| Skeleton shimmer | 1.2 s loop |
| Reduce Motion (system) | Replace slides and springs with 150 ms fades; keep colour changes |

---

## 8. Dark Theme

- All screens have a dark variant using the dark token table (2.2).
- Donut track and card fills follow `bg.field` and `bg.card`.
- Selected row tint becomes `bg.selectedRow` (dark).
- Folder, type, and gradient colours are unchanged.
- Shadows are replaced with 0.5 dp `divider` strokes.
- Splash and onboarding waves use `#1C1C1E` at 60% instead of white.

---

## 9. Accessibility (visual)

- Text sizes scale to 200% system font. Layouts reflow: rows grow, grids drop to fewer columns, horizontal chips wrap to a vertical list when text exceeds 1.5×.
- Contrast: all body text meets WCAG AA on `bg.card` and `bg.app`. `text.secondary` #8A8A93 on white is 3.5:1 and is used only for metadata with an accompanying primary value; for standalone helper text, use `#6E6E78` (5.0:1). `text.tertiary` is for non-essential strokes and placeholders only.
- Touch targets: minimum 44 × 44 visible or invisible.
- Colour is never the only indicator: selection has a check; active tab has label and icon; toggles have position.
- Icon-only buttons have content descriptions (for example "Search", "More options", "Back", "Close", "Share", "Delete").
- Focus rings: 2 dp accent outline offset 2 dp for keyboard navigation.

---

## 10. Assets and Export

- Icon set: SVG, 24 dp grid, 1.6 dp stroke, converted to Android vector drawables. Names follow Section 2.5.
- Illustrations: SVG source, exported to vector drawables; no raster PNG for illustrations.
- Photos: real images, exported at 2× and 3× for thumbnails, 56 dp at 3× = 168 px.
- Fonts: Inter Regular, Medium, SemiBold, Bold; OFL licence file included.
- Colours: exported as Compose `Color` constants and a `ColorScheme` mapping (light and dark).

---

## 11. Component Inventory (for implementation)

`TopBarLarge`, `TopBarCentered`, `SelectionBar`, `FormBar`, `RoundIconButton`, `SearchFieldPill`, `SearchFieldFull`, `NameField`, `FilterChip`, `DropdownChip`, `StorageCard`, `StorageDonut`, `CategoryTile`, `CollectionCard`, `SectionHeader`, `ListCard`, `FileRow`, `FolderRow`, `SelectableCard`, `SelectionCheck`, `Thumbnail`, `FileIcon`, `FolderIcon`, `Breadcrumb`, `SegmentedToggle`, `SortChip`, `Toggle`, `PrimaryButton`, `SecondaryButton`, `TextButton`, `BottomTabBar`, `BottomActionBar`, `BottomSheet`, `DragHandle`, `ConfirmDialog`, `Snackbar`, `DropdownMenu`, `LinearProgress`, `CircularProgress`, `EmptyState`, `SkeletonRow`, `PermissionRow`, `SettingsRow`, `SettingsCard`, `Badge`, `PageCounterPill`, `DestinationRow`, `SourceCard`, `TypeTile`, `HistoryRow`, `OnboardingDots`, `Illustration*`.

Every component has previews for light, dark, 200% text, and RTL.

---

## 12. Verification: Making It Pixel Perfect

1. Export the six reference images to the same 412 × 915 dp frame (using the 0.742 scale noted in Section 0 as the starting point).
2. For each screen, create an overlay: the reference at 50% opacity over the running app screenshot, taken on a Pixel 8 emulator at 412 × 915 dp, density 2.625, font scale 1.0.
3. Measure each element against its reference position with the overlay tool. Allowed tolerance: 2 dp for positions and sizes, 1 sp for text, 2% for colour per channel.
4. Fix deviations in the component token first. A fix to a token updates every screen that uses it.
5. Re-run the overlay for every screen after each change.
6. Screens pass when the overlay diff image shows no structure larger than 2 dp.
7. Dark theme, 200% text, and RTL each get their own overlay pass against the light reference where applicable.
8. Record each pass in the screenshot log: screen, device, density, font scale, diff score, reviewer.

Known reference inconsistencies, resolved in this spec:
- Tab label "Recents" (reference 2) and "Recent" (reference 1): use "Recent" (D3).
- "File Details" title on the storage screen (reference 5 right): use "Storage" (D5).
- Donut size varies between references: use 88 dp on Home and 196 dp on Storage.
- Category tile width: use 88 with 4 dp gap (Section 5.5).
- Reference 4 Allow button extends past the card edge; use the 364 dp content width for alignment.

---

## 13. Acceptance Checklist

- [ ] Splash matches reference 4 (left) within tolerance, vector hero only.
- [ ] Allow Access matches reference 4 (right), three toggle rows and buttons aligned.
- [ ] Home matches reference 2 (left): title, search pill, storage card, categories, collections, storage locations, tab bar.
- [ ] Recent matches reference 1 (left): chips, Today and Yesterday cards, Quick Access, tab bar.
- [ ] Search matches reference 1 (right): field with Cancel, type tiles, history, advanced filters, primary Search button.
- [ ] Internal Storage matches reference 2 (right): title, sort chip, view toggle, folder rows, bottom action bar.
- [ ] Selection matches reference 3 (left): title, chips, breadcrumb, selected tints, bottom action bar.
- [ ] More Options matches reference 3 (right): scrim, handle, title, ten rows, cancel.
- [ ] File Details matches reference 5 (left): preview, counter pill, summary, details, action bar.
- [ ] Storage matches reference 5 (right): donut, manage row, properties, clean up card.
- [ ] Create Folder matches reference 6 (left): title, Done, folder hero, name field, location card, keyboard area.
- [ ] Move to matches reference 6 (right): source card, destinations with selected state, Move, Cancel.
- [ ] Onboarding pages 2 and 3, empty states, loading, errors, Trash, Safe Folder, Favorites, Me, Settings, About match this document.
- [ ] Dark theme and 200% text pass.
- [ ] Overlay verification passes for all screens within tolerance.

---

## 14. Limits

- Positions were measured from the supplied images. Without the original design file, expect small differences until the overlay check in Section 12 is complete.
- The references use iOS conventions (status bar, keyboard, large titles, floating bars). Android system controls (keyboard, permission dialogs, navigation inset) keep their platform appearance; the surrounding layout stays identical.
- Photos in the references are sample content; they must be replaced with licensed images in production.
- Blur effects depend on device support; the solid fallback in Section 2.6 is used otherwise.

