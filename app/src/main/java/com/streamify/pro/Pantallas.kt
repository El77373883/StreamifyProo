package com.streamify.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

// MARK: - INICIO

@Composable
fun PantallaInicio(vm: StreamifyViewModel, abrir: (Detalle) -> Unit) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var filtro by rememberSaveable { mutableStateOf("Todas") }
    var pidiendoPlaylist by remember { mutableStateOf(false) }

    val saludo = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 0..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            MenuLateral(vm) { accion ->
                scope.launch { drawer.close() }
                when (accion) {
                    "top" -> abrir(Detalle.TuTop)
                    "recientes" -> abrir(Detalle.Recientes)
                    "megusta" -> abrir(Detalle.MeGusta)
                    "playlist" -> pidiendoPlaylist = true
                }
            }
        }
    ) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .background(Colores.Fondo),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // BARRA DE ARRIBA: avatar + chips (como Spotify)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Box(Modifier.clickable { scope.launch { drawer.open() } }) {
                            Avatar(vm.nombreUsuario, 36.dp)
                        }
                    }
                    items(listOf("Todas", "Playlists", "Tu top", "Me gusta")) { f ->
                        Chip(f, filtro == f) { filtro = f }
                    }
                }
            }

            when (filtro) {
                "Playlists" -> {
                    item { TituloSeccion("Tus playlists") }
                    item {
                        FilaAccion("Crear playlist", Icons.Default.Add) { pidiendoPlaylist = true }
                    }
                    items(vm.playlists) { p ->
                        FilaPlaylist(p) { abrir(Detalle.VerPlaylist(p.id)) }
                    }
                }

                "Tu top" -> {
                    item { TituloSeccion("Tu top") }
                    val top = vm.topCanciones()
                    if (top.isEmpty()) item { Vacio("Escucha canciones y aquí verás tu top.") }
                    itemsIndexed(top) { i, e ->
                        FilaTop(i + 1, e.cancion, if (e.veces == 1) "1 reproducción" else "${e.veces} reproducciones", vm.cancionActual?.clave == e.cancion.clave) {
                            vm.reproducir(e.cancion, top.map { it.cancion })
                        }
                    }
                }

                "Me gusta" -> {
                    item { TituloSeccion("Tus me gusta") }
                    if (vm.favoritos.isEmpty()) item { Vacio("Toca ♡ en una canción para agregarla aquí.") }
                    items(vm.favoritos.toList()) { c ->
                        FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, vm.favoritos.toList()) })
                    }
                }

                else -> {
                    item {
                        Text(
                            saludo,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }

                    // ACCESOS RÁPIDOS
                    item {
                        val accesos = (vm.recientes.take(7) +
                            vm.catalogo.filter { c -> vm.recientes.none { it.clave == c.clave } })
                            .take(7)
                        Column(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // null = la tarjeta de "Tus me gusta"
                            val celdas: List<Cancion?> = listOf<Cancion?>(null) + accesos
                            celdas.chunked(2).forEach { fila ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    fila.forEach { c ->
                                        Box(Modifier.weight(1f)) {
                                            if (c == null) {
                                                AccesoRapido("Tus me gusta", sonando = false, imagen = {
                                                    Box(
                                                        Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.linearGradient(
                                                                    listOf(Color(0xFF4521F2), Color(0xFF8CBFD9))
                                                                )
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Default.Favorite, null, tint = Color.White)
                                                    }
                                                }) { abrir(Detalle.MeGusta) }
                                            } else {
                                                AccesoRapido(
                                                    c.titulo,
                                                    sonando = vm.cancionActual?.clave == c.clave,
                                                    imagen = { Portada(c.urlPortada, Modifier.fillMaxSize(), RoundedCornerShape(0.dp)) }
                                                ) { vm.reproducir(c, accesos) }
                                            }
                                        }
                                    }
                                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // SUGERENCIAS PARA TI
                    val sugeridas = vm.sugerencias()
                    if (sugeridas.isNotEmpty()) {
                        item { TituloSeccion("Sugerencias para ti") }
                        item {
                            Text(
                                if (vm.recientes.isEmpty() && vm.favoritos.isEmpty())
                                    "Escucha y dale me gusta a canciones para mejorar tus sugerencias"
                                else "Basado en lo que escuchas, te gusta y buscas",
                                color = Colores.Gris,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(sugeridas) { c -> TarjetaCancion(c, 145) { vm.reproducir(c, sugeridas) } }
                            }
                        }
                    }

                    // RECOMENDACIONES
                    item { TituloSeccion("Tus recomendaciones") }
                    if (vm.catalogo.isEmpty()) {
                        item {
                            Vacio(if (vm.cargandoCatalogo) "Cargando tu música..." else "No se pudo cargar. Revisa tu internet.")
                        }
                    }
                    items(vm.catalogo.chunked(2)) { par ->
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            par.forEach { c ->
                                Box(Modifier.weight(1f)) { TarjetaCancion(c, null) { vm.reproducir(c, vm.catalogo) } }
                            }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (pidiendoPlaylist) {
        DialogoNombre("Nueva playlist", "Crear", alCancelar = { pidiendoPlaylist = false }) { nombre ->
            vm.crearPlaylist(nombre)
            pidiendoPlaylist = false
            filtro = "Playlists"
        }
    }
}

@Composable
fun AccesoRapido(titulo: String, sonando: Boolean, imagen: @Composable () -> Unit, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF2A2A2A))
            .clickable(onClick = alTocar),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(56.dp)) { imagen() }
        Spacer(Modifier.width(10.dp))
        Text(
            titulo,
            color = if (sonando) Colores.Verde else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp)
        )
    }
}

