package com.xnotes.settings

import com.xnotes.core.model.Rgba

/** Each role owns a separately saved editable colour palette. */
enum class SwatchRole(val id: String, val defaults: List<Rgba>) {
    PAPER("paper", listOf(Rgba(22, 22, 22), Rgba(13, 13, 13), Rgba(255, 255, 255), Rgba(247, 243, 233), Rgba(232, 232, 232))),
    LINES("lines", listOf(Rgba(230, 230, 230), Rgba(40, 40, 40), Rgba(70, 120, 255), Rgba(0, 170, 160), Rgba(214, 72, 72))),
    ACCENT("accent", listOf(Rgba(214, 72, 72), Rgba(70, 120, 255), Rgba(60, 170, 90), Rgba(230, 160, 40), Rgba(150, 100, 220))),

    /** A template's own colour parameters, such as a cover's board. */
    TEMPLATE("template", listOf(Rgba(34, 56, 90), Rgba(29, 58, 51), Rgba(90, 35, 40), Rgba(200, 169, 126), Rgba(239, 232, 216))),
    // Prestigio Note 3 palette order: warm primaries, cool colours, neutrals, then teal.
    PEN("pen", listOf(Rgba(254, 0, 0), Rgba(255, 130, 1), Rgba(255, 195, 0), Rgba(26, 216, 55), Rgba(53, 29, 187), Rgba(17, 111, 222), Rgba(36, 160, 184), Rgba(255, 0, 214), Rgba(1, 111, 0), Rgba(0, 0, 0), Rgba(141, 128, 109), Rgba(255, 255, 255), Rgba(0, 227, 208), Rgba(128, 0, 128), Rgba(128, 64, 0), Rgba(128, 128, 128))),
    SHAPE("shape", listOf(Rgba(254, 0, 0), Rgba(255, 130, 1), Rgba(255, 195, 0), Rgba(26, 216, 55), Rgba(53, 29, 187), Rgba(17, 111, 222), Rgba(36, 160, 184), Rgba(255, 0, 214), Rgba(1, 111, 0), Rgba(0, 0, 0), Rgba(141, 128, 109), Rgba(255, 255, 255), Rgba(0, 227, 208)));

}
