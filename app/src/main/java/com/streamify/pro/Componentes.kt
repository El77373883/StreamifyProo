package com.streamify.pro

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

// MARK: - COLORES (los mismos de la app de iPhone)

object Colores {
    val Verde = Color(0xFF1ED760)
    val Fondo = Color.Black
    val Tarjeta = Color(0xFF1C1C1E)
    val Tarjeta2 = Color(0xFF282828)
    val Gris = Color(0xFF9A9AA3)
    val AzulVerificado = Color(0xFF1C9BF0)
}

@Composable
fun TemaStreamify(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Colores.Verde,
            onPrimary = Color.Black,
            background = Colores.Fondo,
            surface = Colores.Fondo,
            surfaceVariant = Colores.Tarjeta,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        content = contenido
    )
}

// MARK: - PORTADA

@Composable
fun Portada(
    url: String?,
    modifier: Modifier = Modifier,
    forma: Shape = RoundedCornerShape(8.dp),
    icono: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.MusicNote
) {
    SubcomposeAsyncImage(
        model = url?.takeIf { it.isNotBlank() },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(forma),
        loading = { Relleno(icono) },
        error = { Relleno(icono) }
    )
}

@Composable
private fun Relleno(icono: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Colores.Tarjeta2),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, null, tint = Colores.Gris)
    }
}

@Composable
fun FotoArtista(url: String?, tamano: Dp) {
    Portada(url, Modifier.size(tamano), CircleShape, Icons.Default.Person)
}

// MARK: - INSIGNIA DE VERIFICADO (azul, como Spotify)

@Composable
fun InsigniaVerificado(tamano: Dp = 16.dp) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(tamano * 0.6f)
                .background(Color.White, CircleShape)
        )
        Icon(
            Icons.Default.Verified,
            contentDescription = "Verificado",
            tint = Colores.AzulVerificado,
            modifier = Modifier.size(tamano)
        )
    }
}

/** Nombre del artista con la insignia de verificado al lado */
@Composable
fun TextoVerificado(
    nombre: String,
    modifier: Modifier = Modifier,
    color: Color = Colores.Gris,
    tamano: Int = 14,
    negrita: Boolean = false
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            nombre,
            color = color,
            fontSize = tamano.sp,
            fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (nombre.isNotBlank()) {
            Spacer(Modifier.width(4.dp))
            InsigniaVerificado((tamano + 2).dp)
        }
    }
}

/** Texto que se mueve solo si es largo (títulos largos, como Spotify) */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TextoMarquesina(
    texto: String,
    estilo: TextStyle,
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Text(
        texto,
        style = estilo,
        color = color,
        maxLines = 1,
        modifier = modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
    )
}

// MARK: - FILA DE CANCIÓN

@Composable
fun FilaCancion(
    cancion: Cancion,
    sonando: Boolean = false,
    detalle: String? = null,
    alTocar: () -> Unit,
    accion: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Portada(cancion.urlPortada, Modifier.size(54.dp), RoundedCornerShape(6.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                cancion.titulo,
                color = if (sonando) Colores.Verde else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (detalle != null) {
                Text(detalle, color = Colores.Gris, fontSize = 13.sp, maxLines = 1)
            } else {
                TextoVerificado(cancion.artista, tamano = 13)
            }
        }
        accion?.invoke()
    }
}

// MARK: - TÍTULO DE SECCIÓN

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

// MARK: - CHIP (botones redondos de arriba)

@Composable
fun Chip(texto: String, activo: Boolean, alTocar: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (activo) Colores.Verde else Color(0xFF2A2A2A))
            .clickable(onClick = alTocar)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            texto,
            color = if (activo) Color.Black else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** Avatar redondo con la inicial del nombre */
@Composable
fun Avatar(nombre: String, tamano: Dp) {
    Box(
        Modifier
            .size(tamano)
            .background(Color(0xFFF26B3A), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            nombre.trim().take(1).uppercase().ifBlank { "S" },
            color = Color.Black,
            fontSize = (tamano.value * 0.45f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun Vacio(texto: String) {
    Text(
        texto,
        color = Colores.Gris,
        fontSize = 14.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

val espacioEntre = Arrangement.spacedBy(8.dp)
