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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.formatearSoles
import pe.condominio.app.domain.gastosVisibles
import pe.condominio.app.domain.puedeGestionarGastos
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun GastosScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esAdmin = sesion.rol.puedeGestionarGastos()
    val gastos = data.gastosVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }
    val opcionesDepto = remember(departamentos) { listOf(Catalogos.SIN_DEPTO) + departamentos }

    var concepto by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(Catalogos.categoriasGasto.first()) }
    var montoTexto by rememberSaveable { mutableStateOf("") }
    var depto by rememberSaveable { mutableStateOf(Catalogos.SIN_DEPTO) }

    val monto = montoTexto.trim().replace(',', '.').toDoubleOrNull() ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Gastos comunes y cuotas",
                icono = Icons.Rounded.MonetizationOn,
                subtitulo = if (sesion.rol == Rol.PROPIETARIO) {
                    "Tus cuotas y cargos."
                } else {
                    "Control de cuotas y gastos del edificio."
                },
            )
        }

        if (esAdmin) {
            item {
                FormCard("Nuevo cargo / cuota") {
                    AppTextField(
                        value = concepto,
                        onValueChange = { concepto = it },
                        label = "Concepto",
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Categoría",
                        selected = categoria,
                        options = Catalogos.categoriasGasto,
                        onSelect = { categoria = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = montoTexto,
                        onValueChange = { texto ->
                            if (texto.all { it.isDigit() || it == '.' || it == ',' }) {
                                montoTexto = texto
                            }
                        },
                        label = "Monto (S/)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Departamento (— = gasto común)",
                        selected = depto,
                        options = opcionesDepto,
                        onSelect = { depto = it },
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Guardar",
                        onClick = {
                            viewModel.crearGasto(concepto, categoria, monto, depto) { ok ->
                                if (ok) {
                                    concepto = ""
                                    montoTexto = ""
                                    Toast.makeText(context, "Cargo registrado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo registrar el cargo", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = concepto.isNotBlank() && monto > 0.0,
                    )
                }
            }
        }

        if (gastos.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Sin cargos.", icono = Icons.Rounded.MonetizationOn)
                }
            }
        }

        items(gastos, key = { it.id }) { gasto ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gasto.concepto,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = gasto.categoria,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Depto. ${gasto.depto}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatearSoles(gasto.monto),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    StatusPill(gasto.estado.label)
                }
                if (esAdmin && gasto.estado == EstadoGasto.PENDIENTE) {
                    Spacer(Modifier.height(10.dp))
                    SmallPrimaryButton(
                        texto = "Marcar pagado",
                        onClick = {
                            viewModel.marcarPagado(gasto.id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Actualizado: Pagado" else "No se pudo actualizar el cargo",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                }
            }
        }
    }
}
