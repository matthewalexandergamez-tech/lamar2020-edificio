package pe.condominio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.osmdroid.config.Configuration
import pe.condominio.app.ui.CondominioApp
import pe.condominio.app.ui.CondominioViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CondominioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
}
