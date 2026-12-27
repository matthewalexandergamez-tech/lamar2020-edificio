package pe.condominio.app.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pe.condominio.app.R
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.screens.AnunciosScreen
import pe.condominio.app.ui.screens.BitacoraScreen
import pe.condominio.app.ui.screens.ChecklistScreen
import pe.condominio.app.ui.screens.ComprasScreen
import pe.condominio.app.ui.screens.DanosScreen
import pe.condominio.app.ui.screens.DashboardScreen
import pe.condominio.app.ui.screens.DirectorioScreen
import pe.condominio.app.ui.screens.GastosScreen
import pe.condominio.app.ui.screens.IncidenciasScreen
import pe.condominio.app.ui.screens.InventarioScreen
import pe.condominio.app.ui.screens.MantenimientosScreen
import pe.condominio.app.ui.screens.MantenimientosTecnicosScreen
import pe.condominio.app.ui.screens.MedidoresScreen
import pe.condominio.app.ui.screens.PadronScreen
import pe.condominio.app.ui.screens.PaquetesScreen
import pe.condominio.app.ui.screens.PlanoComercialScreen
import pe.condominio.app.ui.screens.ReglamentoScreen
import pe.condominio.app.ui.screens.ReservasScreen
import pe.condominio.app.ui.screens.RutinasScreen
import pe.condominio.app.ui.screens.TelefonosEmergenciaScreen
import pe.condominio.app.ui.screens.TrabajosAdicionalesScreen
import pe.condominio.app.ui.screens.VisitasScreen
import pe.condominio.app.ui.theme.AzulNoche
import pe.condominio.app.ui.theme.AzulNocheClaro
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.FondoApp
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoMenu
import pe.condominio.app.ui.theme.TextoMenuSuave
import pe.condominio.app.ui.theme.TextoPrincipal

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

    // Si por cualquier motivo la ruta actual no pertenece al rol, vuelve al Panel.
    LaunchedEffect(sesion.rol, rutaActual) {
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
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = AzulNoche,
                drawerContentColor = TextoMenu,
            ) {
                DrawerContent(
                    sesion = sesion,
                    visibles = visibles,
                    rutaActual = destinoActual.route,
                    onNavigate = { destino ->
                        if (destino.route != destinoActual.route) {
                            navController.navigate(destino.route) {
                                popUpTo(AppDestination.PANEL.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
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
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White),
                ) {
                    TopAppBar(
                        title = {
                            Text(
                                text = destinoActual.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Abrir menú",
                                )
                            }
                        },
                        actions = {
                            Box(modifier = Modifier.padding(end = 12.dp)) {
                                RoleBadge(sesion.rol.label)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.White,
                            titleContentColor = TextoPrincipal,
                            navigationIconContentColor = TextoPrincipal,
                        ),
                    )
                    HorizontalDivider(color = Borde)
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppDestination.PANEL.route,
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            ) {
                composable(AppDestination.PANEL.route) {
                    DashboardScreen(data = data, sesion = sesion)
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

@Composable
private fun DrawerContent(
    sesion: Usuario,
    visibles: List<AppDestination>,
    rutaActual: String,
    onNavigate: (AppDestination) -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 20.dp),
    ) {
        Text(
            text = "🏢 ${stringResource(R.string.app_name)}",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Control de edificio",
            color = TextoMenuSuave,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            visibles.forEach { destino ->
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = destino.label,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    selected = destino.route == rutaActual,
                    onClick = { onNavigate(destino) },
                    icon = {
                        Icon(
                            imageVector = destino.icon,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = Primario,
                        selectedTextColor = Color.White,
                        selectedIconColor = Color.White,
                        unselectedContainerColor = Color.Transparent,
                        unselectedTextColor = TextoMenu,
                        unselectedIconColor = TextoMenu,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            color = AzulNocheClaro,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = sesion.nombre,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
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
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(10.dp),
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
