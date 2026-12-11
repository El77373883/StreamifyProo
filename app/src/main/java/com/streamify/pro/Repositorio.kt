package com.streamify.pro

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Descarga el catálogo y los artistas desde el MISMO GitHub que la app de iPhone,
 * y la letra desde lrclib.net. Guarda una copia para funcionar sin internet.
 */
object Repositorio {

    private const val URL_CATALOGO =
        "https://raw.githubusercontent.com/El77373883/StreamifyPRO/main/Sources/canciones.json"
    private const val URL_ARTISTAS =
        "https://raw.githubusercontent.com/El77373883/StreamifyPRO/main/Sources/artistas.json"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("streamify_cache", Context.MODE_PRIVATE)

    private fun descargar(url: String): String? = try {
        val con = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("User-Agent", "StreamifyPRO-Android")
            useCaches = false
        }
        try {
            if (con.responseCode == 200) con.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            con.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    // MARK: - CATÁLOGO

    suspend fun cargarCatalogo(ctx: Context): List<Cancion> = withContext(Dispatchers.IO) {
        // ?t= evita la caché de GitHub (siempre la lista más nueva)
        val texto = descargar("$URL_CATALOGO?t=${System.currentTimeMillis() / 1000}")
        val canciones = texto?.let { parsearCatalogo(it) }.orEmpty()

        if (canciones.isNotEmpty()) {
            prefs(ctx).edit().putString("catalogo", texto).apply()
            canciones
        } else {
            prefs(ctx).getString("catalogo", null)?.let { parsearCatalogo(it) }.orEmpty()
        }
    }

    private fun parsearCatalogo(texto: String): List<Cancion> = try {
        val t = texto.trim()
        if (t.startsWith("[")) JSONArray(t).aCanciones()
        else JSONObject(t).optJSONArray("canciones")?.aCanciones().orEmpty()
    } catch (e: Exception) {
        emptyList()
    }

    // MARK: - ARTISTAS

    suspend fun cargarArtistas(ctx: Context): List<Artista> = withContext(Dispatchers.IO) {
        val texto = descargar("$URL_ARTISTAS?t=${System.currentTimeMillis() / 1000}")
        val lista = texto?.let { parsearArtistas(it) }.orEmpty()

        if (lista.isNotEmpty()) {
            prefs(ctx).edit().putString("artistas", texto).apply()
            lista
        } else {
            prefs(ctx).getString("artistas", null)?.let { parsearArtistas(it) }.orEmpty()
        }
    }

    private fun parsearArtistas(texto: String): List<Artista> = try {
        val arr = JSONObject(texto).optJSONArray("artistas") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val nombre = o.optString("nombre")
            if (nombre.isBlank()) null else Artista(nombre, o.optString("imagen"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    // MARK: - LETRA (lrclib.net, igual que en iPhone)

    private fun limpiarTitulo(t: String): String =
        t.replace(Regex("\\(.*?\\)|\\[.*?]"), "")
            .substringBefore(" - ")
            .trim()

    suspend fun buscarLetra(cancion: Cancion): String? = withContext(Dispatchers.IO) {
        val titulo = limpiarTitulo(cancion.titulo).ifBlank { cancion.titulo }
        val artista = cancion.nombresArtistas.firstOrNull() ?: cancion.artista

        fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

        // 1) Búsqueda exacta
        descargar("https://lrclib.net/api/get?track_name=${enc(titulo)}&artist_name=${enc(artista)}")
            ?.let { txt ->
                try {
                    val o = JSONObject(txt)
                    val l = o.optString("syncedLyrics").ifBlank { o.optString("plainLyrics") }
                    if (l.isNotBlank() && l != "null") return@withContext l
                } catch (_: Exception) { }
            }

        // 2) Búsqueda general (prefiere letra sincronizada)
        descargar("https://lrclib.net/api/search?q=${enc("$titulo $artista")}")?.let { txt ->
            try {
                val arr = JSONArray(txt)
                var simple: String? = null
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val s = o.optString("syncedLyrics")
                    if (s.isNotBlank() && s != "null") return@withContext s
                    val p = o.optString("plainLyrics")
                    if (simple == null && p.isNotBlank() && p != "null") simple = p
                }
                simple
            } catch (_: Exception) {
                null
            }
        }
    }
}