@Composable
fun TarjetaCancion(c: Cancion, ancho: Int?, alTocar: () -> Unit) {
    Column(
        (if (ancho != null) Modifier.width(ancho.dp) else Modifier.fillMaxWidth())
            .clickable(onClick = alTocar)
    ) {
        Portada(c.urlPortada, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(10.dp))
        Spacer(Modifier.height(8.dp))
        Text(c.titulo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextoVerificado(c.artista, tamano = 13)
    }
}

// MARK: - MENÚ LATERAL (al tocar tu foto)

@Composable
fun MenuLateral(vm: StreamifyViewModel, alElegir: (String) -> Unit) {
    ModalDrawerSheet(drawerContainerColor = Color(0xFF1C1C1C)) {
        Row(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF2A2A2A))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(vm.nombreUsuario, 60.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(vm.nombreUsuario, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (vm.esPremium) {
                    Text(
                        "👑 ${vm.plan.uppercase()}",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFD866))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        ItemMenu("Tu plan", Icons.Default.WorkspacePremium, etiqueta = vm.plan) { }
        ItemMenu("Tu top y estadísticas", Icons.Default.ShowChart) { alElegir("top") }
        ItemMenu("Recientes", Icons.Default.History) { alElegir("recientes") }
        ItemMenu("Tus me gusta", Icons.Default.Favorite) { alElegir("megusta") }
        ItemMenu("Crear playlist", Icons.Default.Add) { alElegir("playlist") }

        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Resumen("${vm.totalReproducciones}", "Reproducciones")
            Resumen("${vm.favoritos.size}", "Me gusta")
            Resumen("${vm.playlists.size}", "Playlists")
        }
    }
}

@Composable
private fun ItemMenu(titulo: String, icono: ImageVector, etiqueta: String? = null, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, tint = Color.White, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(18.dp))
        Text(titulo, color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
        if (etiqueta != null) {
            Text(
                etiqueta,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Colores.Verde)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun Resumen(numero: String, texto: String) {
    Column {
        Text(numero, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(texto, color = Colores.Gris, fontSize = 11.sp)
    }
}

// MARK: - BUSCAR

@Composable
fun PantallaBuscar(vm: StreamifyViewModel, abrir: (Detalle) -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    val (canciones, artistas, relacionadas) = remember(texto, vm.catalogo) { vm.buscar(texto) }

    // Guarda lo que buscas (para tus sugerencias)
    LaunchedEffect(texto) {
        delay(1200)
        if (canciones.isNotEmpty() || artistas.isNotEmpty()) vm.registrarBusqueda(texto)
    }

    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item {
            Text("Buscar", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }
        item {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text("¿Qué quieres escuchar?", color = Color.DarkGray) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Black) },
                trailingIcon = {
                    if (texto.isNotEmpty()) IconButton(onClick = { texto = "" }) {
                        Icon(Icons.Default.Clear, null, tint = Color.Black)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        if (texto.isBlank()) {
            // Sin búsqueda: todos los artistas
            item { TituloSeccion("Artistas") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(vm.todosLosArtistas) { a -> TarjetaArtista(a) { abrir(Detalle.PerfilArtista(a.nombre)) } }
                }
            }
            item { TituloSeccion("Todas las canciones") }
            items(vm.catalogo) { c ->
                FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, vm.catalogo) })
            }
        } else {
            if (artistas.isNotEmpty()) {
                item { TituloSeccion("Artistas") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(artistas) { a -> TarjetaArtista(a) { abrir(Detalle.PerfilArtista(a.nombre)) } }
                    }
                }
            }
            if (canciones.isNotEmpty()) {
                item { TituloSeccion("Canciones") }
                items(canciones) { c ->
                    FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, canciones) },
                        accion = { Icon(Icons.Default.PlayCircle, null, tint = Colores.Verde, modifier = Modifier.size(32.dp)) })
                }
            }
            if (relacionadas.isNotEmpty()) {
                item { TituloSeccion("Relacionadas") }
                items(relacionadas) { c ->
                    FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, relacionadas) })
                }
            }
            if (canciones.isEmpty() && artistas.isEmpty()) {
                item { Vacio("No encontramos \"$texto\".") }
            }
        }
    }
}

