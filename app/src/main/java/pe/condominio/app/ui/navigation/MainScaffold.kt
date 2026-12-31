package pe.condominio.app.ui.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pe.condominio.app.R
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AvatarPerfil
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.screens.AnunciosScreen
import pe.condominio.app.ui.screens.BitacoraScreen
import pe.condominio.app.ui.screens.ChecklistScreen
import pe.condominio.app.ui.screens.ComprasScreen
import pe.condominio.app.ui.screens.DanosScreen
import pe.condominio.app.ui.screens.DirectorioScreen
import pe.condominio.app.ui.screens.GastosScreen
import pe.condominio.app.ui.screens.IncidenciasScreen
import pe.condominio.app.ui.screens.InventarioScreen
import pe.condominio.app.ui.screens.MantenimientosScreen
import pe.condominio.app.ui.screens.MantenimientosTecnicosScreen
import pe.condominio.app.ui.screens.MedidoresScreen
import pe.condominio.app.ui.screens.MiPerfilScreen
import pe.condominio.app.ui.screens.PadronScreen
import pe.condominio.app.ui.screens.PanelScreen
import pe.condominio.app.ui.screens.PaquetesScreen
import pe.condominio.app.ui.screens.PlanoComercialScreen
import pe.condominio.app.ui.screens.ReglamentoScreen
import pe.condominio.app.ui.screens.ReservasScreen
import pe.condominio.app.ui.screens.RutinasScreen
import pe.condominio.app.ui.screens.TelefonosEmergenciaScreen
import pe.condominio.app.ui.screens.TrabajosAdicionalesScreen
import pe.condominio.app.ui.screens.VisitasScreen
import pe.condominio.app.ui.theme.AcentoAmbar
import pe.condominio.app.ui.theme.AcentoAmbarFondo
import pe.condominio.app.ui.theme.AcentoAzul
import pe.condominio.app.ui.theme.AcentoAzulFondo
import pe.condominio.app.ui.theme.AcentoCeleste
import pe.condominio.app.ui.theme.AcentoCelesteFondo
import pe.condominio.app.ui.theme.AcentoRosa
import pe.condominio.app.ui.theme.AcentoRosaFondo
import pe.condominio.app.ui.theme.AcentoVerde
import pe.condominio.app.ui.theme.AcentoVerdeFondo
import pe.condominio.app.ui.theme.AcentoVioleta
import pe.condominio.app.ui.theme.AcentoVioletaFondo
import pe.condominio.app.ui.theme.AzulNoche
import pe.condominio.app.ui.theme.AzulNocheClaro
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.DegradadoFin
import pe.condominio.app.ui.theme.DegradadoInicio
import pe.condominio.app.ui.theme.FondoApp
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.LuminanciaIndigo
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoMenu
import pe.condominio.app.ui.theme.TextoMenuSuave
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

/** Ruta del hub «Gestión y más» que agrupa los módulos de gestión. */
const val RUTA_GESTION = "gestion"

private enum class TabInferior(
    val label: String,
    val icon: ImageVector,
    val ruta: String,
) {
    INICIO("Inicio", Icons.Rounded.Home, AppDestination.PANEL.route),
    OPERACION("Operación", Icons.Rounded.Inventory2, AppDestination.PAQUETES.route),
    COMUNIDAD("Comunidad", Icons.Rounded.Group, AppDestination.ANUNCIOS.route),
    MAS("Más", Icons.Rounded.Apps, RUTA_GESTION),
}

