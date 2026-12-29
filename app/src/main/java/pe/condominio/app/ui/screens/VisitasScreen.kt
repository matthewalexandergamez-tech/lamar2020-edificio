package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.HowToReg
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
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.domain.destinatariosDe
import pe.condominio.app.domain.puedePreRegistrarVisitas
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.puedeValidarIngreso
import pe.condominio.app.domain.veTodoElEdificio
import pe.condominio.app.domain.visitasVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun VisitasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarVisitas()
    val puedePreRegistrar = sesion.rol.puedePreRegistrarVisitas()
    val puedeValidar = sesion.rol.puedeValidarIngreso()
    val veTodo = sesion.rol.veTodoElEdificio()
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    val todas = data.visitasVisibles(sesion).sortedWith(
        compareBy<Visita> {
            when (it.estado) {
                EstadoAcceso.PROGRAMADO -> 0
                EstadoAcceso.EN_EDIFICIO -> 1
                EstadoAcceso.RETIRADO -> 2
            }
        }.thenByDescending { it.id },
    )
    val programados = todas.count { it.estado == EstadoAcceso.PROGRAMADO }
    val dentro = todas.count { it.estado == EstadoAcceso.EN_EDIFICIO }

    var soloProgramados by rememberSaveable { mutableStateOf(false) }
    val visitas = if (soloProgramados) todas.filter { it.estado == EstadoAcceso.PROGRAMADO } else todas

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }

    var visitante by rememberSaveable { mutableStateOf("") }
    var depto by rememberSaveable {
        mutableStateOf(if (veTodo) departamentos.firstOrNull() ?: "101" else sesion.depto ?: "—")
    }
    var motivo by rememberSaveable { mutableStateOf("") }
    var tipoLabel by rememberSaveable { mutableStateOf(TipoAcceso.VISITA_RESIDENTE.label) }
    var autorizadoPor by rememberSaveable { mutableStateOf("") }
    var esProgramado by rememberSaveable { mutableStateOf(false) }
    var programadoPara by rememberSaveable { mutableStateOf("${Fechas.hoy()} 18:00") }

    val tipoElegido = TipoAcceso.entries.firstOrNull { it.label == tipoLabel } ?: TipoAcceso.VISITA_RESIDENTE
    val deptoDelFormulario = if (veTodo) depto else sesion.depto.orEmpty()
    val destinatarios = data.destinatariosDe(deptoDelFormulario)
    val programarObligatorio = !puedeRegistrar

    fun abrirFormulario() {
        val deptoInicial = if (veTodo) {
            if (depto !in departamentos) departamentos.firstOrNull() ?: "101" else depto
        } else {
            sesion.depto ?: "—"
        }
        depto = deptoInicial
        val candidatos = data.destinatariosDe(if (veTodo) deptoInicial else sesion.depto.orEmpty())
        autorizadoPor = when {
            sesion.nombre in candidatos -> sesion.nombre
            else -> candidatos.firstOrNull().orEmpty()
        }
        esProgramado = programarObligatorio
        mostrarFormulario = true
    }

    fun limpiarFormulario() {
        visitante = ""
        motivo = ""
        autorizadoPor = ""
        esProgramado = false
        programadoPara = "${Fechas.hoy()} 18:00"
    }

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
                    titulo = "Accesos y visitas",
                    icono = Icons.Rounded.Badge,
                    subtitulo = "Ahora dentro: $dentro · Esperados / programados: $programados. " +
                        if (veTodo) {
                            "Valida el ingreso de visitas programadas y registra las salidas."
                        } else {
                            "Pre-registra tus visitas o servicios para agilizar su ingreso."
                        },
                )
            }

            if (veTodo) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (soloProgramados) {
                            SmallSecondaryButton(
                                texto = "Todos (${todas.size})",
                                onClick = { soloProgramados = false },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            SmallPrimaryButton(
                                texto = "Todos (${todas.size})",
                                onClick = { soloProgramados = false },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (soloProgramados) {
                            SmallPrimaryButton(
                                texto = "Esperados / Programados ($programados)",
                                onClick = { soloProgramados = true },
                                modifier = Modifier.weight(1.5f),
                            )
                        } else {
                            SmallSecondaryButton(
                                texto = "Esperados / Programados ($programados)",
                                onClick = { soloProgramados = true },
                                modifier = Modifier.weight(1.5f),
                            )
                        }
                    }
                }
            }

            if (visitas.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            if (soloProgramados) "No hay visitas esperadas / programadas." else "Sin accesos registrados.",
                            icono = Icons.Rounded.HowToReg,
                        )
                    }
                }
            }

            itemsIndexed(visitas, key = { _, visita -> visita.id }) { _, visita ->
                AdminGridCard(
                    titulo = visita.visitante,
                    subtitulo = "Depto. ${visita.depto} · ${visita.tipo.label}",
                    detalle = visita.motivo.takeIf { it.isNotBlank() },
                    fecha = when {
                        visita.estado == EstadoAcceso.PROGRAMADO && visita.programadoPara.isNotBlank() ->
                            "Programado: ${visita.programadoPara}"
                        visita.horaIngreso.isNotBlank() -> "Ingreso: ${visita.horaIngreso}"
                        else -> visita.fecha
                    },
                    estado = if (visita.estado == EstadoAcceso.PROGRAMADO) {
                        "Esperado / Programado"
                    } else {
                        visita.estado.label
                    },
                    fotoArchivo = null,
                    icono = if (visita.estado == EstadoAcceso.PROGRAMADO) {
                        Icons.Rounded.HowToReg
                    } else {
                        Icons.Rounded.Badge
                    },
                    resaltado = visita.estado == EstadoAcceso.PROGRAMADO,
                    onClick = { detalleId = visita.id },
                )
            }
        }

        if (puedeRegistrar || puedePreRegistrar) {
            AdminFab(
                texto = "Acceso",
                onClick = { abrirFormulario() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario) {
        val esSoloProgramado = programarObligatorio || esProgramado
        AdminFormSheet(
            titulo = if (esSoloProgramado) "Pre-registrar visita o servicio" else "Registrar ingreso",
            onDismiss = { mostrarFormulario = false },
        ) {
            if (puedeRegistrar) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (esProgramado) {
                        SmallSecondaryButton(
                            texto = "Ingreso directo",
                            onClick = { esProgramado = false },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SmallPrimaryButton(
                            texto = "Ingreso directo",
                            onClick = { esProgramado = false },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (esProgramado) {
                        SmallPrimaryButton(
                            texto = "Programado",
                            onClick = { esProgramado = true },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SmallSecondaryButton(
                            texto = "Programado",
                            onClick = { esProgramado = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            AppTextField(
                value = visitante,
                onValueChange = { visitante = it },
                label = if (tipoElegido == TipoAcceso.VISITA_RESIDENTE) "Visitante *" else "Servicio / técnico *",
                placeholder = if (tipoElegido == TipoAcceso.VISITA_RESIDENTE) {
                    "Nombre de la visita"
                } else {
                    "Ej. Gasfitería López"
                },
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Tipo de acceso",
                selected = tipoLabel,
                options = TipoAcceso.entries.map { it.label },
                onSelect = { tipoLabel = it },
            )
            Spacer(Modifier.height(12.dp))
            if (veTodo) {
                SelectorField(
                    label = "Departamento",
                    selected = depto,
                    options = departamentos,
                    onSelect = { elegido ->
                        depto = elegido
                        autorizadoPor = data.destinatariosDe(elegido).firstOrNull().orEmpty()
                    },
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
            SelectorField(
                label = "Integrante que autoriza / llamó la visita *",
                selected = autorizadoPor.ifBlank {
                    if (destinatarios.isEmpty()) "Sin residentes en el padrón" else "Selecciona integrante"
                },
                options = destinatarios,
                onSelect = { autorizadoPor = it },
                enabled = destinatarios.isNotEmpty(),
            )
            if (destinatarios.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "El Depto. $deptoDelFormulario no tiene integrantes activos ni inquilino vigente en el padrón.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = motivo,
                onValueChange = { motivo = it },
                label = "Motivo",
                placeholder = "Opcional (ej. visita familiar, reparación)",
            )
            if (esSoloProgramado) {
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = programadoPara,
                    onValueChange = { programadoPara = it },
                    label = "Programado para (AAAA-MM-DD HH:MM) *",
                    placeholder = "${Fechas.hoy()} 18:00",
                )
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = if (esSoloProgramado) "Pre-registrar visita" else "Registrar ingreso",
                onClick = {
                    val deptoFinal = if (veTodo) depto.trim() else sesion.depto.orEmpty()
                    if (esSoloProgramado) {
                        viewModel.preRegistrarVisita(
                            visitante, deptoFinal, motivo, tipoElegido, autorizadoPor, programadoPara.trim(),
                        ) { ok ->
                            if (ok) {
                                limpiarFormulario()
                                mostrarFormulario = false
                                Toast.makeText(context, "Visita programada (Esperado)", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "No se pudo programar. Revisa fecha y hora (AAAA-MM-DD HH:MM) y el autorizador.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    } else {
                        viewModel.registrarVisita(visitante, deptoFinal, motivo, tipoElegido, autorizadoPor) { ok ->
                            if (ok) {
                                limpiarFormulario()
                                mostrarFormulario = false
                                Toast.makeText(context, "Ingreso registrado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "No se pudo registrar el ingreso. Revisa el visitante y el autorizador.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = visitante.isNotBlank() && autorizadoPor.isNotBlank() &&
                    (esSoloProgramado || puedeRegistrar) &&
                    (!esSoloProgramado || programadoPara.isNotBlank()),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> visitas.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del acceso",
            itemCount = visitas.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val visita = visitas.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleVisita(
                visita = visita,
                puedeValidar = puedeValidar,
                puedeSalida = puedeRegistrar,
                onValidar = {
                    viewModel.validarIngreso(visita.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Ingreso validado" else "No se pudo validar el ingreso",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onSalida = {
                    viewModel.marcarSalida(visita.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Salida registrada" else "No se pudo marcar la salida",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }
    }
}

@Composable
private fun DetalleVisita(
    visita: Visita,
    puedeValidar: Boolean,
    puedeSalida: Boolean,
    onValidar: () -> Unit,
    onSalida: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = visita.visitante, modifier = Modifier.weight(1f))
        StatusPill(
            texto = visita.estado.label,
            tipo = pe.condominio.app.ui.components.estadoPillDe(visita.estado.label),
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Departamento", visita.depto)
    DetailRow("Tipo", visita.tipo.label)
    if (visita.motivo.isNotBlank()) DetailRow("Motivo", visita.motivo)
    DetailRow("Autorizado por", visita.autorizadoPor.ifBlank { "—" })
    if (visita.programadoPara.isNotBlank()) DetailRow("Programado para", visita.programadoPara)
    DetailRow("Ingreso", visita.horaIngreso.ifBlank { "—" })
    DetailRow("Salida", visita.horaSalida?.ifBlank { "—" } ?: "—")
    DetailRow(
        "Registrado por",
        listOfNotNull(
            visita.registradoPor.takeIf { it.isNotBlank() },
            visita.registradoPorRol.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "—" },
    )

    if (visita.estado == EstadoAcceso.PROGRAMADO) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "⏳ Esperado / Programado: el residente pre-registró esta visita. Valida el ingreso cuando llegue.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
    if (visita.estado == EstadoAcceso.EN_EDIFICIO) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "⚠ Sigue dentro del edificio.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }

    Spacer(Modifier.height(14.dp))
    if (puedeValidar && visita.estado == EstadoAcceso.PROGRAMADO) {
        PrimaryButton(
            texto = "Validar ingreso",
            onClick = onValidar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }
    if (puedeSalida && visita.estado == EstadoAcceso.EN_EDIFICIO) {
        PrimaryButton(
            texto = "Marcar salida",
            onClick = onSalida,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
