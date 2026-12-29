package pe.condominio.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import org.osmdroid.config.Configuration
import pe.condominio.app.ui.CondominioApp
import pe.condominio.app.ui.CondominioViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CondominioViewModel by viewModels()

    private val permisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Concedido o no, la app sigue funcionando; las notificaciones se omiten si se deniega. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        solicitarPermisoNotificaciones()
        val osmConfig = Configuration.getInstance()
        osmConfig.load(
            applicationContext,
            android.preference.PreferenceManager.getDefaultSharedPreferences(applicationContext),
        )
        osmConfig.userAgentValue = "LaMar2020Edificio/1.0"
        enableEdgeToEdge()
        setContent {
            CondominioApp(viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        // Al reanudar la app se revisan alertas pendientes y la cola offline.
        viewModel.alReanudar()
    }

    /** Android 13+ exige POST_NOTIFICATIONS en tiempo de ejecución para las alertas locales. */
    private fun solicitarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
