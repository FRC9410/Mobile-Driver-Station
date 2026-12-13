package org.team9410.phoneds.protocol

// Android reports names like "Backbone Labs, Inc. Backbone One". Shows just "Backbone One".
object ControllerName {
    // Longest first, so "Sony Interactive Entertainment" wins over "Sony"
    private val makers = listOf(
        "Sony Interactive Entertainment", "Sony Computer Entertainment", "Nintendo Co., Ltd.",
        "Backbone Labs, Inc.", "Backbone Labs", "SteelSeries", "Logitech", "Microsoft",
        "GameSir", "8BitDo", "PowerA", "Razer", "Nacon", "Sony", "Hori", "PDP",
    ).sortedByDescending { it.length }

    fun short(raw: String): String {
        val name = raw.trim()
        val maker = makers.firstOrNull { name.startsWith("$it ", ignoreCase = true) } ?: return name
        // Keep the full name if the maker was all there was
        return name.substring(maker.length).trim(' ', ',', '-').ifEmpty { name }
    }
}