private fun tabDesdeRuta(destino: AppDestination?, ruta: String): TabInferior = when {
    ruta == AppDestination.PANEL.route -> TabInferior.INICIO
    ruta == RUTA_GESTION -> TabInferior.MAS
    destino?.grupo == GrupoMenu.OPERACION -> TabInferior.OPERACION
    destino?.grupo == GrupoMenu.COMUNIDAD -> TabInferior.COMUNIDAD
    else -> TabInferior.MAS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    viewModel: CondominioViewModel,
    sesion: Usuario,
    data: AppData,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = backStackEntry?.destination?.route ?: AppDestination.PANEL.route
    val destinoActual = AppDestination.desdeRuta(rutaActual) ?: AppDestination.PANEL
    val visibles = remember(sesion.rol) { AppDestination.visibles(sesion.rol) }
    val tabSeleccionado = tabDesdeRuta(AppDestination.desdeRuta(rutaActual), rutaActual)
    // El Panel tiene su propio Hero a pantalla completa (con botón de menú propio).
    val esPanel = rutaActual == AppDestination.PANEL.route

    val pendientesOffline by viewModel.pendientesOffline.collectAsStateWithLifecycle()
    val sincronizandoOffline by viewModel.sincronizandoOffline.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Avisos globales: guardado en modo sin conexión y sincronización completada.
    LaunchedEffect(Unit) {
        viewModel.avisosOffline.collect { mensaje ->
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
        }
    }

    fun navegarA(ruta: String, comoTab: Boolean = false) {
        if (ruta == rutaActual) return
        navController.navigate(ruta) {
            if (comoTab) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            } else {
                popUpTo(AppDestination.PANEL.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Si por cualquier motivo la ruta actual no pertenece al rol, vuelve al Panel.
    LaunchedEffect(sesion.rol, rutaActual) {
        if (rutaActual == RUTA_GESTION) return@LaunchedEffect
        val destino = AppDestination.desdeRuta(rutaActual) ?: AppDestination.PANEL
        if (sesion.rol !in destino.roles) {
            navController.navigate(AppDestination.PANEL.route) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // En el Plano Comercial los gestos horizontales/verticales son del mapa, no del menú lateral.
        gesturesEnabled = rutaActual != AppDestination.PLANO_COMERCIAL.route,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(308.dp),
                drawerContainerColor = AzulNoche,
                drawerContentColor = TextoMenu,
            ) {
                DrawerContent(
                    sesion = sesion,
                    visibles = visibles,
                    rutaActual = rutaActual,
                    onNavigate = { destino ->
                        navegarA(destino.route)
                        scope.launch { drawerState.close() }
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        viewModel.logout()
                    },
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = FondoApp,
            contentWindowInsets = if (esPanel) {
                WindowInsets(0, 0, 0, 0)
            } else {
                ScaffoldDefaults.contentWindowInsets
            },
            topBar = {
                if (!esPanel) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(DegradadoInicio, DegradadoFin))),
                    ) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = if (rutaActual == RUTA_GESTION) "Gestión y más" else destinoActual.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Abrir menú",
                                        tint = Color.White,
                                    )
                                }
                            },
                            actions = {
                                Box(modifier = Modifier.padding(end = 12.dp)) {
                                    RoleBadge(sesion.rol.label)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                            ),
                        )
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 6.dp,
                ) {
                    TabInferior.entries.forEach { tab ->
                        val seleccionado = tab == tabSeleccionado
                        NavigationBarItem(
                            selected = seleccionado,
                            onClick = { navegarA(tab.ruta, comoTab = true) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Primario,
                                selectedTextColor = Primario,
                                indicatorColor = AcentoAzulFondo,
                                unselectedIconColor = TextoSecundario,
                                unselectedTextColor = TextoSecundario,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            ) {
                if (pendientesOffline > 0) {
                    BannerOffline(
                        pendientes = pendientesOffline,
                        sincronizando = sincronizandoOffline,
                        aplicarPaddingEstado = esPanel,
                        onSincronizar = viewModel::sincronizarOffline,
                    )
                }
                NavHost(
                    navController = navController,
                    startDestination = AppDestination.PANEL.route,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    enterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            slideInHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                            ) { ancho -> ancho / 8 }
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(200)) +
                            slideOutHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                            ) { ancho -> -ancho / 14 }
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            slideInHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing),
                            ) { ancho -> -ancho / 8 }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(200)) +
                            slideOutHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                            ) { ancho -> ancho / 14 }
                    },
                ) {
                composable(AppDestination.PANEL.route) {
                    PanelScreen(
                        data = data,
                        sesion = sesion,
                        viewModel = viewModel,
                        onNavigate = { destino -> navegarA(destino.route) },
                        onOpenMenu = { scope.launch { drawerState.open() } },
                    )
                }
                composable(RUTA_GESTION) {
                    GestionScreen(
                        sesion = sesion,
                        onNavigate = { destino -> navegarA(destino.route) },
                    )
                }
                composable(AppDestination.PERFIL.route) {
                    MiPerfilScreen(sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.PAQUETES.route) {
                    PaquetesScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.VISITAS.route) {
                    VisitasScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.RESERVAS.route) {
                    ReservasScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.GASTOS.route) {
                    GastosScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.MEDIDORES.route) {
                    MedidoresScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.ANUNCIOS.route) {
                    AnunciosScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.DIRECTORIO.route) {
                    DirectorioScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.TELEFONOS_EMERGENCIA.route) {
                    TelefonosEmergenciaScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.PLANO_COMERCIAL.route) {
                    PlanoComercialScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.CHECKLIST.route) {
                    ChecklistScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.INVENTARIO.route) {
                    InventarioScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.COMPRAS.route) {
                    ComprasScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.PADRON.route) {
                    PadronScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.INCIDENCIAS.route) {
                    IncidenciasScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.DANOS.route) {
                    DanosScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.REGLAMENTO.route) {
                    ReglamentoScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                composable(AppDestination.BITACORA.route) {
                    BitacoraScreen(data = data, sesion = sesion)
                }
                composable(AppDestination.RUTINAS.route) {
                    RutinasScreen(viewModel = viewModel, sesion = sesion)
                }
                composable(AppDestination.TRABAJOS_ADICIONALES.route) {
                    TrabajosAdicionalesScreen(viewModel = viewModel, sesion = sesion)
                }
                composable(AppDestination.MANTENIMIENTOS.route) {
                    MantenimientosScreen(viewModel = viewModel, sesion = sesion)
                }
                composable(AppDestination.MANTENIMIENTOS_TECNICOS.route) {
                    MantenimientosTecnicosScreen(data = data, sesion = sesion, viewModel = viewModel)
                }
                }
            }
        }
    }
}

