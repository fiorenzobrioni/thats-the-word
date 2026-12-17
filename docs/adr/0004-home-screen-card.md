# ADR 0004: The home-screen card (Phase 7b)

- Status: accepted (the owner asked for the card in 1.0, PLANNING §15, Open 15)
- Date: 2026-11-13
- Amended: 16 Dec 2026 (owner: the card's settings made the family's; decisions 1, 3, 6, 8 and 9,
  PLANNING §15, 16 Dec 2026); 17 Dec 2026 (owner: the found tiles' light tone and the clay card
  by default; decisions 1 and 3, PLANNING §15, 17 Dec 2026)

## Context

The owner wants a home-screen card in 1.0 (PLANNING §15, Open 15): today's word in each language
and the streak, on the family's card. Every sister has its cards; their widget modules (Passo's
ADR 0005, from Chiaro's; Tempo's and Tetto's ADR 0003) are the family's working answer to the
card itself (its corner, insets, grounds, colours, opacity and ink rule), to the arithmetic of what
fits measured in the launcher's face, to the settings page with the real card, and to a refresh
that keeps the process awake for exactly the redraw it asked for. What the game adds is the day in
three languages, drawn as its own tiles.

## Decisions

1. **The family's card, carried over** (PLANNING §7.8). The launcher's own corner
   (`system_app_widget_background_radius`), the insets (14 dp; 6 dp top and bottom on a row; 8 dp
   on one cell), the four grounds (light, dark, as the phone, one of seven colours), the opacity and
   the ink rule (`widgetInk`: the card is its own ground from half opacity, the wallpaper's hint
   below it), every ink resolved against the ground the card really has; the measuring in the
   launcher's face (`textEm`, a 6% margin); the guarded load that never leaves Glance's spinner on
   screen; `WidgetRefresh`'s revision, so a live session reloads; the receiver's cleanup that never
   finishes a pending result twice. The seven colours are the family's, hex for hex, in the design
   system's `WidgetPalette.kt`: blue `#0F3B6B`, azure `#0F5580`, green `#17572E`,
   teal `#0F5B5B`, plum `#4A2C63`, clay `#7A3320` (the default since 17 Dec 2026, blue's before), ochre `#5C4A0E` (the seventh since 16 Dec 2026,
   the family's since 15 Nov), each a dark ground under white ink.

2. **One card, «Today's word»** (amended 16 Dec 2026: and a second, decision 10). Not the family's pair: the game has one thing to say on a home
   screen, how today stands in each language. Its forms are pure Kotlin (`CardFit`, `:core:domain`),
   pinned by tests at the family's reference grants (one cell 85 dp; rows 85, 189, 293; two,
   three, four cells 159, 250, 340): tall, a row, one cell (PLANNING §7.8).

