package it.launcherfacile

/**
 * Simboli bianchi disegnati apposta per i riquadri.
 * Sono piu' leggibili delle icone delle app ridotte in bianco e nero, e danno
 * alla schermata l'aspetto uniforme dei riquadri di Windows Phone.
 */
object Glyphs {

    data class Item(val id: String, val label: String, val res: Int)

    val ALL: List<Item> = listOf(
        Item("phone", "Telefono", R.drawable.ic_phone),
        Item("message", "Messaggi", R.drawable.ic_g_message),
        Item("contacts", "Contatti", R.drawable.ic_g_contacts),
        Item("camera", "Fotocamera", R.drawable.ic_g_camera),
        Item("photo", "Foto", R.drawable.ic_g_photo),
        Item("internet", "Internet", R.drawable.ic_g_internet),
        Item("email", "Email", R.drawable.ic_g_email),
        Item("alarm", "Sveglia", R.drawable.ic_g_alarm),
        Item("calendar", "Calendario", R.drawable.ic_g_calendar),
        Item("settings", "Impostazioni", R.drawable.ic_g_settings),
        Item("music", "Musica", R.drawable.ic_g_music),
        Item("video", "Video", R.drawable.ic_g_video),
        Item("maps", "Mappe", R.drawable.ic_g_maps),
        Item("shop", "Acquisti", R.drawable.ic_g_shop),
        Item("heart", "Cuore", R.drawable.ic_g_heart),
        Item("star", "Stella", R.drawable.ic_g_star)
    )

    fun resOf(id: String?): Int? =
        if (id.isNullOrBlank()) null else ALL.firstOrNull { it.id == id }?.res

    fun labelOf(id: String?): String? =
        if (id.isNullOrBlank()) null else ALL.firstOrNull { it.id == id }?.label
}
