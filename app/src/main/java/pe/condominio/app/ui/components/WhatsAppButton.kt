package pe.condominio.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Whatsapp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.ui.theme.AcentoVerdeFondo
import pe.condominio.app.ui.theme.ExitoTexto
import pe.condominio.app.ui.theme.WhatsAppVerde

/** Botón táctil de WhatsApp con ícono verde para avisos y pases rápidos. */
@Composable
fun WhatsAppButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AcentoVerdeFondo,
            contentColor = ExitoTexto,
            disabledContainerColor = AcentoVerdeFondo.copy(alpha = 0.45f),
            disabledContentColor = ExitoTexto.copy(alpha = 0.45f),
        ),
        border = BorderStroke(
            width = 1.dp,
            color = WhatsAppVerde.copy(alpha = if (enabled) 0.55f else 0.25f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Whatsapp,
            contentDescription = null,
            tint = if (enabled) WhatsAppVerde else WhatsAppVerde.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