3. **The day drawn as the start page draws it**, in tiles without letters, painted as a bitmap
   at the size shown (`TilesPainter`): rounded corners in the game's proportion, a circle and an
   outline are the drawings boxes cannot build, and a see-through card has no ground of its own
   to fake them with. The feedback's colours stay the game's own on every ground. Because the
   right place's ink blue is as dark as the card's colours (1.05:1 from the blue), a word found's
   tiles on a dark ground are filled with the right place's light tone, `#9DB0EA`
   (`FeedbackColors.RightPlaceRim`, the game's own), with no rim: the ink blue is there to carry a
   white letter, and the card's tiles carry none (amended 17 Dec 2026; a white rim round ink-blue
   tiles before, which on the blue card read as five outlines, near a word waiting's). They stand
   3:1 from each of the seven colours (`ContrastTest`) and from every shade a finish lays under
   them (`WidgetFinishTest`); on a light ground they keep the ink blue. A word under way leads with
   the elsewhere's amber circle, the calendar's glyph for a game begun, so waiting and under way
   differ by shape as well as by their words. Every row says its state in words too, and TalkBack
   reads it as one sentence.

4. **Pushed, never polled** (PLANNING §9). After every game that changes what the card shows
   (`WidgetUpdater`: the games' and the settings' flows, the day computed and compared, so a guess
   that leaves the day as it stood redraws nothing); at midnight, one `AlarmManager.set(RTC)`,
   inexact and non-wakeup, a second past the next local midnight, armed after every render while a
   card is placed and disarmed with the last card; on the exempt broadcasts (time set, zone,
   language, package replaced); when the interface's language changes under a running game. No
   service of the game's, no periodic work, no wake lock of its own; Glance's WorkManager brings
   its own, as in the sisters.

5. **One door into a language's word** (`TodayDoor`, `:core:data`): the launcher's shortcuts, the
   daily reminder and a row of the card open the game with the same extra, and each row's intent
   carries its own data, so three rows are three pending intents.

6. **The settings page** is the family's: the real card, composed by Glance into `RemoteViews` and
   inflated as a launcher does, at the size it has and the reference sizes; what it stands on and
   its opacity, then its finish (decision 8), then its languages (a box each, one at least;
   with fewer the tiles have more room, and where the game language is not among them the first
   leads and its streak is the card's; Open 34, 16 Dec 2026), then what it says (two switches, the
   streak and the date, both on for a new card: off, the part is left out and its room goes to the tiles; on, the
   grant still decides; Open 33, 16 Dec 2026), saved as chosen; at the foot «Reset this card»,
   outlined in the error colour, over «Done», which only closes the page (the family's order since
   16 Dec 2026; «Done» stood first). The seven colours stand in one row from a 384 dp phone, and
   where they do not, in balanced rows, four over three, never one alone (`swatchesPerRow`).
   Settings' «Home screen» row asks the launcher to place one (`HomeScreenCards`, bound by `:widget`), and says how to add it by hand where the launcher
   cannot be asked.

7. **Not backed up**: the looks live in their own file (`widgets`), outside the backup's
   allowlist: a restore renews the cards' ids, and a look kept under an old id would dress nothing,
   or the wrong card.

8. **A finish over the ground** (amendment of 16 Dec 2026, owner: the card's settings made the
   family's). A card's ground can be finished, per card, on any ground: **flat** (the default, and
   every card placed before), **Glow** (a light in the upper-left corner, fuller in colour, over a
   ground that deepens toward the lower right), **Glass** (light from above, a one-dp thread along
   the top edge; along the foot, dark, on a light card) or **Aurora** (two hues washed in from
   opposite corners). The family's rule, carried over whole:

   - **Computed, never a table.** `finishedGround` (`:core:designsystem`, `WidgetFinish.kt`) moves
     the card's colour in OKLCH and brings it back into sRGB by chroma, so one rule serves the seven
     colours, both dresses' surfaces and the wallpaper's colours. Every colour painted keeps the
     card's two inks (the names, the quiet lines) at 4.6:1 or more, computed for the inks of the
     ground at full solidity whatever the card's opacity: a finish is one picture, which the
     opacity only thins. A finish must be seen and told from the others: each moves the card's
     colour by at least 0.06 in OKLab (`WidgetFinishTest`), and on the painted bitmap every finish
     stands 0.03 from the flat card on average, pixel by pixel, and as far from each of the others
     (`GroundPainterTest`). A white or dark card's tints take the dress's own hue, never grey.
   - **Painted** (`GroundPainter`), as the tiles are: a `RemoteViews` takes no gradient built at
     run time. The ground is painted at a quarter of the card's pixels and enlarged by the
     launcher's filtering; the glass's thread, one pixel sharp, at full size, its two ends and a
     sliver of its run stretched between them (the whole strip where a card reads right to left).
     A flat card is painted exactly as before, and so is a card at no opacity.
   - **The tiles do not change**: the feedback's colours stay the game's own, and a word found's
     tiles keep 3:1 from every shade a finish paints. The ink rule (`widgetInk`) does not change: a
     finish never decides an ink.
   - The settings offer it as a group of its own after the ground: four tiles side by side, each
     the card's own ground so finished, the name under it (two over two at a large text size).

9. **A card's settings are carried out by the process, and the card settles as they close**
   (amendment of 16 Dec 2026, the family's). The save and the redraw ran in the settings page's own
   scope, which ends with the page: a choice followed at once by «Done» or back could be saved and
   never redrawn, or not saved at all. They are now the process's work (`SettingsWork`,
   `HomeCards.applyLook`): the saves one at a time in the order asked, each followed by its redraw,
   off the main thread, no save waiting for a redraw. And the card is redrawn once more as the
   player leaves (`onPause`), if the visit changed it, so the home screen shows what the page
   showed last.

10. **A second card, «A word from your notebook»** (amendment of 16 Dec 2026, owner, Open 34,
    PLANNING §7.9). Not the family's pair for its own sake (a words card would repeat the first
    card's three rows): a card that says what no other does, each day one word met in a language
    and what it means in the player's own. The same card, settings page, refresh and alarm as the
    first (`HomeCards` holds both; the alarm goes with the last card of either kind); its own
    receiver, so it is a second entry in the launcher's list. Its word is drawn by the date, in
    turns, among words met before today, never one due for review, whose answer is the review's
    (`NotebookPick`); its parts are measured at the card's width and kept or left out whole
    (`NotebookFit`). Its touches open the notebook on the word, or the language's review
    (`NotebookDoor`).

## Consequences

- The merged manifest holds the services Glance and WorkManager declare (as the sisters'), and
  WorkManager's `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` and
  `RECEIVE_BOOT_COMPLETED`; none is forbidden (PLANNING §10), and there is no `INTERNET`.
- What only a phone can say waits for the owner's (PLANNING §11, Phase 7b's acceptance): the card
  beside the sisters' on a real launcher, its pin dialog, a game redrawing it, midnight with the
  screen off, TalkBack on its rows, the picker's generated preview.
