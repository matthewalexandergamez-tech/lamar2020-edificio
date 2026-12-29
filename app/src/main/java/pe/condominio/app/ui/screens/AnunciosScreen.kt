package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedePublicarAnuncios
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun AnunciosScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esAdmin = sesion.rol.puedePublicarAnuncios()
    val anuncios = data.anuncios.sortedByDescending { it.id }

    var titulo by rememberSaveable { mutableStateOf("") }
    var texto by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Anuncios",
                icono = Icons.Rounded.Campaign,
                subtitulo = "Comunicados de la administración.",
            )
        }

        if (esAdmin) {
            item {
                FormCard("Nuevo anuncio") {
                    AppTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = "Título",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        label = "Texto",
                        singleLine = false,
                        minLines = 3,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Publicar anuncio",
                        onClick = {
                            viewModel.publicarAnuncio(titulo, texto) { ok ->
                                if (ok) {
                                    titulo = ""
                                    texto = ""
                                    Toast.makeText(context, "Anuncio publicado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo publicar el anuncio", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = titulo.isNotBlank() && texto.isNotBlank(),
                    )
                }
            }
        }

        if (anuncios.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Sin anuncios.", icono = Icons.Rounded.Campaign)
                }
            }
        }

        items(anuncios, key = { it.id }) { anuncio ->
            AppCard {
                Text(
                    text = "📌 ${anuncio.titulo}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${anuncio.fecha} · ${anuncio.autor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = anuncio.texto,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoPrincipal,
                )
            }
        }
    }
}
