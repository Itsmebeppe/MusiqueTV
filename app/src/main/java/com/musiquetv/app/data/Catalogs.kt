package com.musiquetv.app.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.musiquetv.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Toutes les sources sont légales et gratuites :
 *  - Radio Browser : annuaire public de radios internet
 *  - Jamendo : musique sous licence Creative Commons (clé gratuite nécessaire)
 *  - Internet Archive (collection « netlabels ») : albums sous licence libre
 *  - Les fichiers audio présents sur la TV ou une clé USB
 */
object Catalogs {

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private suspend fun getText(url: String): String = withContext(Dispatchers.IO) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "MusiqueTV/0.1")
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        try {
            if (c.responseCode !in 200..299) error("Erreur ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    // ---------- Radios ----------
    private const val RADIO_API = "https://all.api.radio-browser.info/json"

    suspend fun radios(query: String?): List<Track> {
        val url = if (query.isNullOrBlank()) {
            "$RADIO_API/stations/search?limit=60&hidebroken=true&order=clickcount&reverse=true&countrycode=FR"
        } else {
            "$RADIO_API/stations/search?limit=60&hidebroken=true&order=clickcount&reverse=true&name=${enc(query)}"
        }
        val arr = JSONArray(getText(url))
        return (0 until arr.length()).map { arr.getJSONObject(it) }.mapNotNull { o ->
            val stream = o.optString("url_resolved").ifBlank { o.optString("url") }
            if (stream.isBlank()) return@mapNotNull null
            Track(
                id = o.optString("stationuuid"),
                title = o.optString("name").trim(),
                subtitle = listOf(o.optString("country"), o.optString("tags").split(",").take(3).joinToString(", "))
                    .filter { it.isNotBlank() }.joinToString(" · "),
                streamUrl = stream,
                imageUrl = o.optString("favicon").ifBlank { null },
                source = Source.RADIO,
                isLive = true,
            )
        }
    }

    // ---------- Jamendo ----------
    val jamendoReady: Boolean get() = BuildConfig.JAMENDO_CLIENT_ID.isNotBlank()

    suspend fun jamendo(query: String?): List<Track> {
        if (!jamendoReady) return emptyList()
        var url = "https://api.jamendo.com/v3.0/tracks/?client_id=${BuildConfig.JAMENDO_CLIENT_ID}" +
            "&format=json&limit=60&audioformat=mp32&imagesize=300"
        url += if (query.isNullOrBlank()) "&order=popularity_week" else "&search=${enc(query)}"
        val results = JSONObject(getText(url)).optJSONArray("results") ?: JSONArray()
        return (0 until results.length()).map { results.getJSONObject(it) }.map { o ->
            Track(
                id = o.optString("id"),
                title = o.optString("name"),
                subtitle = o.optString("artist_name"),
                streamUrl = o.optString("audio"),
                imageUrl = o.optString("image").ifBlank { null },
                source = Source.JAMENDO,
            )
        }
    }

    // ---------- Internet Archive ----------
    suspend fun archive(query: String?): List<Track> {
        val q = buildString {
            append("collection:netlabels AND mediatype:audio")
            if (!query.isNullOrBlank()) append(" AND (${query.replace("\"", "")})")
        }
        val url = "https://archive.org/advancedsearch.php?q=${enc(q)}" +
            "&fl[]=identifier&fl[]=title&fl[]=creator&sort[]=downloads+desc&rows=60&output=json"
        val docs = JSONObject(getText(url)).getJSONObject("response").getJSONArray("docs")
        return (0 until docs.length()).map { docs.getJSONObject(it) }.map { o ->
            val id = o.optString("identifier")
            val creator = o.opt("creator").let { if (it is JSONArray) it.optString(0) else it?.toString().orEmpty() }
            Track(
                id = id,
                title = o.optString("title", id),
                subtitle = creator,
                streamUrl = null,
                imageUrl = "https://archive.org/services/img/$id",
                source = Source.ARCHIVE,
            )
        }
    }

    /** Un « item » Archive est un album : on récupère la liste de ses fichiers MP3. */
    suspend fun archiveAlbumTracks(album: Track): List<Track> {
        val meta = JSONObject(getText("https://archive.org/metadata/${album.id}"))
        val files = meta.optJSONArray("files") ?: return emptyList()
        return (0 until files.length()).map { files.getJSONObject(it) }
            .filter { it.optString("name").endsWith(".mp3", ignoreCase = true) }
            .filter { it.optString("source") == "original" || it.optString("format").contains("MP3") }
            .distinctBy { it.optString("title", it.optString("name")) }
            .map { f ->
                val name = f.optString("name")
                Track(
                    id = "${album.id}/$name",
                    title = f.optString("title").ifBlank { name.substringBeforeLast('.') },
                    subtitle = album.title,
                    streamUrl = "https://archive.org/download/${album.id}/${enc(name).replace("+", "%20")}",
                    imageUrl = album.imageUrl,
                    source = Source.ARCHIVE,
                )
            }
    }

    // ---------- Fichiers locaux ----------
    suspend fun localFiles(context: Context, query: String?): List<Track> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection,
            null, null, MediaStore.Audio.Media.TITLE + " ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val title = c.getString(1) ?: "Sans titre"
                val artist = c.getString(2) ?: ""
                if (!query.isNullOrBlank() &&
                    !title.contains(query, true) && !artist.contains(query, true)
                ) continue
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val art = ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"), c.getLong(3),
                )
                out += Track(id.toString(), title, artist, uri.toString(), art.toString(), Source.LOCAL)
            }
        }
        out
    }
}
