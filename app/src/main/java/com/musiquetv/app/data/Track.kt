package com.musiquetv.app.data

/** Un morceau ou une radio qu'on peut écouter. */
data class Track(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Adresse du son. Pour Internet Archive, elle est trouvée au moment de la lecture. */
    val streamUrl: String?,
    val imageUrl: String?,
    val source: Source,
    val isLive: Boolean = false,
)

enum class Source(val label: String) {
    RADIO("Radios"),
    JAMENDO("Jamendo"),
    ARCHIVE("Internet Archive"),
    LOCAL("Mes fichiers"),
}
