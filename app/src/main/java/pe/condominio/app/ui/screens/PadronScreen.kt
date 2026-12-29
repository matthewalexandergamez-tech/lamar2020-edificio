package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Integrante
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.cantidadIntegrantes
import pe.condominio.app.domain.fotoPrincipalDe
import pe.condominio.app.domain.inquilinoVigenteDe
import pe.condominio.app.domain.inquilinosVisibles
import pe.condominio.app.domain.puedeCrearUsuarios
import pe.condominio.app.domain.puedeGestionarPadron
import pe.condominio.app.domain.tieneInquilinoVigente
import pe.condominio.app.domain.veTodoElEdificio
import pe.condominio.app.domain.vigente
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun PadronScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esStaff = sesion.rol.puedeGestionarPadron()
    if (!esStaff) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            AppCard {
                EmptyState(
                    "El padrón y residentes es exclusivo de administración y conserjería. " +
                        "Los propietarios gestionan a su inquilino temporal desde su panel de control.",
                )
            }
        }
        return
    }
    val veTodo = sesion.rol.veTodoElEdificio()
    val puedeCrearUsuarios = sesion.rol.puedeCrearUsuarios()
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }
    val visibles = if (veTodo) {
        data.departamentos
    } else {
        data.departamentos.filter { it.numero == sesion.depto }
    }

    var detalleDepto by remember { mutableStateOf<String?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    /* ===== Ficha del departamento e integrantes ===== */
    var mostrarFormDepto by rememberSaveable { mutableStateOf(false) }
    var editandoNumero by rememberSaveable { mutableStateOf("") }
    var numeroForm by rememberSaveable { mutableStateOf("") }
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
    var integrantesForm by remember { mutableStateOf(listOf<Integrante>()) }
    var indiceFotoIntegrante by remember { mutableStateOf<Int?>(null) }

    val pickerIntegrante = rememberFotoPicker(viewModel) { nueva ->
        val indice = indiceFotoIntegrante
        if (indice != null && indice in integrantesForm.indices) {
            integrantesForm = integrantesForm.mapIndexed { i, integrante ->
                if (i == indice) integrante.copy(foto = nueva) else integrante
            }
        }
        indiceFotoIntegrante = null
    }

    fun actualizarIntegrante(indice: Int, cambio: (Integrante) -> Integrante) {
        integrantesForm = integrantesForm.mapIndexed { i, integrante ->
            if (i == indice) cambio(integrante) else integrante
        }
    }

    fun abrirNuevaFicha() {
        editandoNumero = ""
        numeroForm = ""
        propietario = ""
        ocupado = true
        correo = ""
        telefono = ""
        whatsapp = ""
        estacionamientos = "0"
        numerosEstacionamiento = ""
        mascotas = ""
        contactoEmergencia = ""
        infoAdicional = ""
        recomendaciones = ""
        integrantesForm = listOf(
            Integrante(id = 0L, nombre = "", rolParentesco = Catalogos.rolesIntegrante.first()),
        )
        indiceFotoIntegrante = null
        mostrarFormDepto = true
    }

    fun abrirEdicion(depto: Departamento) {
        editandoNumero = depto.numero
        numeroForm = depto.numero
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
        integrantesForm = depto.integrantes
        indiceFotoIntegrante = null
        mostrarFormDepto = true
    }

    /* ===== Inquilino temporal ===== */
    var mostrarFormInquilino by rememberSaveable { mutableStateOf(false) }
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

    fun abrirInquilino(depto: String) {
        inqDepto = depto.ifBlank { departamentos.firstOrNull() ?: "" }
        inqNombre = ""
        inqEmail = ""
        inqPassword = ""
        inqTelefono = ""
        inqWhatsapp = ""
        inqInicio = Fechas.hoy()
        inqFin = Fechas.hoyMasDias(30)
        inqRecomendaciones = ""
        mostrarFormInquilino = true
    }

    /* ===== Usuarios del sistema ===== */
    var mostrarUsuarios by rememberSaveable { mutableStateOf(false) }
    var rolManualLabel by rememberSaveable { mutableStateOf(Rol.PROPIETARIO.label) }
    var usuarioNombre by rememberSaveable { mutableStateOf("") }
    var usuarioEmail by rememberSaveable { mutableStateOf("") }
    var usuarioPassword by rememberSaveable { mutableStateOf("") }
    var usuarioDepto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ScreenHeader(
                    titulo = "Padrón y residentes",
                    icono = Icons.Rounded.Group,
                    subtitulo = when {
                        esStaff -> "Fichas de departamentos con varios integrantes y foto de perfil, " +
                            "inquilino temporal vigente y cuentas del edificio. Toca una tarjeta para ver el detalle."
                        else -> "Datos de tu departamento, sus integrantes y el control del inquilino temporal."
                    },
                )
            }

            if (puedeCrearUsuarios) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SmallSecondaryButton(
                        texto = "👥 Usuarios del sistema (${data.usuarios.size})",
                        onClick = { mostrarUsuarios = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (visibles.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState("Sin departamentos visibles.", icono = Icons.Rounded.Group)
                    }
                }
            }

            itemsIndexed(visibles, key = { _, depto -> "depto-${depto.numero}" }) { _, depto ->
                val cantidad = data.cantidadIntegrantes(depto.numero)
                val inquilinoVigente = data.inquilinoVigenteDe(depto.numero)
                val estadoTexto = when {
                    inquilinoVigente != null -> "Inquilino vigente"
                    depto.ocupado -> "Ocupado"
                    else -> "Desocupado"
                }
                AdminGridCard(
                    titulo = "Depto. ${depto.numero}",
                    subtitulo = "$cantidad integrante${if (cantidad == 1) "" else "s"} · ${depto.propietario}",
                    detalle = if (inquilinoVigente != null) {
                        "Inquilino: ${inquilinoVigente.nombre}"
                    } else {
                        "Sin inquilino vigente"
                    },
                    fecha = depto.correo.takeIf { it.isNotBlank() },
                    estado = estadoTexto,
                    estadoTipo = if (inquilinoVigente != null || depto.ocupado) {
                        EstadoPill.OK
                    } else {
                        EstadoPill.NEUTRAL
                    },
                    fotoArchivo = data.fotoPrincipalDe(depto.numero),
                    icono = Icons.Rounded.Group,
                    resaltado = data.tieneInquilinoVigente(depto.numero),
                    onClick = { detalleDepto = depto.numero },
                )
            }
        }

        if (esStaff) {
            AdminFab(
                texto = "Depto",
                onClick = { abrirNuevaFicha() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    /* ===== Detalle con pager ===== */
    val indiceDetalle = detalleDepto?.let { numero -> visibles.indexOfFirst { it.numero == numero } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Ficha del departamento",
            itemCount = visibles.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleDepto = null },
        ) { indice ->
            val depto = visibles.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleDepartamento(
                depto = depto,
                data = data,
                sesion = sesion,
                esStaff = esStaff,
                onLightbox = { lightbox = it },
                onEditar = {
                    detalleDepto = null
                    abrirEdicion(depto)
                },
                onCrearInquilino = {
                    detalleDepto = null
                    abrirInquilino(depto.numero)
                },
                onDesactivarInquilino = { id ->
                    viewModel.desactivarInquilino(id) { ok ->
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

    /* ===== Formulario de ficha ===== */
    if (mostrarFormDepto) {
        AdminFormSheet(
            titulo = if (editandoNumero.isBlank()) "Nueva ficha de departamento" else "Editar Depto. $editandoNumero",
            onDismiss = { mostrarFormDepto = false },
        ) {
            AppTextField(
                value = numeroForm,
                onValueChange = { numeroForm = it },
                label = "Número de departamento *",
                placeholder = "Ej. 105",
                enabled = editandoNumero.isBlank(),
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
                minLines = 2,
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Integrantes del departamento (${integrantesForm.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Registra 2, 3, 4 o más integrantes con su rol/parentesco, contacto y foto de rostro o perfil.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(8.dp))

            integrantesForm.forEachIndexed { indice, integrante ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF7F9FE))
                        .border(1.dp, Borde, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Integrante ${indice + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                integrantesForm = integrantesForm.filterIndexed { i, _ -> i != indice }
                                if (indiceFotoIntegrante == indice) indiceFotoIntegrante = null
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Quitar integrante",
                                tint = Error,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val foto = integrante.foto
                        if (foto != null) {
                            FotoThumb(
                                archivo = foto.archivo,
                                tamano = 56.dp,
                                onClick = { lightbox = foto.archivo },
                            )
                        } else {
                            AvatarInicial(nombre = integrante.nombre, tamano = 56.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallSecondaryButton(
                                    texto = "📷 Cámara",
                                    onClick = {
                                        indiceFotoIntegrante = indice
                                        pickerIntegrante.lanzarCamara()
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !pickerIntegrante.procesando,
                                )
                                SmallSecondaryButton(
                                    texto = "🖼 Galería",
                                    onClick = {
                                        indiceFotoIntegrante = indice
                                        pickerIntegrante.lanzarGaleria()
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !pickerIntegrante.procesando,
                                )
                            }
                            if (foto != null) {
                                Spacer(Modifier.height(4.dp))
                                SmallSecondaryButton(
                                    texto = "Quitar foto",
                                    onClick = { actualizarIntegrante(indice) { it.copy(foto = null) } },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AppTextField(
                        value = integrante.nombre,
                        onValueChange = { nuevo -> actualizarIntegrante(indice) { it.copy(nombre = nuevo) } },
                        label = "Nombre completo *",
                    )
                    Spacer(Modifier.height(10.dp))
                    SelectorField(
                        label = "Rol / parentesco",
                        selected = integrante.rolParentesco,
                        options = Catalogos.rolesIntegrante,
                        onSelect = { elegido ->
                            actualizarIntegrante(indice) { it.copy(rolParentesco = elegido) }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    AppTextField(
                        value = integrante.correo,
                        onValueChange = { nuevo -> actualizarIntegrante(indice) { it.copy(correo = nuevo) } },
                        label = "Correo",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = integrante.telefono,
                            onValueChange = { nuevo -> actualizarIntegrante(indice) { it.copy(telefono = nuevo) } },
                            label = "Teléfono",
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = integrante.whatsapp,
                            onValueChange = { nuevo -> actualizarIntegrante(indice) { it.copy(whatsapp = nuevo) } },
                            label = "WhatsApp",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SmallSecondaryButton(
                texto = "＋ Agregar integrante",
                onClick = {
                    integrantesForm = integrantesForm + Integrante(
                        id = 0L,
                        nombre = "",
                        rolParentesco = if (integrantesForm.isEmpty()) "Propietario" else "Familiar",
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Guardar ficha",
                onClick = {
                    val numero = if (editandoNumero.isNotBlank()) editandoNumero else numeroForm.trim()
                    val ficha = Departamento(
                        numero = numero,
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
                        integrantes = integrantesForm
                            .filter { it.nombre.isNotBlank() }
                            .map { integrante ->
                                integrante.copy(
                                    nombre = integrante.nombre.trim(),
                                    rolParentesco = integrante.rolParentesco.ifBlank { "Propietario" },
                                    correo = integrante.correo.trim(),
                                    telefono = integrante.telefono.trim(),
                                    whatsapp = integrante.whatsapp.trim(),
                                )
                            },
                    )
                    viewModel.guardarDepartamento(ficha) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Ficha guardada" else "No se pudo guardar la ficha (revisa el número)",
                            Toast.LENGTH_SHORT,
                        ).show()
                        if (ok) mostrarFormDepto = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (editandoNumero.isNotBlank() || numeroForm.isNotBlank()) && !pickerIntegrante.procesando,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    /* ===== Formulario de inquilino temporal ===== */
    if (mostrarFormInquilino) {
        AdminFormSheet(
            titulo = "Cuenta temporal de inquilino",
            onDismiss = { mostrarFormInquilino = false },
        ) {
            Text(
                text = "Administración y conserjería crean el acceso con vigencia. Al vencer la fecha fin o desactivarlo, el inquilino pierde el acceso.",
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
                label = "Nombre del inquilino *",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqEmail,
                onValueChange = { inqEmail = it },
                label = "Correo *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqPassword,
                onValueChange = { inqPassword = it },
                label = "Contraseña temporal *",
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
            Spacer(Modifier.height(16.dp))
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
                            Toast.makeText(context, "Inquilino temporal creado", Toast.LENGTH_SHORT).show()
                            mostrarFormInquilino = false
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
                    inqPassword.length >= 6 && Fechas.esFechaValida(inqInicio) &&
                    Fechas.esFechaValida(inqFin) && inqFin >= inqInicio,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    /* ===== Usuarios del sistema ===== */
    if (mostrarUsuarios && puedeCrearUsuarios) {
        val rolesPermitidos = if (sesion.rol == Rol.ADMIN) {
            Rol.entries
        } else {
            Rol.entries.filter { it != Rol.ADMIN }
        }
        val rolManual = Rol.entries.firstOrNull { it.label == rolManualLabel } ?: Rol.PROPIETARIO
        val necesitaDepto = rolManual == Rol.PROPIETARIO || rolManual == Rol.INQUILINO

        AdminFormSheet(
            titulo = "Usuarios del sistema",
            onDismiss = { mostrarUsuarios = false },
        ) {
            Text(
                text = "Crear usuario manual",
                style = MaterialTheme.typography.titleMedium,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Para residentes sin acceso o cuentas de staff. Los propietarios e inquilinos también pueden activar su cuenta desde el login.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(10.dp))
            AppTextField(
                value = usuarioNombre,
                onValueChange = { usuarioNombre = it },
                label = "Nombre completo *",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = usuarioEmail,
                onValueChange = { usuarioEmail = it },
                label = "Correo *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = usuarioPassword,
                onValueChange = { usuarioPassword = it },
                label = "Contraseña (mínimo 6) *",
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
                            Toast.makeText(context, "Usuario creado", Toast.LENGTH_SHORT).show()
                            usuarioNombre = ""
                            usuarioEmail = ""
                            usuarioPassword = ""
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

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Borde)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Usuarios registrados (${data.usuarios.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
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
            Spacer(Modifier.height(8.dp))
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun DetalleDepartamento(
    depto: Departamento,
    data: AppData,
    sesion: Usuario,
    esStaff: Boolean,
    onLightbox: (String) -> Unit,
    onEditar: () -> Unit,
    onCrearInquilino: () -> Unit,
    onDesactivarInquilino: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = "Depto. ${depto.numero}", modifier = Modifier.weight(1f))
        StatusPill(
            texto = if (depto.ocupado) "Ocupado" else "Desocupado",
            tipo = if (depto.ocupado) EstadoPill.OK else EstadoPill.NEUTRAL,
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Propietario", depto.propietario)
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

    DetailSeccion("Integrantes (${depto.integrantes.count { it.activo }})")
    val integrantes = depto.integrantes
    if (integrantes.isEmpty()) {
        EmptyState("Sin integrantes registrados. Edita la ficha para agregarlos.")
    } else {
        integrantes.forEach { integrante ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val foto = integrante.foto
                if (foto != null) {
                    FotoThumb(
                        archivo = foto.archivo,
                        tamano = 52.dp,
                        onClick = { onLightbox(foto.archivo) },
                    )
                } else {
                    AvatarInicial(nombre = integrante.nombre, tamano = 52.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = integrante.nombre,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = integrante.rolParentesco + if (integrante.activo) "" else " · Inactivo",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    if (integrante.correo.isNotBlank()) {
                        Text(
                            text = "✉ ${integrante.correo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    val contacto = listOfNotNull(
                        integrante.telefono.takeIf { it.isNotBlank() }?.let { "📞 $it" },
                        integrante.whatsapp.takeIf { it.isNotBlank() }?.let { "💬 $it" },
                    ).joinToString(" · ")
                    if (contacto.isNotBlank()) {
                        Text(
                            text = contacto,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }
            }
        }
    }

    DetailSeccion("Inquilinos temporales")
    val inquilinos = data.inquilinosVisibles(sesion)
        .filter { it.depto == depto.numero }
        .sortedByDescending { it.id }
    if (inquilinos.isEmpty()) {
        EmptyState("Sin inquilinos registrados.")
    } else {
        inquilinos.forEachIndexed { indice, inquilino ->
            if (indice > 0) {
                HorizontalDivider(
                    color = Borde,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            val activoHoy = inquilino.activo && inquilino.vigente()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = inquilino.nombre,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${inquilino.fechaInicio} → ${inquilino.fechaFin} · ${inquilino.email}",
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
            if (inquilino.telefono.isNotBlank() || inquilino.whatsapp.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        inquilino.telefono.takeIf { it.isNotBlank() }?.let { "📞 $it" },
                        inquilino.whatsapp.takeIf { it.isNotBlank() }?.let { "💬 $it" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            if (inquilino.recomendaciones.isNotBlank()) {
                Text(
                    text = "Recomendaciones: ${inquilino.recomendaciones}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            if (inquilino.activo) {
                Spacer(Modifier.height(6.dp))
                SmallSecondaryButton(
                    texto = "Desactivar acceso",
                    onClick = { onDesactivarInquilino(inquilino.id) },
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    if (esStaff) {
        PrimaryButton(
            texto = "Editar ficha e integrantes",
            onClick = onEditar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton(
            texto = "＋ Inquilino temporal",
            onClick = onCrearInquilino,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AvatarInicial(nombre: String, tamano: Dp) {
    Box(
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(AzulSuave),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = nombre.trim().take(1).uppercase().ifBlank { "?" },
            style = MaterialTheme.typography.titleMedium,
            color = Primario,
            fontWeight = FontWeight.Bold,
        )
    }
}
