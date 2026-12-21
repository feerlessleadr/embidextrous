package com.feerlessleadr.embidextrous.data

/** The services the app is organised around. Each has its own colour (changeable in Settings) that tints its screens and its place in the navigation. */
enum class Service(val key: String, val label: String, val default: PluginHue) {
    Home("home", "Home", PluginHue.Sky),
    Watching("watching", "Hall Monitor", PluginHue.Amber),
    HallPass("hallpass", "Hall Pass", PluginHue.Pink),
    LabelMaker("labelmaker", "Label Maker", PluginHue.Teal),
    SmartLists("smartlists", "Smart Lists", PluginHue.Violet),
    Server("server", "Server", PluginHue.Blue),
    ;

    companion object {
        fun fromKey(key: String?): Service? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The colours a service can take. Only hue and saturation are stored here; the light and dark shades are worked out from them so that text always
 * has enough contrast (`ui/Palette.kt`). A free colour picker was rejected before for the same reason: arbitrary colours break contrast.
 */
enum class PluginHue(val label: String, val hue: Float, val saturation: Float) {
    Sky("Sky", 200f, 0.95f),
    Blue("Blue", 216f, 0.85f),
    Teal("Teal", 172f, 0.75f),
    Green("Green", 135f, 0.65f),
    Amber("Amber", 38f, 0.95f),
    Coral("Coral", 12f, 0.85f),
    Pink("Pink", 335f, 0.85f),
    Violet("Violet", 262f, 0.85f),
    Graphite("Graphite", 215f, 0.10f),
    ;

    companion object {
        fun fromName(name: String?): PluginHue? = entries.firstOrNull { it.name == name }
    }
}
