package com.streamify.pro

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.UUID

class StreamifyViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("streamify", Context.MODE_PRIVATE)

    // MARK: - CATÁLOGO

    var catalogo by mutableStateOf<List<Cancion>>(emptyList())
        private set
    var artistas by mutableStateOf<List<Artista>>(emptyList())
        private set
    var cargandoCatalogo by mutableStateOf(true)
        private set

    // MARK: - REPRODUCCIÓN

    private var controller: MediaController? = null

    var cancionActual by mutableStateOf<Cancion?>(null)
        private set
    var reproduciendo by mutableStateOf(false)
        private set
    var posicion by mutableDoubleStateOf(0.0)   // segundos
        private set
    var duracion by mutableDoubleStateOf(0.0)   // segundos
        private set
    var aleatorio by mutableStateOf(false)
        private set
    var repetir by mutableStateOf(Player.REPEAT_MODE_OFF)
        private set

    /** Canciones de la cola actual (en el mismo orden que el reproductor) */
    val cola = mutableStateListOf<Cancion>()

    // MARK: - LETRA

    var letra by mutableStateOf("")
        private set
    var cargandoLetra by mutableStateOf(false)
        private set
    private var trabajoLetra: Job? = null

    // MARK: - DATOS DEL USUARIO (se guardan en el teléfono)

    val favoritos = mutableStateListOf<Cancion>()
    val recientes = mutableStateListOf<Cancion>()
    val playlists = mutableStateListOf<Playlist>()
    val estadisticas = mutableStateListOf<ConteoCancion>()
    val siguiendo = mutableStateListOf<String>()

    var nombreUsuario by mutableStateOf(prefs.getString("nombre", "Usuario Streamify") ?: "Usuario Streamify")
        private set
    var plan by mutableStateOf(prefs.getString("plan", "Gratis") ?: "Gratis")
        private set

    val esPremium: Boolean get() = plan != "Gratis"

    init {
        cargarDatosGuardados()
        conectarReproductor()
        recargarCatalogo()
    }

    // MARK: - CARGA

    fun recargarCatalogo() {
        viewModelScope.launch {
            cargandoCatalogo = true
            val ctx = getApplication<Application>()
            val nuevo = Repositorio.cargarCatalogo(ctx)
            if (nuevo.isNotEmpty()) {
                catalogo = nuevo
                actualizarDatosConCatalogo(nuevo)
            }
            artistas = Repositorio.cargarArtistas(ctx)
            cargandoCatalogo = false
        }
    }

    /** Si cambias la foto o el video en canciones.json, se actualiza también en favoritos, etc. */
    private fun actualizarDatosConCatalogo(cat: List<Cancion>) {
        val porClave = cat.associateBy { it.clave }
        fun refrescar(lista: MutableList<Cancion>) {
            for (i in lista.indices) porClave[lista[i].clave]?.let { lista[i] = it }
        }
        refrescar(favoritos)
        refrescar(recientes)
        for (i in playlists.indices) {
            val p = playlists[i]
            playlists[i] = p.copy(canciones = p.canciones.map { porClave[it.clave] ?: it })
        }
        guardarTodo()
    }

    private fun conectarReproductor() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
            val c = try {
                MediaController.Builder(ctx, token).buildAsync().await()
            } catch (e: Exception) {
                return@launch
            }
            controller = c

            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    reproduciendo = isPlaying
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val clave = mediaItem?.mediaId ?: return
                    val cancion = cola.firstOrNull { it.clave == clave } ?: return
                    alEmpezarCancion(cancion)
                }

                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    aleatorio = shuffleModeEnabled
                }

                override fun onRepeatModeChanged(repeatMode: Int) {
                    repetir = repeatMode
                }
            })

            // Si la música ya estaba sonando (app reabierta), recupera el estado
            c.currentMediaItem?.mediaId?.let { clave ->
                (catalogo + recientes).firstOrNull { it.clave == clave }?.let { cancionActual = it }
            }
            reproduciendo = c.isPlaying

            // Actualiza el tiempo 4 veces por segundo
            while (isActive) {
                posicion = c.currentPosition.coerceAtLeast(0) / 1000.0
                val d = c.duration
                duracion = if (d > 0) d / 1000.0 else 0.0
                delay(250)
            }
        }
    }

    // MARK: - REPRODUCIR

    private fun Cancion.aMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(clave)
            .setUri(urlAudio)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(titulo)
                    .setArtist(artista)
                    .setAlbumTitle(album)
                    .setArtworkUri(urlPortada.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                    .build()
            )
            .build()

    fun reproducir(cancion: Cancion, lista: List<Cancion>? = null) {
        val c = controller ?: return
        val nuevaCola = (lista?.takeIf { l -> l.any { it.clave == cancion.clave } } ?: listOf(cancion))
            .distinctBy { it.clave }
        val indice = nuevaCola.indexOfFirst { it.clave == cancion.clave }.coerceAtLeast(0)

        cola.clear()
        cola.addAll(nuevaCola)

        c.setMediaItems(nuevaCola.map { it.aMediaItem() }, indice, 0)
        c.prepare()
        c.play()
        alEmpezarCancion(cancion)
    }

    private var ultimaIniciada = ""
    private var ultimoInicio = 0L

    private fun alEmpezarCancion(cancion: Cancion) {
        // Evita contar dos veces la misma canción (reproducir + cambio de pista)
        val ahora = System.currentTimeMillis()
        if (ultimaIniciada == cancion.clave && ahora - ultimoInicio < 2500) return
        ultimaIniciada = cancion.clave
        ultimoInicio = ahora

        cancionActual = cancion
        registrarReciente(cancion)
        contarReproduccion(cancion)
        cargarLetra(cancion)
    }

    fun alternarPausa() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun siguiente() {
        controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    }

    fun anterior() {
        val c = controller ?: return
        if (c.currentPosition > 3000 || !c.hasPreviousMediaItem()) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun irA(segundos: Double) {
        controller?.seekTo((segundos * 1000).toLong())
        posicion = segundos
    }

    fun alternarAleatorio() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cambiarRepetir() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    // MARK: - COLA

    val siguientesEnCola: List<Cancion>
        get() {
            val i = cola.indexOfFirst { it.clave == cancionActual?.clave }
            return if (i >= 0 && i + 1 < cola.size) cola.subList(i + 1, cola.size).toList() else emptyList()
        }

    fun agregarACola(cancion: Cancion) {
        val c = controller ?: return
        if (cancionActual == null || cola.isEmpty()) {
            reproducir(cancion)
            return
        }
        val i = cola.indexOfFirst { it.clave == cancionActual?.clave }.coerceAtLeast(0)
        val destino = (i + 1).coerceAtMost(cola.size)
        cola.add(destino, cancion)
        c.addMediaItem(destino, cancion.aMediaItem())
    }

    // MARK: - LETRA

    private fun cargarLetra(cancion: Cancion) {
        trabajoLetra?.cancel()
        letra = ""
        cargandoLetra = true
        trabajoLetra = viewModelScope.launch {
            val l = Repositorio.buscarLetra(cancion)
            if (cancionActual?.clave == cancion.clave) {
                letra = l.orEmpty()
                cargandoLetra = false
            }
        }
    }

    /** Cambia cada vez que ajustas la sincronía (para redibujar la letra) */
    var versionAjuste by mutableIntStateOf(0)
        private set

    /** Tiempo usado para la letra, con la sincronía de la canción */
    val tiempoLetra: Double
        get() = posicion - (cancionActual?.desfaseLetra ?: 0.0) - ajusteLetra(cancionActual)

    fun ajusteLetra(cancion: Cancion?): Double {
        versionAjuste // se lee para que Compose se entere de los cambios
        return cancion?.let { prefs.getFloat("ajuste_${it.clave}", 0f).toDouble() } ?: 0.0
    }

    fun cambiarAjusteLetra(delta: Double) {
        val c = cancionActual ?: return
        val nuevo = Math.round((ajusteLetra(c) + delta) * 10) / 10.0
        prefs.edit().putFloat("ajuste_${c.clave}", nuevo.toFloat()).apply()
        versionAjuste++
    }

    fun reiniciarAjusteLetra() {
        val c = cancionActual ?: return
        prefs.edit().remove("ajuste_${c.clave}").apply()
        versionAjuste++
    }

    // MARK: - ME GUSTA

    fun esFavorita(c: Cancion?) = c != null && favoritos.any { it.clave == c.clave }

    fun alternarFavorito(c: Cancion) {
        val i = favoritos.indexOfFirst { it.clave == c.clave }
        if (i >= 0) favoritos.removeAt(i) else favoritos.add(0, c)
        guardarTodo()
    }

    // MARK: - SEGUIR ARTISTAS

    fun estaSiguiendo(nombre: String) = siguiendo.any { it.equals(nombre, true) }

    fun alternarSeguir(nombre: String) {
        val i = siguiendo.indexOfFirst { it.equals(nombre, true) }
        if (i >= 0) siguiendo.removeAt(i) else siguiendo.add(nombre)
        guardarTodo()
    }

    // MARK: - RECIENTES

    private fun registrarReciente(c: Cancion) {
        recientes.removeAll { it.clave == c.clave }
        recientes.add(0, c)
        while (recientes.size > 30) recientes.removeAt(recientes.lastIndex)
        guardarTodo()
    }

    fun borrarRecientes() {
        recientes.clear()
        guardarTodo()
    }

    // MARK: - TU TOP

    private fun contarReproduccion(c: Cancion) {
        val i = estadisticas.indexOfFirst { it.cancion.clave == c.clave }
        if (i >= 0) {
            val e = estadisticas[i]
            estadisticas[i] = e.copy(cancion = c, veces = e.veces + 1, ultimaVez = System.currentTimeMillis())
        } else {
            estadisticas.add(ConteoCancion(c, 1, System.currentTimeMillis()))
        }
        guardarTodo()
    }

    fun topCanciones(limite: Int = 50): List<ConteoCancion> =
        estadisticas.sortedWith(compareByDescending<ConteoCancion> { it.veces }.thenByDescending { it.ultimaVez })
            .take(limite)

    fun topArtistas(limite: Int = 20): List<Triple<String, Int, String>> {
        val mapa = linkedMapOf<String, Triple<String, Int, String>>()
        for (e in estadisticas) for (n in e.cancion.nombresArtistas) {
            val k = n.lowercase()
            val previo = mapa[k] ?: Triple(n, 0, fotoArtista(n) ?: e.cancion.urlPortada)
            mapa[k] = previo.copy(second = previo.second + e.veces)
        }
        return mapa.values.sortedByDescending { it.second }.take(limite)
    }

    val totalReproducciones: Int get() = estadisticas.sumOf { it.veces }

    // MARK: - PLAYLISTS

    fun crearPlaylist(nombre: String): Playlist {
        val limpio = nombre.trim().ifBlank { "Mi playlist #${playlists.size + 1}" }
        val p = Playlist(UUID.randomUUID().toString(), limpio)
        playlists.add(0, p)
        guardarTodo()
        return p
    }

    fun borrarPlaylist(id: String) {
        playlists.removeAll { it.id == id }
        guardarTodo()
    }

    fun estaEnPlaylist(c: Cancion, id: String) =
        playlists.firstOrNull { it.id == id }?.canciones?.any { it.clave == c.clave } == true

    fun alternarEnPlaylist(c: Cancion, id: String) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i < 0) return
        val p = playlists[i]
        playlists[i] = if (p.canciones.any { it.clave == c.clave })
            p.copy(canciones = p.canciones.filterNot { it.clave == c.clave })
        else p.copy(canciones = p.canciones + c)
        guardarTodo()
    }

    // MARK: - CUENTA Y PLAN

    fun cambiarNombre(nuevo: String) {
        nombreUsuario = nuevo.trim().ifBlank { "Usuario Streamify" }
        prefs.edit().putString("nombre", nombreUsuario).apply()
    }

    fun cambiarPlan(nuevo: String) {
        plan = nuevo
        prefs.edit().putString("plan", nuevo).apply()
    }

    // MARK: - ARTISTAS

    fun fotoArtista(nombre: String): String? =
        artistas.firstOrNull { it.nombre.equals(nombre, true) }?.imagen?.takeIf { it.isNotBlank() }

    fun cancionesDe(nombre: String): List<Cancion> =
        catalogo.filter { c -> c.nombresArtistas.any { it.equals(nombre, true) } }

    /** Todos los artistas del catálogo (con foto si está en artistas.json) */
    val todosLosArtistas: List<Artista>
        get() {
            val vistos = linkedMapOf<String, Artista>()
            for (c in catalogo) for (n in c.nombresArtistas) {
                val k = n.lowercase()
                if (k !in vistos) vistos[k] = Artista(n, fotoArtista(n) ?: c.urlPortada)
            }
            return vistos.values.toList()
        }

    // MARK: - BUSCAR

    private val busquedas = mutableStateListOf<String>()

    fun buscar(texto: String): Triple<List<Cancion>, List<Artista>, List<Cancion>> {
        val t = texto.trim().normalizado()
        if (t.isEmpty()) return Triple(emptyList(), emptyList(), emptyList())

        val canciones = catalogo.filter {
            it.titulo.normalizado().contains(t) ||
                it.artista.normalizado().contains(t) ||
                it.album.normalizado().contains(t)
        }
        val arts = todosLosArtistas.filter { it.nombre.normalizado().contains(t) }

        // Relacionadas: otras canciones de los mismos artistas
        val nombres = (canciones.flatMap { it.nombresArtistas } + arts.map { it.nombre })
            .map { it.lowercase() }.toSet()
        val ya = canciones.map { it.clave }.toSet()
        val relacionadas = catalogo.filter { c ->
            c.clave !in ya && c.nombresArtistas.any { it.lowercase() in nombres }
        }.take(15)

        return Triple(canciones, arts, relacionadas)
    }

    fun registrarBusqueda(texto: String) {
        val t = texto.trim().lowercase()
        if (t.length < 2) return
        if (busquedas.isNotEmpty() && (t.startsWith(busquedas[0]) || busquedas[0].startsWith(t))) busquedas.removeAt(0)
        busquedas.remove(t)
        busquedas.add(0, t)
        while (busquedas.size > 20) busquedas.removeAt(busquedas.lastIndex)
        guardarTodo()
    }

    // MARK: - SUGERENCIAS PARA TI

    fun sugerencias(limite: Int = 20): List<Cancion> {
        if (catalogo.isEmpty()) return emptyList()
        val peso = mutableMapOf<String, Int>()
        favoritos.forEach { c -> c.nombresArtistas.forEach { peso.merge(it.lowercase(), 3, Int::plus) } }
        recientes.take(15).forEach { c -> c.nombresArtistas.forEach { peso.merge(it.lowercase(), 2, Int::plus) } }
        val excluir = (recientes.take(8) + favoritos).map { it.clave }.toSet()
        val dia = System.currentTimeMillis() / 86_400_000L
        val bus = busquedas.take(10)

        return catalogo.filter { it.clave !in excluir }
            .map { c ->
                var p = c.nombresArtistas.sumOf { peso[it.lowercase()] ?: 0 }
                bus.forEach { b -> if (c.titulo.lowercase().contains(b) || c.artista.lowercase().contains(b)) p += 2 }
                Triple(c, p, (c.clave + dia).hashCode())
            }
            .sortedWith(compareByDescending<Triple<Cancion, Int, Int>> { it.second }.thenBy { it.third })
            .take(limite)
            .map { it.first }
    }

    // MARK: - GUARDAR / CARGAR

    private fun guardarTodo() {
        prefs.edit()
            .putString("favoritos", favoritos.aJson().toString())
            .putString("recientes", recientes.aJson().toString())
            .putString("playlists", JSONArray().also { a -> playlists.forEach { a.put(it.toJson()) } }.toString())
            .putString("estadisticas", JSONArray().also { a -> estadisticas.forEach { a.put(it.toJson()) } }.toString())
            .putString("siguiendo", JSONArray(siguiendo.toList()).toString())
            .putString("busquedas", JSONArray(busquedas.toList()).toString())
            .apply()
    }

    private fun cargarDatosGuardados() {
        fun arr(k: String) = try { JSONArray(prefs.getString(k, "[]")) } catch (e: Exception) { JSONArray() }

        favoritos.addAll(arr("favoritos").aCanciones())
        recientes.addAll(arr("recientes").aCanciones())
        arr("playlists").let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { playlists.add(Playlist.fromJson(it)) } }
        arr("estadisticas").let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { o -> ConteoCancion.fromJson(o)?.let { estadisticas.add(it) } } }
        arr("siguiendo").let { a -> for (i in 0 until a.length()) siguiendo.add(a.optString(i)) }
        arr("busquedas").let { a -> for (i in 0 until a.length()) busquedas.add(a.optString(i)) }
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }
}
