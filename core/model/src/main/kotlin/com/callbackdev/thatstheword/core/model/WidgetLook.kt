package com.callbackdev.thatstheword.core.model

/**
 * The seven colours a card can wear (PLANNING.md §7.8), the family's: their hexes are the design
 * system's (`WidgetPalette.kt`), the one place hexes live.
 */
enum class WidgetCardColor { BLUE, AZURE, GREEN, TEAL, PLUM, CLAY, OCHRE }

/**
 * What a card is painted on: the app's light or dark surface, whichever the phone is in, or one of
 * the seven colours ([WidgetLook.cardColor]).
 */
enum class WidgetGround { LIGHT, DARK, SYSTEM, COLOR }

/**
 * How a card's ground is finished (`docs/adr/0004-home-screen-card.md`, decision 8): [FLAT], the
 * colour alone, as every card was before and every new card still is; or one of three lights drawn
 * from that colour, on any ground, each with a shape of its own so the four are told apart at a
 * glance: [GLOW], a light in the upper-left corner over a ground that deepens away from it;
 * [GLASS], light from above and a thread along the top edge, a pane; [AURORA], two hues washed in
 * from opposite corners.
 */
enum class WidgetFinish { FLAT, GLOW, GLASS, AURORA }

/**
 * One card's look, chosen in its settings and kept per card (PLANNING.md §5, the `widgets` file,
 * not backed up: a restore renews the cards' ids), so the same card can sit on a home screen twice,
 * dressed twice. The default is a solid, flat clay card, worn before anybody configures anything
 * (the owner, 17 Dec 2026): the warm colour of the seven, nearest after the plum to the app's
 * berry, and the one that sets the word found's blue tiles off by their hue.
 *
 * @property opacityPct the ground's opacity, 0 to 100; the ink never thins with it.
 * @property cardColor kept while another ground is picked, so coming back finds it.
 * @property finish the light over the ground, on any ground; a new card is flat.
 * @property showStreak the streak: its line on a tall card, its column on a row. Whether there is
 *   room is the grant's decision; this can only take it away.
 * @property showDate the tall card's date, under the eyebrow; the same rule.
 * @property languages the languages the card shows, one at least, in the game's order whatever
 *   order they were chosen in; a new card shows the three.
 * @property wordLanguage the notebook card's language (PLANNING.md §7.9); null, as a new card has
 *   it, follows the game language.
 */
data class WidgetLook(
    val ground: WidgetGround = WidgetGround.COLOR,
    val opacityPct: Int = DEFAULT_OPACITY,
    val cardColor: WidgetCardColor = WidgetCardColor.CLAY,
    val finish: WidgetFinish = WidgetFinish.FLAT,
    val showStreak: Boolean = true,
    val showDate: Boolean = true,
    val languages: Set<Language> = Language.entries.toSet(),
    val wordLanguage: Language? = null,
) {
    companion object {
        /** Solid: below half, the ink has to ask the wallpaper, a different conversation. */
        const val DEFAULT_OPACITY: Int = 100
    }
}
