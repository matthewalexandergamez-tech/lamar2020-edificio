package pe.condominio.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.condominio.app.ui.navigation.MainScaffold
import pe.condominio.app.ui.screens.LoginScreen
import pe.condominio.app.ui.theme.CondominioTheme
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun CondominioApp(viewModel: CondominioViewModel) {
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()
    val data by viewModel.data.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()

    CondominioTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            val usuario = sesion
            when {
                cargando && usuario == null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = Primario)
                        Text(
                            text = "Cargando tu condominio…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                }
                usuario == null -> LoginScreen(viewModel = viewModel)
                else -> {
                    MainScaffold(
                        viewModel = viewModel,
                        sesion = usuario,
                        data = data,
                    )
                }
            }
        }
    }
}