@Composable
fun TarjetaArtista(a: Artista, alTocar: () -> Unit) {
    Column(
        Modifier
            .width(110.dp)
            .clickable(onClick = alTocar),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FotoArtista(a.imagen, 110.dp)
        Spacer(Modifier.height(8.dp))
        TextoVerificado(a.nombre, color = Color.White, tamano = 13, negrita = true)
        Text("Artista", color = Colores.Gris, fontSize = 12.sp)
    }
}

// MARK: - PERFIL DEL ARTISTA

@Composable
fun PantallaArtista(vm: StreamifyViewModel, nombre: String, abrir: (Detalle) -> Unit, alVolver: () -> Unit) {
    val canciones = vm.cancionesDe(nombre)
    val foto = vm.fotoArtista(nombre) ?: canciones.firstOrNull()?.urlPortada
    val siguiendo = vm.estaSiguiendo(nombre)

    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item {
            Box {
                Portada(foto, Modifier.fillMaxWidth().aspectRatio(1.1f), RoundedCornerShape(0.dp))
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                )
                IconButton(onClick = alVolver, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    TextoVerificado(nombre, color = Color.White, tamano = 34, negrita = true)
                    Text("${canciones.size} canciones", color = Colores.Gris)
                }
            }
        }
        item {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { vm.alternarSeguir(nombre) }) {
                    Text(if (siguiendo) "Siguiendo" else "Seguir", color = Color.White)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { canciones.firstOrNull()?.let { vm.reproducir(it, canciones) } },
                    modifier = Modifier.size(56.dp).background(Colores.Verde, CircleShape)
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(32.dp))
                }
            }
        }
        item { TituloSeccion("Populares") }
        itemsIndexed(canciones) { i, c ->
            FilaTop(i + 1, c, c.artista, vm.cancionActual?.clave == c.clave) { vm.reproducir(c, canciones) }
        }
    }
}

// MARK: - TU BIBLIOTECA

@Composable
fun PantallaBiblioteca(vm: StreamifyViewModel, abrir: (Detalle) -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    var pidiendoPlaylist by remember { mutableStateOf(false) }
    val t = texto.trim().normalizado()
    fun coincide(c: Cancion) = t.isEmpty() || c.titulo.normalizado().contains(t) || c.artista.normalizado().contains(t)

    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item {
            Text("Tu biblioteca", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }
        item {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text("Buscar en tu biblioteca") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
        }

        if (t.isEmpty()) {
            item { TituloSeccion("Tus playlists") }
            item { FilaAccion("Nueva playlist", Icons.Default.Add) { pidiendoPlaylist = true } }
            items(vm.playlists) { p -> FilaPlaylist(p) { abrir(Detalle.VerPlaylist(p.id)) } }
            item {
                FilaAccion("Tus me gusta (${vm.favoritos.size})", Icons.Default.Favorite) { abrir(Detalle.MeGusta) }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                TituloSeccion("Recientes", Modifier.weight(1f))
                if (vm.recientes.isNotEmpty() && t.isEmpty()) {
                    TextButton(onClick = { vm.borrarRecientes() }) { Text("Borrar", color = Colores.Verde) }
                }
            }
        }
        val rec = vm.recientes.filter(::coincide)
        if (rec.isEmpty()) item { Vacio("Aquí aparecerán las canciones que escuches.") }
        items(rec) { c -> FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, rec) }) }

        if (t.isNotEmpty()) {
            val fav = vm.favoritos.filter(::coincide)
            if (fav.isNotEmpty()) {
                item { TituloSeccion("Tus me gusta") }
                items(fav) { c -> FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, fav) }) }
            }
        }
    }

    if (pidiendoPlaylist) {
        DialogoNombre("Nueva playlist", "Crear", alCancelar = { pidiendoPlaylist = false }) {
            vm.crearPlaylist(it)
            pidiendoPlaylist = false
        }
    }
}

