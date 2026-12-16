package pe.condominio.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.condominio.app.R
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.theme.AzulDemoBorde
import pe.condominio.app.ui.theme.AzulDemoFondo
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.PrimarioClaro
import pe.condominio.app.ui.theme.PrimarioOscuro
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

private data class CuentaDemo(val rol: String, val email: String, val clave: String)

private val cuentasDemo = listOf(
    CuentaDemo("admin", "admin@edificio.pe", "admin123"),
    CuentaDemo("conserje", "conserje@edificio.pe", "conserje123"),
    CuentaDemo("propietario", "propietario@edificio.pe", "propietario123"),
    CuentaDemo("inquilino", "inquilino@edificio.pe", "inquilino123"),
)

@Composable
fun LoginScreen(viewModel: CondominioViewModel) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var modoRegistro by rememberSaveable { mutableStateOf(false) }
    val error by viewModel.loginError.collectAsStateWithLifecycle()
    val cargando by viewModel.loginCargando.collectAsStateWithLifecycle()

    // Sobre el degradado azul del login conviene que los iconos de barras sean claros.
    val view = LocalView.current
    DisposableEffect(Unit) {
        val ventana = view.context.findActivity()?.window
        val controlador = ventana?.let { WindowCompat.getInsetsController(it, view) }
        controlador?.isAppearanceLightStatusBars = false
        controlador?.isAppearanceLightNavigationBars = false
        onDispose {
            // Al volver a la app (cabecera blanca y fondo claro) los iconos deben ser oscuros.
            controlador?.isAppearanceLightStatusBars = true
            controlador?.isAppearanceLightNavigationBars = true
        }
    }

    fun intentarLogin() {
        if (!cargando) {
            viewModel.login(email.trim(), password)
        }
    }

    fun intentarRegistro() {
        if (!cargando) {
            viewModel.registrarPropietario(nombre.trim(), email.trim(), password)
        }
    }

    val degradado = Brush.linearGradient(
        colors = listOf(PrimarioOscuro, Primario, PrimarioClaro),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(degradado)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 12.dp,
            ) {
                Column(modifier = Modifier.padding(28.dp)) {
                    Image(
                        painter = painterResource(R.drawable.logo_edificio),
                        contentDescription = "Logo La Mar 2020",
                        modifier = Modifier
                            .size(80.dp)
                            .align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "${stringResource(R.string.app_name)} — Control de Edificio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextoPrincipal,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (modoRegistro) {
                            "Activa tu cuenta si tu correo ya está registrado en el padrón del edificio."
                        } else {
                            "Inicia sesión según tu rol."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario,
                    )

                    Spacer(Modifier.height(18.dp))
                    if (modoRegistro) {
                        AppTextField(
                            value = nombre,
                            onValueChange = {
                                nombre = it
                                viewModel.limpiarErrorLogin()
                            },
                            label = "Nombre completo",
                            placeholder = "Como figura en tu documento",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    AppTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            viewModel.limpiarErrorLogin()
                        },
                        label = "Correo",
                        placeholder = "admin@edificio.pe",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    )

                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            viewModel.limpiarErrorLogin()
                        },
                        label = "Contraseña",
                        placeholder = "••••••••",
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Error,
                        modifier = Modifier.height(22.dp),
                    )

                    PrimaryButton(
                        texto = when {
                            cargando && modoRegistro -> "Activando…"
                            cargando -> "Ingresando…"
                            modoRegistro -> "Activar mi cuenta"
                            else -> "Ingresar"
                        },
                        onClick = { if (modoRegistro) intentarRegistro() else intentarLogin() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !cargando && email.isNotBlank() && password.isNotBlank() &&
                            (!modoRegistro || nombre.isNotBlank()),
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (modoRegistro) {
                            "← Ya tengo cuenta, volver a iniciar sesión"
                        } else {
                            "Activar mi cuenta de Propietario"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Primario,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                modoRegistro = !modoRegistro
                                viewModel.limpiarErrorLogin()
                            }
                            .padding(vertical = 4.dp),
                    )

                    if (!modoRegistro) {
                        Spacer(Modifier.height(18.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AzulDemoFondo, RoundedCornerShape(12.dp))
                            .border(1.dp, AzulDemoBorde, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Cuentas demo (toca una para autocompletar):",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimarioOscuro,
                            fontWeight = FontWeight.Bold,
                        )
                        cuentasDemo.forEach { cuenta ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        email = cuenta.email
                                        password = cuenta.clave
                                        viewModel.limpiarErrorLogin()
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RoleBadge(cuenta.rol)
                                Text(
                                    text = "  ${cuenta.email} / ${cuenta.clave}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoPrincipal,
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
