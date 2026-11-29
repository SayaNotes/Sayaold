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
    PEN("pen", listOf(Rgba(255, 0, 0), Rgba(255, 140, 0), Rgba(255, 192, 0), Rgba(50, 205, 50), Rgba(58, 32, 210), Rgba(25, 112, 220), Rgba(0, 175, 195), Rgba(235, 0, 185), Rgba(0, 120, 0), Rgba(0, 0, 0), Rgba(145, 145, 145), Rgba(255, 255, 255), Rgba(0, 205, 190))),
    SHAPE("shape", listOf(Rgba(255, 0, 0), Rgba(255, 140, 0), Rgba(255, 192, 0), Rgba(50, 205, 50), Rgba(58, 32, 210), Rgba(25, 112, 220), Rgba(0, 175, 195), Rgba(235, 0, 185), Rgba(0, 120, 0), Rgba(0, 0, 0), Rgba(145, 145, 145), Rgba(255, 255, 255), Rgba(0, 205, 190)));

}