@Composable
fun FilaAccion(titulo: String, icono: ImageVector, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(54.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2A2A2A)),
            contentAlignment = Alignment.Center
        ) { Icon(icono, null, tint = Colores.Verde) }
        Spacer(Modifier.width(12.dp))
        Text(titulo, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PortadaPlaylist(p: Playlist, tamano: Int) {
    val portadas = p.canciones.take(4).map { it.urlPortada }
    Box(Modifier.size(tamano.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2A2A2A))) {
        if (portadas.size >= 4) {
            Column {
                Row { Portada(portadas[0], Modifier.size((tamano / 2).dp), RoundedCornerShape(0.dp)); Portada(portadas[1], Modifier.size((tamano / 2).dp), RoundedCornerShape(0.dp)) }
                Row { Portada(portadas[2], Modifier.size((tamano / 2).dp), RoundedCornerShape(0.dp)); Portada(portadas[3], Modifier.size((tamano / 2).dp), RoundedCornerShape(0.dp)) }
            }
        } else if (portadas.isNotEmpty()) {
            Portada(portadas[0], Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
        }
    }
}

@Composable
fun FilaPlaylist(p: Playlist, alTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = alTocar).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PortadaPlaylist(p, 54)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(p.nombre, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("Playlist • ${p.canciones.size} canciones", color = Colores.Gris, fontSize = 13.sp)
        }
    }
}

@Composable
fun FilaTop(puesto: Int, c: Cancion, detalle: String, sonando: Boolean, alTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = alTocar).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$puesto",
            color = if (puesto <= 3) Colores.Verde else Colores.Gris,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(30.dp)
        )
        Portada(c.urlPortada, Modifier.size(52.dp), RoundedCornerShape(6.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c.titulo, color = if (sonando) Colores.Verde else Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detalle, color = Colores.Gris, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// MARK: - PANTALLAS DE DETALLE

@Composable
private fun EncabezadoDetalle(titulo: String, alVolver: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
        Text(titulo, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PantallaPlaylist(vm: StreamifyViewModel, id: String, alVolver: () -> Unit) {
    val p = vm.playlists.firstOrNull { it.id == id }
    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item { EncabezadoDetalle(p?.nombre ?: "Playlist", alVolver) }
        if (p == null) return@LazyColumn
        item {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PortadaPlaylist(p, 190)
                Spacer(Modifier.height(12.dp))
                Text(p.nombre, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("${p.canciones.size} canciones", color = Colores.Gris)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (p.canciones.isNotEmpty()) {
                        Button(
                            onClick = { vm.reproducir(p.canciones.first(), p.canciones) },
                            colors = ButtonDefaults.buttonColors(containerColor = Colores.Verde, contentColor = Color.Black)
                        ) { Icon(Icons.Default.PlayArrow, null); Text("Reproducir") }
                    }
                    OutlinedButton(onClick = { vm.borrarPlaylist(id); alVolver() }) {
                        Icon(Icons.Default.Delete, null, tint = Color.White); Text("Eliminar", color = Color.White)
                    }
                }
            }
        }
        if (p.canciones.isEmpty()) item { Vacio("Agrega canciones desde los 3 puntos ⋮ del reproductor.") }
        items(p.canciones) { c ->
            FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, p.canciones) },
                accion = {
                    IconButton(onClick = { vm.alternarEnPlaylist(c, id) }) { Icon(Icons.Default.Clear, null, tint = Colores.Gris) }
                })
        }
    }
}

@Composable
fun PantallaMeGusta(vm: StreamifyViewModel, alVolver: () -> Unit) {
    val lista = vm.favoritos.toList()
    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item { EncabezadoDetalle("Tus me gusta", alVolver) }
        if (lista.isEmpty()) item { Vacio("Toca ♡ en una canción para agregarla aquí.") }
        else item {
            Button(
                onClick = { vm.reproducir(lista.first(), lista) },
                colors = ButtonDefaults.buttonColors(containerColor = Colores.Verde, contentColor = Color.Black),
                modifier = Modifier.padding(16.dp)
            ) { Icon(Icons.Default.PlayArrow, null); Text("Reproducir todo") }
        }
        items(lista) { c ->
            FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, lista) },
                accion = { IconButton(onClick = { vm.alternarFavorito(c) }) { Icon(Icons.Default.Favorite, null, tint = Colores.Verde) } })
        }
    }
}

