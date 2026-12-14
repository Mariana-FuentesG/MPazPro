package cl.duoc.mpazpro.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.R

/**
 * Logo propio del equipo (libro abierto con una línea de color por asignatura y estrella de logro, res/drawable/ic_launcher_foreground.xml)
 * sobre el color de marca. Es el mismo diseño del ícono de la app.
 * Con [animado] entra con un pequeño "rebote".
 */
@Composable
fun LogoMPaz(tamano: Dp = 112.dp, animado: Boolean = false, modifier: Modifier = Modifier) {
    val escala = remember { Animatable(if (animado) 0.6f else 1f) }
    if (animado) {
        LaunchedEffect(Unit) { escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    }
    Box(
        modifier.size(tamano).scale(escala.value).clip(CircleShape).background(colorResource(R.color.ic_fondo)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = "Logo de MPAZ PRO 2.º",
            modifier = Modifier.size(tamano * 1.4f), // el dibujo tiene margen de ícono adaptativo
        )
    }
}
