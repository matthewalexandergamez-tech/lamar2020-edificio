package pe.condominio.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import pe.condominio.app.data.model.Rol

/** Mapa de navegación y visibilidad de menú por rol (§2 y §6). */
enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val roles: Set<Rol>,
) {
    PANEL(
        route = "panel",
        label = "Panel",
        icon = Icons.Filled.Home,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    PAQUETES(
        route = "paquetes",
        label = "Paquetes",
        icon = Icons.Filled.Email,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    VISITAS(
        route = "visitas",
        label = "Visitas",
        icon = Icons.Filled.Person,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    RESERVAS(
        route = "reservas",
        label = "Reservas",
        icon = Icons.Filled.DateRange,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    GASTOS(
        route = "gastos",
        label = "Gastos y cuotas",
        icon = Icons.Filled.ShoppingCart,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    ANUNCIOS(
        route = "anuncios",
        label = "Anuncios",
        icon = Icons.Filled.Notifications,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    CHECKLIST(
        route = "checklist",
        label = "Checklist diario",
        icon = Icons.Filled.CheckCircle,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
    ),
    INCIDENCIAS(
        route = "incidencias",
        label = "Incidencias",
        icon = Icons.Filled.Build,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    BITACORA(
        route = "bitacora",
        label = "Bitácora",
        icon = Icons.Filled.Info,
        roles = setOf(Rol.ADMIN),
    ),
    USUARIOS(
        route = "usuarios",
        label = "Usuarios y deptos.",
        icon = Icons.Filled.AccountCircle,
        roles = setOf(Rol.ADMIN),
    );

    companion object {
        fun visibles(rol: Rol): List<AppDestination> = entries.filter { rol in it.roles }

        fun desdeRuta(ruta: String?): AppDestination? = entries.firstOrNull { it.route == ruta }
    }
}