@Composable
fun PantallaRecientes(vm: StreamifyViewModel, alVolver: () -> Unit) {
    val lista = vm.recientes.toList()
    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item { EncabezadoDetalle("Recientes", alVolver) }
        if (lista.isEmpty()) item { Vacio("Aquí aparecerán las canciones que escuches.") }
        items(lista) { c -> FilaCancion(c, vm.cancionActual?.clave == c.clave, alTocar = { vm.reproducir(c, lista) }) }
    }
}

@Composable
fun PantallaTuTop(vm: StreamifyViewModel, alVolver: () -> Unit) {
    var pestana by remember { mutableStateOf(0) }
    val top = vm.topCanciones()
    val artistas = vm.topArtistas()
    val contexto = androidx.compose.ui.platform.LocalContext.current

    LazyColumn(Modifier.fillMaxSize().background(Colores.Fondo)) {
        item { EncabezadoDetalle("Tu top", alVolver) }
        item {
            Text(
                "${vm.totalReproducciones} reproducciones • ${vm.favoritos.size} me gusta",
                color = Colores.Gris,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        item {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Más escuchadas", pestana == 0) { pestana = 0 }
                Chip("Favoritas", pestana == 1) { pestana = 1 }
                Chip("Artistas", pestana == 2) { pestana = 2 }
            }
        }
        item {
            // Compartir tu top como texto (WhatsApp, Instagram, etc.)
            Button(
                onClick = {
                    val lineas = when (pestana) {
                        0 -> top.take(5).mapIndexed { i, e -> "${i + 1}. ${e.cancion.titulo} - ${e.cancion.artista}" }
                        1 -> vm.favoritos.take(5).mapIndexed { i, c -> "${i + 1}. ${c.titulo} - ${c.artista}" }
                        else -> artistas.take(5).mapIndexed { i, a -> "${i + 1}. ${a.first}" }
                    }
                    val txt = "🎵 El top de ${vm.nombreUsuario} en Streamify\n\n" + lineas.joinToString("\n")
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, txt)
                    }
                    contexto.startActivity(android.content.Intent.createChooser(intent, "Compartir mi top"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = Colores.Verde, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) { Text("Compartir mi top", fontWeight = FontWeight.Bold) }
        }
        when (pestana) {
            0 -> {
                if (top.isEmpty()) item { Vacio("Escucha canciones y aquí verás tu top.") }
                itemsIndexed(top) { i, e ->
                    FilaTop(i + 1, e.cancion, if (e.veces == 1) "1 reproducción" else "${e.veces} reproducciones", vm.cancionActual?.clave == e.cancion.clave) {
                        vm.reproducir(e.cancion, top.map { it.cancion })
                    }
                }
            }
            1 -> {
                val fav = vm.favoritos.toList()
                if (fav.isEmpty()) item { Vacio("Dale me gusta a canciones y aparecerán aquí.") }
                itemsIndexed(fav) { i, c -> FilaTop(i + 1, c, c.artista, vm.cancionActual?.clave == c.clave) { vm.reproducir(c, fav) } }
            }
            else -> {
                if (artistas.isEmpty()) item { Vacio("Escucha canciones y aquí verás tus artistas.") }
                itemsIndexed(artistas) { i, a ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", color = if (i < 3) Colores.Verde else Colores.Gris, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                        FotoArtista(a.third, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            TextoVerificado(a.first, color = Color.White, tamano = 16, negrita = true)
                            Text(if (a.second == 1) "1 reproducción" else "${a.second} reproducciones", color = Colores.Gris, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - DIÁLOGO PARA ESCRIBIR UN NOMBRE

@Composable
fun DialogoNombre(titulo: String, boton: String, inicial: String = "", alCancelar: () -> Unit, alAceptar: (String) -> Unit) {
    var nombre by remember { mutableStateOf(inicial) }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, singleLine = true, placeholder = { Text("Nombre") })
        },
        confirmButton = { TextButton(onClick = { alAceptar(nombre) }) { Text(boton, color = Colores.Verde) } },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar", color = Color.White) } },
        containerColor = Color(0xFF242424)
    )
}

@Suppress("unused")
private val separador: @Composable () -> Unit = { HorizontalDivider(color = Color(0xFF222222)) }
