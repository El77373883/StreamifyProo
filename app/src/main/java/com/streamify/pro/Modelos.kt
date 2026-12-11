package com.streamify.pro

import org.json.JSONArray
import org.json.JSONObject

// MARK: - CANCIÓN (mismo formato que canciones.json de la app de iPhone)

data class Cancion(
    val id: String,
    val titulo: String,
    val artista: String,
    val album: String = "Sencillo",
    val urlPortada: String = "",
    val urlAudio: String,
    val urlVideo: String? = null,
    val desfaseLetra: Double? = null
) {
    /** Identifica la canción (igual que en iPhone): título + artista */
    val clave: String
        get() = "${titulo.trim().lowercase()}|${artista.trim().lowercase()}"

    /** "Peso Pluma X Neton Vega" -> ["Peso Pluma", "Neton Vega"] */
    val nombresArtistas: List<String>
        get() = artista.split(" X ", " x ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val tieneVideo: Boolean
        get() = !urlVideo.isNullOrBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("titulo", titulo)
        put("artista", artista)
        put("album", album)
        put("urlPortada", urlPortada)
        put("urlAudio", urlAudio)
        urlVideo?.let { put("urlVideo", it) }
        desfaseLetra?.let { put("desfaseLetra", it) }
    }

    companion object {
        fun fromJson(o: JSONObject): Cancion? {
            val audio = o.optString("urlAudio")
            val titulo = o.optString("titulo")
            if (audio.isBlank() || titulo.isBlank()) return null
            return Cancion(
                id = o.optString("id").ifBlank { titulo },
                titulo = titulo,
                artista = o.optString("artista"),
                album = o.optString("album").ifBlank { "Sencillo" },
                urlPortada = o.optString("urlPortada"),
                urlAudio = audio,
                urlVideo = o.optString("urlVideo").ifBlank { null },
                desfaseLetra = if (o.has("desfaseLetra")) o.optDouble("desfaseLetra") else null
            )
        }
    }
}

fun List<Cancion>.aJson(): JSONArray = JSONArray().also { a -> forEach { a.put(it.toJson()) } }

fun JSONArray.aCanciones(): List<Cancion> =
    (0 until length()).mapNotNull { i -> optJSONObject(i)?.let { Cancion.fromJson(it) } }

// MARK: - ARTISTA (artistas.json)

data class Artista(
    val nombre: String,
    val imagen: String
)

// MARK: - PLAYLIST

data class Playlist(
    val id: String,
    val nombre: String,
    val canciones: List<Cancion> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("nombre", nombre)
        put("canciones", canciones.aJson())
    }

    companion object {
        fun fromJson(o: JSONObject) = Playlist(
            id = o.optString("id"),
            nombre = o.optString("nombre"),
            canciones = o.optJSONArray("canciones")?.aCanciones() ?: emptyList()
        )
    }
}

// MARK: - ESTADÍSTICAS (tu top)

data class ConteoCancion(
    val cancion: Cancion,
    val veces: Int,
    val ultimaVez: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("cancion", cancion.toJson())
        put("veces", veces)
        put("ultimaVez", ultimaVez)
    }

    companion object {
        fun fromJson(o: JSONObject): ConteoCancion? {
            val c = o.optJSONObject("cancion")?.let { Cancion.fromJson(it) } ?: return null
            return ConteoCancion(c, o.optInt("veces", 1), o.optLong("ultimaVez"))
        }
    }
}

// MARK: - LETRA SINCRONIZADA

data class LineaLetra(
    val tiempo: Double?,
    val texto: String
)

private val regexLinea = Regex("""^\[(\d+):(\d+(?:\.\d+)?)\](.*)$""")

/** Convierte "[01:23.45] texto" en líneas con su tiempo en segundos */
fun parsearLetra(letra: String): List<LineaLetra> =
    letra.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { linea ->
            val m = regexLinea.find(linea)
            if (m != null) {
                val (min, seg, texto) = m.destructured
                LineaLetra(min.toDouble() * 60 + seg.toDouble(), texto.trim())
            } else {
                LineaLetra(null, linea)
            }
        }
        .filter { it.texto.isNotEmpty() }

/** Quita acentos y signos para buscar sin importar cómo se escriba */
fun String.normalizado(): String =
    java.text.Normalizer.normalize(this.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
