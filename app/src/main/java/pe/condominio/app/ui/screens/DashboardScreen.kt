package pe.condominio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.KpiCard
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun DashboardScreen(data: AppData, sesion: Usuario) {
    val kpis: List<Pair<String, Int>> = if (sesion.rol == Rol.PROPIETARIO) {
        listOf(
            "Mis paquetes por recoger" to data.paquetes.count {
                it.depto == sesion.depto && it.estado == EstadoPaquete.RECIBIDO
            },
            "Mis cuotas pendientes" to data.gastos.count {
                it.depto == sesion.depto && it.estado == EstadoGasto.PENDIENTE
            },
            "Mis reservas" to data.reservas.count { it.depto == sesion.depto },
            "Anuncios" to data.anuncios.size,
        )
    } else {
        listOf(
            "Paquetes por recoger" to data.paquetes.count { it.estado == EstadoPaquete.RECIBIDO },
            "Cuotas pendientes" to data.gastos.count { it.estado == EstadoGasto.PENDIENTE },
            "Reservas pendientes" to data.reservas.count { it.estado == EstadoReserva.PENDIENTE },
            "Incidencias abiertas" to data.incidencias.count { it.estado == EstadoIncidencia.ABIERTA },
        )
    }

    val ultimosAnuncios = data.anuncios.sortedByDescending { it.id }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Panel de control",
                subtitulo = "Bienvenido/a, ${sesion.nombre} · Rol: ${sesion.rol.label}",
            )
        }

        items(kpis.chunked(2).size) { indice ->
            val fila = kpis.chunked(2)[indice]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                fila.forEach { (titulo, valor) ->
                    KpiCard(titulo = titulo, valor = valor, modifier = Modifier.weight(1f))
                }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item {
            AppCard {
                Text(
                    text = "Últimos anuncios",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                if (ultimosAnuncios.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    EmptyState("Sin anuncios.")
                } else {
                    ultimosAnuncios.forEachIndexed { indice, anuncio ->
                        if (indice > 0) {
                            HorizontalDivider(
                                color = Borde,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            text = "📌 ${anuncio.titulo}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = anuncio.fecha,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = anuncio.texto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                        )
                    }
                }
            }
        }
    }
}
