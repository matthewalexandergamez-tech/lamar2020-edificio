package pe.condominio.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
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
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    PAQUETES(
        route = "paquetes",
        label = "Paquetes",
        icon = Icons.Filled.Email,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    VISITAS(
        route = "visitas",
        label = "Accesos y visitas",
        icon = Icons.Filled.Person,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    RESERVAS(
        route = "reservas",
        label = "Reservas",
        icon = Icons.Filled.DateRange,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    GASTOS(
        route = "gastos",
        label = "Gastos y cuotas",
        icon = Icons.Filled.ShoppingCart,
        roles = setOf(Rol.ADMIN, Rol.PROPIETARIO),
    ),
    TRABAJOS_ADICIONALES(
        route = "trabajos_adicionales",
        label = "Mis trabajos adicionales",
        icon = Icons.Filled.Build,
        roles = setOf(Rol.CONSERJE),
    ),
    MANTENIMIENTOS(
        route = "mantenimientos",
        label = "Mantenimientos y alarmas",
        icon = Icons.Filled.Warning,
        roles = setOf(Rol.CONSERJE),
    ),
    MANTENIMIENTOS_TECNICOS(
        route = "mantenimientos_tecnicos",
        label = "Mantenimientos técnicos",
        icon = Icons.Filled.Build,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
    ),
    MEDIDORES(
        route = "medidores",
        label = "Medidores",
        icon = Icons.Filled.Settings,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    ANUNCIOS(
        route = "anuncios",
        label = "Anuncios",
        icon = Icons.Filled.Notifications,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    DIRECTORIO(
        route = "directorio",
        label = "Directorio y servicios",
        icon = Icons.Filled.Phone,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    TELEFONOS_EMERGENCIA(
        route = "telefonos_emergencia",
        label = "Teléfonos de emergencia",
        icon = Icons.Filled.Phone,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    PLANO_COMERCIAL(
        route = "plano_comercial",
        label = "Plano comercial",
        icon = Icons.Filled.Home,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    CHECKLIST(
        route = "checklist",
        label = "Checklist diario",
        icon = Icons.Filled.CheckCircle,
        roles = setOf(Rol.CONSERJE),
    ),
    INVENTARIO(
        route = "inventario",
        label = "Inventario",
        icon = Icons.Filled.List,
        roles = setOf(Rol.CONSERJE),
    ),
    COMPRAS(
        route = "compras",
        label = "Compras y reembolsos",
        icon = Icons.Filled.Send,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
    ),
    PADRON(
        route = "padron",
        label = "Padrón y residentes",
        icon = Icons.Filled.AccountCircle,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
    ),
    INCIDENCIAS(
        route = "incidencias",
        label = "Incidencias",
        icon = Icons.Filled.Build,
        roles = setOf(Rol.ADMIN, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    DANOS(
        route = "danos",
        label = "Daños y reparaciones",
        icon = Icons.Filled.Warning,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
    ),
    REGLAMENTO(
        route = "reglamento",
        label = "Reglamento y convivencia",
        icon = Icons.Filled.Info,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    BITACORA(
        route = "bitacora",
        label = "Bitácora",
        icon = Icons.Filled.Info,
        roles = setOf(Rol.ADMIN),
    ),
    RUTINAS(
        route = "rutinas",
        label = "Mis rutinas",
        icon = Icons.Filled.PlayArrow,
        roles = setOf(Rol.CONSERJE),
    );

    companion object {
        fun visibles(rol: Rol): List<AppDestination> = entries.filter { rol in it.roles }

        fun desdeRuta(ruta: String?): AppDestination? = entries.firstOrNull { it.route == ruta }
    }
}
