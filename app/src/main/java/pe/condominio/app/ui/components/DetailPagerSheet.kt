package pe.condominio.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

/**
 * Visor de detalle en una hoja inferior con [HorizontalPager]:
 * al tocar una tarjeta se abre su detalle y se puede deslizar entre los
 * elementos vecinos de la parrilla sin cerrar la hoja.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailPagerSheet(
    titulo: String,
    itemCount: Int,
    initialIndex: Int,
    onDismiss: () -> Unit,
    content: @Composable (indice: Int) -> Unit,
) {
    if (itemCount <= 0) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, itemCount - 1),
        pageCount = { itemCount },
    )
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Borde) },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Elemento ${pagerState.currentPage + 1} de $itemCount · desliza para ver los vecinos",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar detalle",
                        tint = TextoPrincipal,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                pageSpacing = 14.dp,
            ) { pagina ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 18.dp),
                ) {
                    content(pagina)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (pagerState.currentPage > 0) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                ) {
                    Text("‹ Anterior")
                }
                Text(
                    text = "${pagerState.currentPage + 1} / $itemCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                TextButton(
                    onClick = {
                        scope.launch {
                            if (pagerState.currentPage < itemCount - 1) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage < itemCount - 1,
                ) {
                    Text("Siguiente ›")
                }
            }
        }
    }
}

/** Encabezado interno para las fichas dentro del visor de detalle. */
@Composable
fun DetailTitulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleLarge,
        color = TextoPrincipal,
        fontWeight = FontWeight.Bold,
        modifier = modifier,
    )
}

/** Etiqueta de sección dentro del visor de detalle. */
@Composable
fun DetailSeccion(texto: String) {
    Spacer(Modifier.height(12.dp))
    Text(
        text = texto,
        style = MaterialTheme.typography.titleSmall,
        color = TextoPrincipal,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(4.dp))
}
