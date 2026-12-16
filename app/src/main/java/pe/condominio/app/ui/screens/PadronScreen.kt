package pe.condominio.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.inquilinosVisibles
import pe.condominio.app.domain.puedeCrearUsuarios
import pe.condominio.app.domain.puedeGestionarPadron
import pe.condominio.app.domain.veTodoElEdificio
import pe.condominio.app.domain.vigente
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun PadronScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esStaff = sesion.rol.puedeGestionarPadron()
    val veTodo = sesion.rol.veTodoElEdificio()
    val puedeCrearUsuarios = sesion.rol.puedeCrearUsuarios()
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }
    val visibles = if (veTodo) data.departamentos else data.departamentos.filter { it.numero == sesion.depto }
    val inquilinos = data.inquilinosVisibles(sesion).sortedByDescending { it.id }

    var editNumero by rememberSaveable { mutableStateOf("") }
    var propietario by rememberSaveable { mutableStateOf("") }
    var ocupado by rememberSaveable { mutableStateOf(true) }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var whatsapp by rememberSaveable { mutableStateOf("") }
    var estacionamientos by rememberSaveable { mutableStateOf("0") }
    var numerosEstacionamiento by rememberSaveable { mutableStateOf("") }
    var mascotas by rememberSaveable { mutableStateOf("") }
    var contactoEmergencia by rememberSaveable { mutableStateOf("") }
    var infoAdicional by rememberSaveable { mutableStateOf("") }
    var recomendaciones by rememberSaveable { mutableStateOf("") }

    var inqDepto by rememberSaveable {
        mutableStateOf(if (veTodo) departamentos.firstOrNull() ?: "101" else sesion.depto ?: "")
    }
    var inqNombre by rememberSaveable { mutableStateOf("") }
    var inqEmail by rememberSaveable { mutableStateOf("") }
    var inqPassword by rememberSaveable { mutableStateOf("") }
    var inqTelefono by rememberSaveable { mutableStateOf("") }
    var inqWhatsapp by rememberSaveable { mutableStateOf("") }
    var inqInicio by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var inqFin by rememberSaveable { mutableStateOf(Fechas.hoyMasDias(30)) }
    var inqRecomendaciones by rememberSaveable { mutableStateOf("") }

    var rolManualLabel by rememberSaveable { mutableStateOf(Rol.PROPIETARIO.label) }
    var usuarioNombre by rememberSaveable { mutableStateOf("") }
    var usuarioEmail by rememberSaveable { mutableStateOf("") }
    var usuarioPassword by rememberSaveable { mutableStateOf("") }
    var usuarioDepto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Padrón y residentes",
                subtitulo = when {
                    esStaff -> "Fichas completas de departamentos, propietarios, inquilinos y cuentas."
                    else -> "Datos de tu departamento y control del inquilino temporal."
                },
            )
        }

        if (esStaff) {
            item {
                FormCard(if (editNumero.isBlank()) "Nueva ficha de departamento" else "Editar Depto. $editNumero") {
                    AppTextField(
                        value = editNumero,
                        onValueChange = { editNumero = it },
                        label = "Número de departamento",
                        placeholder = "Ej. 105",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = propietario,
                        onValueChange = { propietario = it },
                        label = "Propietario / residente principal",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Departamento ocupado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = ocupado, onCheckedChange = { ocupado = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    AppTextField(
                        value = correo,
                        onValueChange = { correo = it },
                        label = "Correo (para activar cuenta)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = telefono,
                            onValueChange = { telefono = it },
                            label = "Teléfono",
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = "WhatsApp",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = estacionamientos,
                            onValueChange = { estacionamientos = it },
                            label = "N° estacionamientos",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = numerosEstacionamiento,
                            onValueChange = { numerosEstacionamiento = it },
                            label = "Números (ej. E-01)",
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = mascotas,
                        onValueChange = { mascotas = it },
                        label = "Mascotas",
                        placeholder = "Ej. Sí, 1 gato",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = contactoEmergencia,
                        onValueChange = { contactoEmergencia = it },
                        label = "Contacto de emergencia",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = infoAdicional,
                        onValueChange = { infoAdicional = it },
                        label = "Información adicional",
                        singleLine = false,
                        minLines = 2,
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = recomendaciones,
                        onValueChange = { recomendaciones = it },
                        label = "Recomendaciones para Conserjería",
                        singleLine = false,
                        minLines = 3,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Guardar ficha",
                        onClick = {
                            val ficha = Departamento(
                                numero = editNumero.trim(),
                                propietario = propietario.trim().ifBlank { "—" },
                                ocupado = ocupado,
                                correo = correo.trim(),
                                telefono = telefono.trim(),
                                whatsapp = whatsapp.trim(),
                                estacionamientos = estacionamientos.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                numerosEstacionamiento = numerosEstacionamiento.trim(),
                                mascotas = mascotas.trim(),
                                contactoEmergencia = contactoEmergencia.trim(),
                                infoAdicional = infoAdicional.trim(),
                                recomendacionesConserjeria = recomendaciones.trim(),
                            )
                            viewModel.guardarDepartamento(ficha) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Ficha guardada" else "No se pudo guardar la ficha (revisa el número)",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = editNumero.isNotBlank(),
                    )
                }
            }
        }

        items(visibles, key = { "depto-${it.numero}" }) { depto ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Depto. ${depto.numero}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = depto.propietario,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    StatusPill(
                        texto = if (depto.ocupado) "Ocupado" else "Desocupado",
                        tipo = if (depto.ocupado) EstadoPill.OK else EstadoPill.NEUTRAL,
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (depto.correo.isNotBlank()) DetailRow("Correo", depto.correo)
                if (depto.telefono.isNotBlank()) DetailRow("Teléfono", depto.telefono)
                if (depto.whatsapp.isNotBlank()) DetailRow("WhatsApp", depto.whatsapp)
                DetailRow("Estacionam.", "${depto.estacionamientos} ${depto.numerosEstacionamiento}".trim())
                if (depto.mascotas.isNotBlank()) DetailRow("Mascotas", depto.mascotas)
                if (depto.contactoEmergencia.isNotBlank()) DetailRow("Emergencia", depto.contactoEmergencia)
                if (depto.infoAdicional.isNotBlank()) DetailRow("Info", depto.infoAdicional)
                if (depto.recomendacionesConserjeria.isNotBlank()) {
                    DetailRow("Recomend.", depto.recomendacionesConserjeria)
                }
                if (esStaff) {
                    Spacer(Modifier.height(10.dp))
                    SmallSecondaryButton(
                        texto = "Editar ficha",
                        onClick = {
                            editNumero = depto.numero
                            propietario = depto.propietario
                            ocupado = depto.ocupado
                            correo = depto.correo
                            telefono = depto.telefono
                            whatsapp = depto.whatsapp
                            estacionamientos = depto.estacionamientos.toString()
                            numerosEstacionamiento = depto.numerosEstacionamiento
                            mascotas = depto.mascotas
                            contactoEmergencia = depto.contactoEmergencia
                            infoAdicional = depto.infoAdicional
                            recomendaciones = depto.recomendacionesConserjeria
                        },
                    )
                }
            }
        }

        item {
            FormCard("Cuenta temporal de inquilino") {
                Text(
                    text = "El propietario o administración crea el acceso con vigencia. Al vencer la fecha fin o desactivarlo, el inquilino pierde el acceso.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(10.dp))
                if (veTodo) {
                    SelectorField(
                        label = "Departamento",
                        selected = inqDepto,
                        options = departamentos,
                        onSelect = { inqDepto = it },
                    )
                } else {
                    SelectorField(
                        label = "Departamento",
                        selected = sesion.depto ?: "—",
                        options = listOf(sesion.depto ?: "—"),
                        onSelect = {},
                        enabled = false,
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = inqNombre,
                    onValueChange = { inqNombre = it },
                    label = "Nombre del inquilino",
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = inqEmail,
                    onValueChange = { inqEmail = it },
                    label = "Correo",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = inqPassword,
                    onValueChange = { inqPassword = it },
                    label = "Contraseña temporal",
                    placeholder = "Mínimo 6 caracteres",
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        value = inqTelefono,
                        onValueChange = { inqTelefono = it },
                        label = "Teléfono",
                        modifier = Modifier.weight(1f),
                    )
                    AppTextField(
                        value = inqWhatsapp,
                        onValueChange = { inqWhatsapp = it },
                        label = "WhatsApp",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        value = inqInicio,
                        onValueChange = { inqInicio = it },
                        label = "Fecha inicio",
                        placeholder = "AAAA-MM-DD",
                        modifier = Modifier.weight(1f),
                    )
                    AppTextField(
                        value = inqFin,
                        onValueChange = { inqFin = it },
                        label = "Fecha fin",
                        placeholder = "AAAA-MM-DD",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = inqRecomendaciones,
                    onValueChange = { inqRecomendaciones = it },
                    label = "Recomendaciones para Conserjería",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = "Crear cuenta temporal",
                    onClick = {
                        val deptoFinal = if (veTodo) inqDepto else sesion.depto.orEmpty()
                        val inquilino = Inquilino(
                            id = 0L,
                            depto = deptoFinal,
                            nombre = inqNombre,
                            email = inqEmail,
                            password = inqPassword,
                            telefono = inqTelefono,
                            whatsapp = inqWhatsapp,
                            fechaInicio = inqInicio.trim(),
                            fechaFin = inqFin.trim(),
                            recomendaciones = inqRecomendaciones,
                        )
                        viewModel.crearInquilino(inquilino) { ok ->
                            if (ok) {
                                inqNombre = ""
                                inqEmail = ""
                                inqPassword = ""
                                inqTelefono = ""
                                inqWhatsapp = ""
                                inqRecomendaciones = ""
                                Toast.makeText(context, "Inquilino temporal creado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "No se pudo crear. Revisa fechas, correo, contraseña (6+) o si ya existe la cuenta.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = inqNombre.isNotBlank() && inqEmail.isNotBlank() &&
                        inqPassword.length >= 6 && inqInicio.isNotBlank() && inqFin.isNotBlank() &&
                        inqFin >= inqInicio,
                )
            }
        }

        if (inquilinos.isEmpty()) {
            item { AppCard { EmptyState("Sin inquilinos registrados.") } }
        }

        items(inquilinos, key = { "inq-${it.id}" }) { inquilino ->
            val activoHoy = inquilino.activo && inquilino.vigente()
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = inquilino.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Depto. ${inquilino.depto} · ${inquilino.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(
                        texto = when {
                            !inquilino.activo -> "Desactivado"
                            activoHoy -> "Vigente"
                            else -> "Vencido"
                        },
                        tipo = if (activoHoy) EstadoPill.OK else EstadoPill.CANCELADO,
                    )
                }
                Spacer(Modifier.height(8.dp))
                DetailRow("Vigencia", "${inquilino.fechaInicio} → ${inquilino.fechaFin}")
                if (inquilino.telefono.isNotBlank()) DetailRow("Teléfono", inquilino.telefono)
                if (inquilino.whatsapp.isNotBlank()) DetailRow("WhatsApp", inquilino.whatsapp)
                if (inquilino.recomendaciones.isNotBlank()) DetailRow("Recomend.", inquilino.recomendaciones)
                if (inquilino.activo) {
                    Spacer(Modifier.height(10.dp))
                    SmallSecondaryButton(
                        texto = "Desactivar acceso",
                        onClick = {
                            viewModel.desactivarInquilino(inquilino.id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Acceso del inquilino desactivado" else "No se pudo desactivar",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                }
            }
        }

        if (puedeCrearUsuarios) {
            item {
                var rolesPermitidos = if (esStaff && sesion.rol == Rol.ADMIN) {
                    Rol.entries
                } else {
                    Rol.entries.filter { it != Rol.ADMIN }
                }
                val rolManual = Rol.entries.firstOrNull { it.label == rolManualLabel } ?: Rol.PROPIETARIO
                val necesitaDepto = rolManual == Rol.PROPIETARIO || rolManual == Rol.INQUILINO

                FormCard("Crear usuario manual") {
                    Text(
                        text = "Para residentes sin acceso o cuentas de staff. Los propietarios e inquilinos también pueden activar su cuenta desde el login.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(10.dp))
                    AppTextField(
                        value = usuarioNombre,
                        onValueChange = { usuarioNombre = it },
                        label = "Nombre completo",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = usuarioEmail,
                        onValueChange = { usuarioEmail = it },
                        label = "Correo",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = usuarioPassword,
                        onValueChange = { usuarioPassword = it },
                        label = "Contraseña (mínimo 6)",
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Rol",
                        selected = rolManualLabel,
                        options = rolesPermitidos.map { it.label },
                        onSelect = { rolManualLabel = it },
                    )
                    if (necesitaDepto) {
                        Spacer(Modifier.height(12.dp))
                        SelectorField(
                            label = "Departamento",
                            selected = usuarioDepto,
                            options = departamentos,
                            onSelect = { usuarioDepto = it },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Crear usuario",
                        onClick = {
                            viewModel.crearUsuario(
                                usuarioNombre,
                                usuarioEmail,
                                usuarioPassword,
                                rolManual,
                                if (necesitaDepto) usuarioDepto else null,
                            ) { ok ->
                                if (ok) {
                                    usuarioNombre = ""
                                    usuarioEmail = ""
                                    usuarioPassword = ""
                                    Toast.makeText(context, "Usuario creado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "No se pudo crear. Revisa el correo, la contraseña (6+) o el departamento.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = usuarioNombre.isNotBlank() && usuarioEmail.isNotBlank() &&
                            usuarioPassword.length >= 6,
                    )
                }
            }
        }

        if (esStaff) {
            item {
                HorizontalDivider(color = Borde)
            }
            item {
                AppCard {
                    Text(
                        text = "Usuarios del sistema",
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
                                    text = usuario.email + (usuario.depto?.let { " · Depto. $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                )
                            }
                            Text(
                                text = usuario.rol.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextoSecundario,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
