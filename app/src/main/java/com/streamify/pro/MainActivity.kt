package com.streamify.pro

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaStreamify {
                StreamifyApp()
            }
        }
    }
}

/** Pantallas que se abren encima de las pestañas */
sealed class Detalle {
    data class PerfilArtista(val nombre: String) : Detalle()
    data class VerPlaylist(val id: String) : Detalle()
    data object MeGusta : Detalle()
    data object TuTop : Detalle()
    data object Recientes : Detalle()
}

@Composable
fun StreamifyApp(vm: StreamifyViewModel = viewModel()) {

    // Permiso de notificaciones (para los controles de música en Android 13+)
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val pila = remember { mutableStateListOf<Detalle>() }
    var reproductorAbierto by remember { mutableStateOf(false) }

    fun abrir(d: Detalle) { pila.add(d) }

    BackHandler(enabled = reproductorAbierto || pila.isNotEmpty()) {
        if (reproductorAbierto) reproductorAbierto = false
        else pila.removeAt(pila.lastIndex)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
    ) {
        Column(Modifier.fillMaxSize()) {

            Box(
                Modifier
                    .weight(1f)
                    .statusBarsPadding()
            ) {
                val detalle = pila.lastOrNull()
                if (detalle != null) {
                    when (detalle) {
                        is Detalle.PerfilArtista -> PantallaArtista(vm, detalle.nombre, ::abrir) { pila.removeAt(pila.lastIndex) }
                        is Detalle.VerPlaylist -> PantallaPlaylist(vm, detalle.id) { pila.removeAt(pila.lastIndex) }
                        Detalle.MeGusta -> PantallaMeGusta(vm) { pila.removeAt(pila.lastIndex) }
                        Detalle.TuTop -> PantallaTuTop(vm) { pila.removeAt(pila.lastIndex) }
                        Detalle.Recientes -> PantallaRecientes(vm) { pila.removeAt(pila.lastIndex) }
                    }
                } else {
                    when (pestana) {
                        0 -> PantallaInicio(vm, ::abrir)
                        1 -> PantallaBuscar(vm, ::abrir)
                        2 -> PantallaBiblioteca(vm, ::abrir)
                        3 -> PantallaPremium(vm)
                        else -> PantallaCuenta(vm, ::abrir)
                    }
                }
            }

            // MINI REPRODUCTOR
            if (vm.cancionActual != null) {
                MiniReproductor(vm) { reproductorAbierto = true }
            }

            // PESTAÑAS DE ABAJO
            NavigationBar(
                containerColor = Color(0xFF0D0D0D),
                modifier = Modifier.navigationBarsPadding()
            ) {
                val items = listOf(
                    Triple("Inicio", Icons.Default.Home, 0),
                    Triple("Buscar", Icons.Default.Search, 1),
                    Triple("Tu biblioteca", Icons.Default.LibraryMusic, 2),
                    Triple(if (vm.plan == "Familiar") "Familiar" else "Premium", Icons.Default.WorkspacePremium, 3),
                    Triple("Mi cuenta", Icons.Default.Person, 4)
                )
                items.forEach { (titulo, icono, i) ->
                    NavigationBarItem(
                        selected = pestana == i && pila.isEmpty(),
                        onClick = {
                            pila.clear()
                            pestana = i
                        },
                        icon = { Icon(icono, contentDescription = titulo) },
                        label = { Text(titulo, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Colores.Verde,
                            selectedTextColor = Colores.Verde,
                            indicatorColor = Color(0xFF1F1F1F),
                            unselectedIconColor = Color.White,
                            unselectedTextColor = Color.White
                        )
                    )
                }
            }
        }

        // REPRODUCTOR COMPLETO (sube desde abajo)
        AnimatedVisibility(
            visible = reproductorAbierto,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            ReproductorCompleto(
                vm = vm,
                alCerrar = { reproductorAbierto = false },
                alAbrirArtista = { nombre ->
                    reproductorAbierto = false
                    abrir(Detalle.PerfilArtista(nombre))
                }
            )
        }
    }
}
