package pe.condominio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun UsuariosScreen(data: AppData, @Suppress("UNUSED_PARAMETER") sesion: Usuario) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Usuarios y departamentos",
                subtitulo = "Vista de solo lectura de cuentas y unidades del edificio.",
            )
        }

        item {
            AppCard {
                Text(
                    text = "Usuarios",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                data.usuarios.forEachIndexed { indice, usuario ->
                    if (indice > 0) {
                        HorizontalDivider(
                            color = Borde,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = usuario.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = usuario.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                            if (usuario.depto != null) {
                                Text(
                                    text = "Depto. ${usuario.depto}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                )
                            }
                        }
                        RoleBadge(usuario.rol.label)
                    }
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "Departamentos",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                data.departamentos.forEachIndexed { indice, departamento ->
                    if (indice > 0) {
                        HorizontalDivider(
                            color = Borde,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Depto. ${departamento.numero}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = departamento.propietario,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                        StatusPill(
                            texto = if (departamento.ocupado) "Ocupado" else "Desocupado",
                            tipo = if (departamento.ocupado) EstadoPill.OK else EstadoPill.NEUTRAL,
                        )
                    }
                }
            }
        }
    }
}
