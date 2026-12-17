# ADR 0007: A game's own hand (a thickness, a page around one thing)

- Status: decisions 1 to 5 accepted by the owner (PLANNING §15, 17 Dec 2026, «The premium pass: a
  thickness, and the start page's order» and «The accent, and the mark's light corner»);
  decisions 6 to 9 too («The warm dress by default», «The win moment, and the small gestures»,
  «The dictionary's face»). Nothing of it waits to be built.
  Adds to ADR 0002, whose decisions stand.
- Date: 2026-12-17

## Context

ADR 0002 gave the game the family's design language for its pages, and a short list of places
where a game departs: capitals, tiles, a keyboard, livelier springs, sound, the feedback's own
colours. Played on a phone, the game was clean and read as one more of the family's pages: the
owner called it flat and anonymous, and asked for a premium game's level with nothing added that
is only noise. A review found four causes, none of them a missing feature:

- every surface is the same flat rounded rectangle on the same ground, the tiles and the keys
  included, so nothing on the page reads as a thing to play with;
- the start page gave ten cards the same weight, each with a filled button;
- the app's own colour, the launcher mark's berry, appears nowhere inside it, and the default
  dress is the cooler of the two;
- a word found is greeted in the type and the size of a setting's line.

The owner also said that this is a game, that others will follow, and that a game may differ from
the family's productivity apps where that makes it more engaging: what is decided here may be the
hand of a small suite of games.

## Decisions

1. **Two layers.** A game's *pages* (settings, progress, the notebook, the guide, your data) keep
   the family's language, unchanged: the dresses, the type, the shapes, the rows, the checks.
   What is *played with* (tiles, keys, and later the moment a game ends) is the game's own, and
   may have what a page never has. The line between the two is the rule: a control that plays is
   a piece; a control that sets something is the family's.
2. **A piece has a thickness.** A tile set down and a key stand on an edge at their foot: one
   flat band of a deeper colour. Not a shadow, not a gradient, no elevation: still the family's
   way of drawing (a flat colour, a shape), given a third dimension. A tile's edge is 7% of its
   side, a key's 3 dp; a mark's edge is its own colour, deeper; a neutral ground's is computed
   from it (`Color.lip()`). What is refused or absent loses the edge and lies in the page, so the
   feedback's third shape, «sunk», is drawn against two that stand. A key's face travels by its
   edge under a finger. Under reduced motion nothing travels, as everywhere.
3. **The edge is never under a letter.** It is drawn at the foot, the face keeps its colour, the
   letter is centred on the face: every ink pinned by `ContrastTest` stays as it was, and the
   right place keeps its rim on a dark page.
4. **A page of a game is ordered around its one thing to do.** The start page has one card with a
   game's button always in sight, today's word, and its stake (the streak) is said there;
   everything else that can be played is one group of rows that open in place, one at a time. A
   way to play is added as a row, never as one more card.
5. **The app's colour is spent inside the app, on very little** (PLANNING §7.12): one step
   deeper than on the launcher (the «mora», `#96297C`), fixed like the feedback's colours, with
   lighter tones of the same hue on a dark page. It marks the one thing to do today, a word
   found, a milestone reached, and nothing else: a page never shows two buttons in it, and none
   once the day's thing is done. The buttons of a page stay ink (ADR 0002).
6. **A game's page is warm.** Of the family's two dresses a new player finds Paper, not the
   family's Vivid (`AppPalette.DEFAULT`): on a warm, almost neutral ground the pieces' colours
   are the only colours on the page. Both dresses stay the family's, unchanged, and the
   player's choice in Settings is kept.
7. **The end of a game is a moment, made of what is already there.** The rows not played
   close, the line a word found is greeted with is said larger, and the word stands as the
   largest thing of the game with its meaning as one entry (PLANNING §7.4). No confetti, no
   badge, no sound added: the page is rearranged around the word.
8. **A piece moves as a hand would move it**: a tile set down turns a little before it lies
   straight. A page's numbers may grow to their value, never past it.
9. **A word is quoted, in a face of its own.** The game speaks in its sans; a word and what it
   means are set in a serif, Newsreader, through type roles of their own (PLANNING §7.13): the
   word a game ends on, the entries under it, the notebook. Two voices, never mixed in one
   line; the app's own lines stay in the sans. A player who chose the phone's own face keeps
   it everywhere.

## For a second game

The roles live in `:core:designsystem`, with no word game in their names where none is needed:
`TILE_LIP`, `KEY_LIP`, `Color.lip()`, `MarkStyle.lip`, `drawRaisedTile`, `accent()`,
`accentButtonColors()`, the entry's type roles. A second game copies the
design system as this one copied the family's (ADR 0002, decision 1) and keeps: the two layers,
the edge and its proportions, the piece that sinks when it is out, the key that travels, the page
around one thing, the accent's three uses. It brings its own: its launcher colour and the tone
of it that stands on a page, its pieces' shapes, its feedback.

## Consequences

- Every screen that draws a `GameTile`, a `LetterTile` or a key changes a little, the README's
  pictures with them; the small marks drawn with `markGround`, the shared picture and the
  home-screen cards do not (PLANNING §7.2).
- The start page is about two screens where it was more than three; its tests open a way's row
  before they look for its buttons.
- A tile's letter stands half the edge higher than the tile's centre: a layout that aligns
  something to a tile's letter aligns to the face.
