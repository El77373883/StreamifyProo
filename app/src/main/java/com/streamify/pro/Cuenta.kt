package com.streamify.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// MARK: - PREMIUM

private data class InfoPlan(val nombre: String, val precio: String, val color: Color, val beneficios: List<String>)

private val planes = listOf(
    InfoPlan(
        "Gratis", "$0", Color(0xFF3A3A3A),
        listOf("Hasta 30 canciones descargables", "16 next (se reinician hasta mañana)", "Calidad de audio estándar", "Incluye anuncios")
    ),
    InfoPlan(
        "Premium", "Plan individual", Colores.Verde,
        listOf("Descargas ilimitadas", "Next ilimitados", "Elige tu calidad de audio", "Sin anuncios", "Personalización completa de letras", "Insignia Premium en tu perfil")
    ),
    InfoPlan(
        "Familiar", "Hasta 6 cuentas", Color(0xFF8C5BF2),
        listOf("Todo lo incluido en Premium", "Hasta 6 miembros en familia", "Descargas y next ilimitados", "Sin anuncios y opciones completas", "Insignia Familiar en tu perfil")
    )
)

@Composable
fun PantallaPremium(vm: StreamifyViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(if (vm.plan == "Familiar") "Familiar" else "Premium", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Tu plan actual: ${vm.plan}", color = Colores.Gris, modifier = Modifier.padding(bottom = 16.dp))

        planes.forEach { p ->
            val activo = vm.plan == p.nombre
            Column(
                Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(p.color.copy(alpha = 0.55f), Color(0xFF181818))))
                    .border(2.dp, if (activo) Colores.Verde else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable { vm.cambiarPlan(p.nombre) }
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.nombre, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(p.precio, color = Color.White.copy(alpha = 0.75f))
                    }
                    if (activo) {
                        Text(
                            "TU PLAN",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Colores.Verde)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                p.beneficios.forEach { b ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = Colores.Verde, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(b, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

// MARK: - MI CUENTA

@Composable
fun PantallaCuenta(vm: StreamifyViewModel, abrir: (Detalle) -> Unit) {
    var editando by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Mi cuenta", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Colores.Tarjeta)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(vm.nombreUsuario, 64.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(vm.nombreUsuario, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Plan ${vm.plan}", color = Colores.Gris)
            }
            IconButton(onClick = { editando = true }) {
                Icon(Icons.Default.Edit, null, tint = Color.White)
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth()) {
            Dato("${vm.totalReproducciones}", "Reproducciones", Modifier.weight(1f))
            Dato("${vm.favoritos.size}", "Me gusta", Modifier.weight(1f))
            Dato("${vm.playlists.size}", "Playlists", Modifier.weight(1f))
            Dato("${vm.siguiendo.size}", "Siguiendo", Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        Opcion("Tu top y estadísticas", Icons.Default.ShowChart) { abrir(Detalle.TuTop) }
        Opcion("Tus me gusta", Icons.Default.Favorite) { abrir(Detalle.MeGusta) }
        Opcion("Recientes", Icons.Default.History) { abrir(Detalle.Recientes) }
        Opcion("Actualizar canciones", Icons.Default.CheckCircle) { vm.recargarCatalogo() }

        Spacer(Modifier.height(30.dp))
        Text(
            "Streamify para Android • ${vm.catalogo.size} canciones",
            color = Colores.Gris,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (editando) {
        DialogoNombre("Tu nombre", "Guardar", inicial = vm.nombreUsuario, alCancelar = { editando = false }) {
            vm.cambiarNombre(it)
            editando = false
        }
    }
}

@Composable
private fun Dato(numero: String, texto: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(numero, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(texto, color = Colores.Gris, fontSize = 11.sp)
    }
}

@Composable
private fun Opcion(titulo: String, icono: androidx.compose.ui.graphics.vector.ImageVector, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, tint = Color.White)
        Spacer(Modifier.width(16.dp))
        Text(titulo, color = Color.White, fontSize = 17.sp)
    }
}
