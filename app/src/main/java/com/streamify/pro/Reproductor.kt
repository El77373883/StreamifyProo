package com.streamify.pro

import android.content.Intent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

private fun tiempo(seg: Double): String {
    val s = seg.toInt().coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

// MARK: - MINI REPRODUCTOR (abajo)

@Composable
fun MiniReproductor(vm: StreamifyViewModel, alAbrir: () -> Unit) {
    val c = vm.cancionActual ?: return
    Column(
        Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF2A2A2A))
            .clickable(onClick = alAbrir)
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Portada(c.urlPortada, Modifier.size(46.dp), RoundedCornerShape(6.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                TextoMarquesina(c.titulo, TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold))
                TextoVerificado(c.artista, tamano = 12)
            }
            IconButton(onClick = { vm.alternarFavorito(c) }) {
                Icon(
                    if (vm.esFavorita(c)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null,
                    tint = if (vm.esFavorita(c)) Colores.Verde else Color.White
                )
            }
            IconButton(onClick = { vm.alternarPausa() }) {
                Icon(if (vm.reproduciendo) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        LinearProgressIndicator(
            progress = { if (vm.duracion > 0) (vm.posicion / vm.duracion).toFloat() else 0f },
            color = Color.White,
            trackColor = Color(0xFF555555),
            modifier = Modifier.fillMaxWidth().height(2.dp)
        )
    }
}

// MARK: - REPRODUCTOR COMPLETO

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReproductorCompleto(vm: StreamifyViewModel, alCerrar: () -> Unit, alAbrirArtista: (String) -> Unit) {
    val c = vm.cancionActual ?: return
    var modoVideo by remember(c.clave) { mutableStateOf(c.tieneVideo) }
    var hoja by remember { mutableStateOf<String?>(null) } // "artistas", "opciones", "playlist", "cola"
    var letraCompleta by remember { mutableStateOf(false) }
    val conVideo = modoVideo && c.tieneVideo

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        val altoPantalla = maxHeight

        // VIDEO DE FONDO (como el Canvas de Spotify)
        if (conVideo) {
            VideoFondo(c.urlVideo!!)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.85f))))
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF121212))))
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // PRIMER PANTALLAZO
            // En modo video ocupa toda la pantalla y los controles quedan abajo
            Column(
                if (conVideo) Modifier.fillMaxWidth().height(altoPantalla - 40.dp)
                else Modifier.fillMaxWidth()
            ) {
                // ENCABEZADO
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = alCerrar) {
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text("Reproduciendo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    if (c.tieneVideo) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Colores.Verde)
                                .clickable { modoVideo = !modoVideo }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(if (conVideo) Icons.Default.Photo else Icons.Default.Movie, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (conVideo) "Foto" else "Video", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    IconButton(onClick = { hoja = "opciones" }) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.White)
                    }
                }

                if (conVideo) {
                    Spacer(Modifier.weight(1f))
                    // Línea que se está cantando (encima del título, como Spotify)
                    LineaActual(vm)
                } else {
                    Spacer(Modifier.height(20.dp))
                    Portada(
                        c.urlPortada,
                        Modifier
                            .padding(horizontal = 32.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(28.dp))
                }

                // TÍTULO Y ARTISTAS (tócalos para ver los artistas)
                Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (conVideo) {
                        Portada(c.urlPortada, Modifier.size(52.dp), RoundedCornerShape(6.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { hoja = "artistas" }
                    ) {
                        TextoMarquesina(c.titulo, TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold))
                        TextoVerificado(c.artista, color = Color.White.copy(alpha = 0.75f), tamano = 16)
                    }
                    IconButton(onClick = { vm.alternarFavorito(c) }) {
                        Icon(
                            if (vm.esFavorita(c)) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                            null,
                            tint = if (vm.esFavorita(c)) Colores.Verde else Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // BARRA DE TIEMPO
                BarraTiempo(vm)

                // CONTROLES
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.alternarAleatorio() }) {
                        Icon(Icons.Default.Shuffle, null, tint = if (vm.aleatorio) Colores.Verde else Color.White)
                    }
                    IconButton(onClick = { vm.anterior() }) {
                        Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { vm.alternarPausa() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (vm.reproduciendo) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(40.dp))
                    }
                    IconButton(onClick = { vm.siguiente() }) {
                        Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    IconButton(onClick = { vm.cambiarRepetir() }) {
                        Icon(
                            if (vm.repetir == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            null,
                            tint = if (vm.repetir != Player.REPEAT_MODE_OFF) Colores.Verde else Color.White
                        )
                    }
                }
                Spacer(Modifier.height(if (conVideo) 24.dp else 12.dp))
            }

            // TARJETA DE LETRA
            TarjetaLetra(vm) { letraCompleta = true }

            // ARTISTAS
            Text(
                "Artistas y colaboraciones",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )
            c.nombresArtistas.forEach { nombre ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { alAbrirArtista(nombre) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FotoArtista(vm.fotoArtista(nombre) ?: c.urlPortada, 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        TextoVerificado(nombre, color = Color.White, tamano = 17, negrita = true)
                        Text("Artista", color = Colores.Gris, fontSize = 13.sp)
                    }
                    BotonSeguir(vm, nombre)
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    // LETRA EN PANTALLA COMPLETA
    if (letraCompleta) {
        ModalBottomSheet(
            onDismissRequest = { letraCompleta = false },
            containerColor = Color(0xFF1F1F1F),
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(c.titulo, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                TextoVerificado(c.artista)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.height(480.dp)) { ListaLetra(vm, grande = true) }
                ControlSincronia(vm)
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // HOJAS DE ABAJO
    if (hoja != null) {
        ModalBottomSheet(
            onDismissRequest = { hoja = null },
            containerColor = Color(0xFF212121)
        ) {
            when (hoja) {
                "artistas" -> HojaArtistas(vm, c) { nombre -> hoja = null; alAbrirArtista(nombre) }
                "opciones" -> HojaOpciones(
                    vm, c,
                    conVideo = conVideo,
                    alCambiarVideo = { modoVideo = !modoVideo; hoja = null },
                    alElegir = { hoja = it },
                    alLetra = { hoja = null; letraCompleta = true },
                    alCerrar = { hoja = null }
                )
                "playlist" -> HojaPlaylists(vm, c)
                "cola" -> HojaCola(vm)
            }
        }
    }
}

// MARK: - VIDEO DE FONDO

@OptIn(UnstableApi::class)
@Composable
private fun VideoFondo(url: String) {
    val ctx = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            volume = 0f                         // sin sonido: la música va aparte
            repeatMode = Player.REPEAT_MODE_ONE // en bucle
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = {
            PlayerView(it).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                this.player = player
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

// MARK: - BARRA DE TIEMPO

@Composable
private fun BarraTiempo(vm: StreamifyViewModel) {
    var arrastrando by remember { mutableStateOf(false) }
    var valor by remember { mutableFloatStateOf(0f) }
    val dur = vm.duracion.coerceAtLeast(0.0)
    val actual = if (arrastrando) valor.toDouble() else vm.posicion

    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Slider(
            value = if (dur > 0) (actual / dur).toFloat().coerceIn(0f, 1f) else 0f,
            onValueChange = {
                arrastrando = true
                valor = (it * dur).toFloat()
            },
            onValueChangeFinished = {
                vm.irA(valor.toDouble())
                arrastrando = false
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0xFF555555)
            )
        )
        Row {
            Text(tiempo(actual), color = Colores.Gris, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("-" + tiempo(dur - actual), color = Colores.Gris, fontSize = 12.sp)
        }
    }
}

// MARK: - LETRA

private fun indiceActual(lineas: List<LineaLetra>, t: Double): Int =
    lineas.indexOfLast { it.tiempo != null && it.tiempo <= t }

@Composable
private fun LineaActual(vm: StreamifyViewModel) {
    val lineas = remember(vm.letra) { parsearLetra(vm.letra) }
    val i = indiceActual(lineas, vm.tiempoLetra)
    Text(
        if (i >= 0) lineas[i].texto else "",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    )
}

@Composable
private fun TarjetaLetra(vm: StreamifyViewModel, alExpandir: () -> Unit) {
    Column(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0D0D0D))
            .clickable(onClick = alExpandir)
            .padding(18.dp)
    ) {
        Text("LETRA DE LA CANCIÓN", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.height(260.dp)) { ListaLetra(vm, grande = false) }
    }
}

@Composable
private fun ListaLetra(vm: StreamifyViewModel, grande: Boolean) {
    when {
        vm.cargandoLetra -> Text("Buscando letra...", color = Colores.Gris)
        vm.letra.isBlank() -> Text("No encontramos la letra de esta canción.", color = Colores.Gris)
        else -> {
            val lineas = remember(vm.letra) { parsearLetra(vm.letra) }
            val sincronizada = lineas.any { it.tiempo != null }
            val activa = if (sincronizada) indiceActual(lineas, vm.tiempoLetra) else -1
            val estado = rememberLazyListState()

            LaunchedEffect(activa) {
                if (activa >= 0) estado.animateScrollToItem((activa - 1).coerceAtLeast(0))
            }

            LazyColumn(state = estado) {
                itemsIndexed(lineas) { i, l ->
                    val esActiva = i == activa
                    Text(
                        l.texto,
                        color = when {
                            !sincronizada -> Color.White
                            esActiva -> Colores.Verde
                            i < activa -> Color.White.copy(alpha = 0.55f)
                            else -> Color.White.copy(alpha = 0.35f)
                        },
                        fontSize = if (grande) (if (esActiva) 28.sp else 24.sp) else (if (esActiva) 24.sp else 20.sp),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .clickable(enabled = l.tiempo != null) {
                                l.tiempo?.let { vm.irA(it + (vm.cancionActual?.desfaseLetra ?: 0.0) + vm.ajusteLetra(vm.cancionActual)) }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlSincronia(vm: StreamifyViewModel) {
    val ajuste = vm.ajusteLetra(vm.cancionActual)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { vm.cambiarAjusteLetra(-0.5) }) { Text("◀ Antes", color = Color.White) }
        Column(
            Modifier
                .weight(1f)
                .clickable { vm.reiniciarAjusteLetra() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Sincronía (toca para reiniciar)", color = Colores.Gris, fontSize = 10.sp)
            Text("%+.1f s".format(ajuste), color = Color.White, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = { vm.cambiarAjusteLetra(0.5) }) { Text("Después ▶", color = Color.White) }
    }
}

// MARK: - HOJAS

@Composable
private fun BotonSeguir(vm: StreamifyViewModel, nombre: String) {
    val siguiendo = vm.estaSiguiendo(nombre)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (siguiendo) Color.White else Color.Transparent)
            .clickable { vm.alternarSeguir(nombre) }
            .padding(1.dp)
    ) {
        Text(
            if (siguiendo) "Siguiendo" else "Seguir",
            color = if (siguiendo) Color.Black else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (siguiendo) Color.White else Color(0xFF212121))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun HojaArtistas(vm: StreamifyViewModel, c: Cancion, alAbrir: (String) -> Unit) {
    Column(Modifier.padding(bottom = 24.dp)) {
        c.nombresArtistas.forEach { nombre ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { alAbrir(nombre) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FotoArtista(vm.fotoArtista(nombre) ?: c.urlPortada, 58.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    TextoVerificado(nombre, color = Color.White, tamano = 18)
                    Text("Artista", color = Colores.Gris)
                }
                BotonSeguir(vm, nombre)
            }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Portada(c.urlPortada, Modifier.size(58.dp), RoundedCornerShape(6.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.album, color = Color.White, fontSize = 18.sp, maxLines = 1)
                Text(if (c.album == "Sencillo") "Sencillo" else "Álbum", color = Colores.Gris)
            }
            IconButton(onClick = { vm.alternarFavorito(c) }) {
                Icon(
                    if (vm.esFavorita(c)) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                    null,
                    tint = if (vm.esFavorita(c)) Colores.Verde else Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun OpcionFila(titulo: String, icono: ImageVector, color: Color = Color.White, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, tint = color, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(18.dp))
        Text(titulo, color = Color.White, fontSize = 17.sp)
    }
}

@Composable
private fun HojaOpciones(
    vm: StreamifyViewModel,
    c: Cancion,
    conVideo: Boolean,
    alCambiarVideo: () -> Unit,
    alElegir: (String) -> Unit,
    alLetra: () -> Unit,
    alCerrar: () -> Unit
) {
    val ctx = LocalContext.current
    Column(Modifier.padding(bottom = 24.dp)) {
        // Encabezado: portada, título y colaboradores
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { alElegir("artistas") }
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Portada(c.urlPortada, Modifier.size(58.dp), RoundedCornerShape(6.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(c.titulo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                TextoVerificado("${c.artista} • ${c.album}", tamano = 13)
            }
        }
        androidx.compose.material3.HorizontalDivider(color = Color(0xFF333333))

        OpcionFila("Compartir", Icons.Default.Share) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Escucha ${c.titulo} de ${c.artista} en Streamify 🎵\n${c.urlAudio}")
            }
            ctx.startActivity(Intent.createChooser(intent, "Compartir canción"))
            alCerrar()
        }
        OpcionFila("Letra en pantalla completa", Icons.Default.Lyrics) { alLetra() }
        OpcionFila("Agregar a playlist", Icons.AutoMirrored.Filled.PlaylistAdd) { alElegir("playlist") }
        OpcionFila(
            if (vm.esFavorita(c)) "Quitar de Tus me gusta" else "Agregar a Tus me gusta",
            if (vm.esFavorita(c)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            if (vm.esFavorita(c)) Colores.Verde else Color.White
        ) { vm.alternarFavorito(c) }
        OpcionFila("Agregar a la cola", Icons.AutoMirrored.Filled.PlaylistAdd) { vm.agregarACola(c); alCerrar() }
        OpcionFila("Ir a fila", Icons.AutoMirrored.Filled.QueueMusic) { alElegir("cola") }
        OpcionFila("Ver artistas", Icons.Default.People) { alElegir("artistas") }
        if (c.tieneVideo) {
            OpcionFila(if (conVideo) "Ver foto" else "Ver video", if (conVideo) Icons.Default.Photo else Icons.Default.Movie) { alCambiarVideo() }
        }
    }
}

@Composable
private fun HojaPlaylists(vm: StreamifyViewModel, c: Cancion) {
    var pidiendo by remember { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Agregar a playlist", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
        TextButton(onClick = { pidiendo = true }, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text("+ Nueva playlist", color = Colores.Verde, fontWeight = FontWeight.Bold)
        }
        vm.playlists.forEach { p ->
            val dentro = vm.estaEnPlaylist(c, p.id)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.alternarEnPlaylist(c, p.id) }
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortadaPlaylist(p, 48)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.nombre, color = Color.White, maxLines = 1)
                    Text("${p.canciones.size} canciones", color = Colores.Gris, fontSize = 12.sp)
                }
                Icon(
                    if (dentro) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                    null,
                    tint = if (dentro) Colores.Verde else Colores.Gris
                )
            }
        }
    }
    if (pidiendo) {
        DialogoNombre("Nueva playlist", "Crear", alCancelar = { pidiendo = false }) {
            val p = vm.crearPlaylist(it)
            vm.alternarEnPlaylist(c, p.id)
            pidiendo = false
        }
    }
}

@Composable
private fun HojaCola(vm: StreamifyViewModel) {
    val siguientes = vm.siguientesEnCola
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Sonando ahora", color = Colores.Gris, modifier = Modifier.padding(horizontal = 16.dp))
        vm.cancionActual?.let { FilaCancion(it, sonando = true, alTocar = {}) }
        Text("Siguientes", color = Colores.Gris, modifier = Modifier.padding(16.dp))
        if (siguientes.isEmpty()) Vacio("No hay más canciones en la fila.")
        Box(Modifier.heightIn(max = 420.dp)) {
            LazyColumn {
                items(siguientes) { s -> FilaCancion(s, alTocar = { vm.reproducir(s, vm.cola.toList()) }) }
            }
        }
    }
}
