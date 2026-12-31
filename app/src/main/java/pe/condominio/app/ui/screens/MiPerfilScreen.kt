package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.AvatarPerfil
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun MiPerfilScreen(sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    var nombre by rememberSaveable(sesion.id) { mutableStateOf(sesion.nombre) }
    var telefono by rememberSaveable(sesion.id) { mutableStateOf(sesion.telefono.orEmpty()) }
    var guardando by remember { mutableStateOf(false) }
    var subiendoFoto by remember { mutableStateOf(false) }

    var passActual by rememberSaveable { mutableStateOf("") }
    var passNueva by rememberSaveable { mutableStateOf("") }
    var passRepetir by rememberSaveable { mutableStateOf("") }
    var cambiandoPass by remember { mutableStateOf(false) }

    val picker = rememberFotoPicker(viewModel) { foto ->
        subiendoFoto = true
        viewModel.actualizarFotoPerfil(foto) { ok ->
            subiendoFoto = false
            val mensaje = if (ok) {
                "Foto de perfil actualizada"
            } else {
                "No se pudo actualizar la foto de perfil. Revisa tu conexión."
            }
            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Mi Perfil",
                icono = Icons.Rounded.Person,
                subtitulo = "Actualiza tu foto, tus datos de contacto y tu contraseña.",
            )
        }

        item {
            AppCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AvatarPerfil(
                            nombre = sesion.nombre,
                            fotoArchivo = sesion.fotoArchivo,
                            version = sesion.fotoVersion,
                            tamano = 104.dp,
                            borde = Primario.copy(alpha = 0.25f),
                        )
                        if (subiendoFoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(34.dp),
                                color = Primario,
                                strokeWidth = 3.dp,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = sesion.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    val rolDepto = buildString {
                        append(sesion.rol.label)
                        sesion.depto?.takeIf { it.isNotBlank() }?.let { append(" · Depto. $it") }
                    }
                    Text(
                        text = rolDepto,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (sesion.email.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = sesion.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    FotoPickerButtons(picker)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "La foto se comprime automáticamente y se guarda de forma privada en tu perfil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        item {
            FormCard("Datos personales") {
                AppTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = "Nombre completo *",
                    placeholder = "Nombres y apellidos",
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = "Teléfono / WhatsApp",
                    placeholder = "Ej. 999 999 999",
                    enabled = !guardando,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = sesion.email,
                    onValueChange = {},
                    label = "Correo electrónico",
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = sesion.depto ?: "Sin departamento",
                    onValueChange = {},
                    label = "Departamento",
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tu correo, rol y departamento los gestiona administración. " +
                        "Si necesitas corregirlos, contacta a conserjería.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = if (guardando) "Guardando…" else "Guardar cambios",
                    onClick = {
                        val nombreLimpio = nombre.trim()
                        val telefonoLimpio = telefono.trim()
                        if (nombreLimpio.isBlank()) {
                            Toast.makeText(context, "Ingresa tu nombre completo.", Toast.LENGTH_SHORT).show()
                            return@PrimaryButton
                        }
                        if (telefonoLimpio.isNotEmpty() &&
                            !Regex("^[0-9+\\s().-]{6,20}$").matches(telefonoLimpio)
                        ) {
                            Toast.makeText(
                                context,
                                "Ingresa un teléfono válido (solo números y símbolos permitidos).",
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@PrimaryButton
                        }
                        guardando = true
                        viewModel.actualizarPerfil(nombreLimpio, telefonoLimpio) { ok ->
                            guardando = false
                            val mensaje = if (ok) "Datos actualizados" else "No se pudieron guardar los cambios"
                            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !guardando &&
                        nombre.isNotBlank() &&
                        (nombre.trim() != sesion.nombre || telefono.trim() != sesion.telefono.orEmpty()),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            FormCard("Seguridad") {
                Text(
                    text = "Cambia tu contraseña cuando lo necesites. Mínimo 6 caracteres.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = passActual,
                    onValueChange = { passActual = it },
                    label = "Contraseña actual",
                    enabled = !cambiandoPass,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = passNueva,
                    onValueChange = { passNueva = it },
                    label = "Nueva contraseña",
                    enabled = !cambiandoPass,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = passRepetir,
                    onValueChange = { passRepetir = it },
                    label = "Repetir nueva contraseña",
                    enabled = !cambiandoPass,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = if (cambiandoPass) "Actualizando…" else "Cambiar contraseña",
                    onClick = {
                        if (passNueva.length < 6) {
                            Toast.makeText(
                                context,
                                "La contraseña debe tener al menos 6 caracteres.",
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@PrimaryButton
                        }
                        if (passNueva != passRepetir) {
                            Toast.makeText(context, "Las contraseñas no coinciden.", Toast.LENGTH_SHORT).show()
                            return@PrimaryButton
                        }
                        cambiandoPass = true
                        viewModel.cambiarPassword(passActual, passNueva) { error ->
                            cambiandoPass = false
                            if (error == null) {
                                passActual = ""
                                passNueva = ""
                                passRepetir = ""
                                Toast.makeText(context, "Contraseña actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !cambiandoPass &&
                        passActual.isNotBlank() &&
                        passNueva.length >= 6 &&
                        passNueva == passRepetir,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