/** Banner discreto de cabecera con los registros del conserje pendientes de sincronizar. */
@Composable
private fun BannerOffline(
    pendientes: Int,
    sincronizando: Boolean,
    aplicarPaddingEstado: Boolean,
    onSincronizar: () -> Unit,
) {
    val texto = if (pendientes == 1) {
        "⏳ 1 registro pendiente de sincronizar"
    } else {
        "⏳ $pendientes registros pendientes de sincronizar"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AcentoAmbarFondo)
            .then(if (aplicarPaddingEstado) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = texto,
            modifier = Modifier.weight(1f),
            color = AcentoAmbar,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (sincronizando) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = AcentoAmbar,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = "Sincronizar ahora",
                color = AzulNoche,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSincronizar)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun DrawerContent(
    sesion: Usuario,
    visibles: List<AppDestination>,
    rutaActual: String,
    onNavigate: (AppDestination) -> Unit,
    onLogout: () -> Unit,
) {
    val grupos = GrupoMenu.entries
        .map { grupo -> grupo to visibles.filter { it.grupo == grupo } }
        .filter { it.second.isNotEmpty() }
    val grupoActual = AppDestination.desdeRuta(rutaActual)?.grupo
    var expandidos by remember(sesion.rol) {
        mutableStateOf(
            setOfNotNull(grupoActual ?: grupos.firstOrNull()?.first),
        )
    }
    LaunchedEffect(grupoActual) {
        if (grupoActual != null && grupoActual !in expandidos) {
            expandidos = expandidos + grupoActual
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_edificio),
                contentDescription = "Logo de La Mar 2020",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .shadow(8.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "La Mar 2020",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Control de edificio",
                    color = TextoMenuSuave,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            val esPerfil = rutaActual == AppDestination.PERFIL.route
            NavigationDrawerItem(
                label = {
                    Text(
                        text = AppDestination.PERFIL.label,
                        fontWeight = if (esPerfil) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                },
                selected = esPerfil,
                onClick = { onNavigate(AppDestination.PERFIL) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Color.Transparent,
                    selectedTextColor = Color.White,
                    selectedIconColor = Color.White,
                    unselectedContainerColor = Color.Transparent,
                    unselectedTextColor = TextoMenu,
                    unselectedIconColor = TextoMenuSuave,
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                    .then(
                        if (esPerfil) {
                            Modifier.drawBehind {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            LuminanciaCian.copy(alpha = 0.36f),
                                            LuminanciaIndigo.copy(alpha = 0.30f),
                                        ),
                                    ),
                                    cornerRadius = CornerRadius(
                                        size.height / 2f,
                                        size.height / 2f,
                                    ),
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
            Spacer(Modifier.height(6.dp))
            grupos.forEach { (grupo, destinos) ->
                val abierto = grupo in expandidos
                val rotacion by animateFloatAsState(
                    targetValue = if (abierto) 180f else 0f,
                    label = "chevron",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            expandidos = if (abierto) expandidos - grupo else expandidos + grupo
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = grupo.icono,
                        contentDescription = null,
                        tint = TextoMenuSuave,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = grupo.titulo,
                        color = TextoMenu,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = destinos.size.toString(),
                        color = TextoMenuSuave,
                        fontSize = 11.sp,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (abierto) "Contraer" else "Desplegar",
                        tint = TextoMenuSuave,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(rotacion),
                    )
                }
                AnimatedVisibility(visible = abierto) {
                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                        destinos.forEach { destino ->
                            val estaSeleccionado = destino.route == rutaActual
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = destino.label,
                                        fontWeight = if (estaSeleccionado) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                    )
                                },
                                selected = estaSeleccionado,
                                onClick = { onNavigate(destino) },
                                icon = {
                                    Icon(
                                        imageVector = destino.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color.Transparent,
                                    selectedTextColor = Color.White,
                                    selectedIconColor = Color.White,
                                    unselectedContainerColor = Color.Transparent,
                                    unselectedTextColor = TextoMenu,
                                    unselectedIconColor = TextoMenuSuave,
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                                    .then(
                                        if (estaSeleccionado) {
                                            Modifier.drawBehind {
                                                drawRoundRect(
                                                    brush = Brush.horizontalGradient(
                                                        listOf(
                                                            LuminanciaCian.copy(alpha = 0.36f),
                                                            LuminanciaIndigo.copy(alpha = 0.30f),
                                                        ),
                                                    ),
                                                    cornerRadius = CornerRadius(
                                                        size.height / 2f,
                                                        size.height / 2f,
                                                    ),
                                                )
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            onClick = { onNavigate(AppDestination.PERFIL) },
            color = AzulNocheClaro,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarPerfil(
                    nombre = sesion.nombre,
                    fotoArchivo = sesion.fotoArchivo,
                    version = sesion.fotoVersion,
                    tamano = 42.dp,
                    borde = Color.White.copy(alpha = 0.35f),
                    acento = Color(0xFF7DD3FC),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sesion.nombre,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoleBadge(sesion.rol.label)
                        if (!sesion.depto.isNullOrBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Depto. ${sesion.depto}",
                                color = TextoMenu,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = TextoMenu,
            ),
            border = BorderStroke(1.dp, Color(0xFF2B4A8A)),
        ) {
            Text(text = "Cerrar sesión", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GestionScreen(
    sesion: Usuario,
    onNavigate: (AppDestination) -> Unit,
) {
    val visibles = remember(sesion.rol) {
        AppDestination.visibles(sesion.rol).filter { it.grupo != null }
    }
    val grupos = GrupoMenu.entries
        .map { grupo -> grupo to visibles.filter { it.grupo == grupo } }
        .filter { it.second.isNotEmpty() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Gestión y más",
                icono = Icons.Rounded.Apps,
                subtitulo = "Todos los módulos disponibles para tu rol (${sesion.rol.label}). Toca uno para abrirlo.",
            )
        }
        grupos.forEach { (grupo, destinos) ->
            item(key = "titulo_${grupo.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(azulPastel(grupo).first),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = grupo.icono,
                            contentDescription = null,
                            tint = azulPastel(grupo).second,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = grupo.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            item(key = "grid_${grupo.name}") {
                AppCard(modifier = Modifier.animateContentSize()) {
                    destinos.chunked(2).forEachIndexed { indiceFila, fila ->
                        if (indiceFila > 0) Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            fila.forEach { destino ->
                                ModuloCard(
                                    destino = destino,
                                    onClick = { onNavigate(destino) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuloCard(
    destino: AppDestination,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acento = azulPastel(destino.grupo ?: GrupoMenu.OPERACION)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FondoApp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(acento.first),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = destino.icon,
                contentDescription = null,
                tint = acento.second,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = destino.label,
            style = MaterialTheme.typography.labelMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun azulPastel(grupo: GrupoMenu): Pair<Color, Color> = when (grupo) {
    GrupoMenu.OPERACION -> AcentoAzulFondo to AcentoAzul
    GrupoMenu.COMUNIDAD -> AcentoVerdeFondo to AcentoVerde
    GrupoMenu.MANTENIMIENTO -> AcentoAmbarFondo to AcentoAmbar
    GrupoMenu.PRIVADO -> AcentoVioletaFondo to AcentoVioleta
}
