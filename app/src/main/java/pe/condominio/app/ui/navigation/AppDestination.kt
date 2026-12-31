package pe.condominio.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.ui.graphics.vector.ImageVector
import pe.condominio.app.data.model.Rol

/** Categorías desplegables del menú lateral y del hub «Gestión y más». */
enum class GrupoMenu(val titulo: String, val icono: ImageVector) {
    OPERACION("Recepción y control", Icons.Rounded.Inventory2),
    COMUNIDAD("Edificio y comunidad", Icons.Rounded.Storefront),
    MANTENIMIENTO("Mantenimiento y stock", Icons.Rounded.Construction),
    PRIVADO("Mi espacio privado", Icons.Rounded.MonetizationOn),
}

/** Mapa de navegación y visibilidad de menú por rol (§2 y §6). */
enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val roles: Set<Rol>,
    val grupo: GrupoMenu? = null,
) {
    PANEL(
        route = "panel",
        label = "Panel",
        icon = Icons.Rounded.Home,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    PERFIL(
        route = "perfil",
        label = "Mi Perfil",
        icon = Icons.Rounded.Person,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
    ),
    PAQUETES(
        route = "paquetes",
        label = "Paquetes",
        icon = Icons.Rounded.Inventory2,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.OPERACION,
    ),
    VISITAS(
        route = "visitas",
        label = "Accesos y visitas",
        icon = Icons.Rounded.Badge,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.OPERACION,
    ),
    RESERVAS(
        route = "reservas",
        label = "Reservas",
        icon = Icons.Rounded.OutdoorGrill,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.OPERACION,
    ),
    MEDIDORES(
        route = "medidores",
        label = "Medidores",
        icon = Icons.Rounded.Speed,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO),
        grupo = GrupoMenu.OPERACION,
    ),
    CHECKLIST(
        route = "checklist",
        label = "Checklist diario",
        icon = Icons.Rounded.CheckCircle,
        roles = setOf(Rol.CONSERJE),
        grupo = GrupoMenu.OPERACION,
    ),
    ANUNCIOS(
        route = "anuncios",
        label = "Anuncios",
        icon = Icons.Rounded.Campaign,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    DIRECTORIO(
        route = "directorio",
        label = "Directorio y servicios",
        icon = Icons.Rounded.Storefront,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    TELEFONOS_EMERGENCIA(
        route = "telefonos_emergencia",
        label = "Teléfonos de emergencia",
        icon = Icons.Rounded.Emergency,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    PLANO_COMERCIAL(
        route = "plano_comercial",
        label = "Plano comercial",
        icon = Icons.Rounded.Explore,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    REGLAMENTO(
        route = "reglamento",
        label = "Reglamento y convivencia",
        icon = Icons.Rounded.Gavel,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    PADRON(
        route = "padron",
        label = "Padrón y residentes",
        icon = Icons.Rounded.Group,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    INCIDENCIAS(
        route = "incidencias",
        label = "Incidencias",
        icon = Icons.Rounded.ReportProblem,
        roles = setOf(Rol.ADMIN, Rol.PROPIETARIO, Rol.INQUILINO),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    DANOS(
        route = "danos",
        label = "Daños y reparaciones",
        icon = Icons.Rounded.Lightbulb,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
        grupo = GrupoMenu.COMUNIDAD,
    ),
    MANTENIMIENTOS(
        route = "mantenimientos",
        label = "Mantenimientos y alarmas",
        icon = Icons.Rounded.NotificationsActive,
        roles = setOf(Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    MANTENIMIENTOS_TECNICOS(
        route = "mantenimientos_tecnicos",
        label = "Mantenimientos técnicos",
        icon = Icons.Rounded.BuildCircle,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    INVENTARIO(
        route = "inventario",
        label = "Inventario",
        icon = Icons.Rounded.Construction,
        roles = setOf(Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    COMPRAS(
        route = "compras",
        label = "Compras y reembolsos",
        icon = Icons.Rounded.ShoppingCart,
        roles = setOf(Rol.ADMIN, Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    TRABAJOS_ADICIONALES(
        route = "trabajos_adicionales",
        label = "Mis trabajos adicionales",
        icon = Icons.Rounded.WorkHistory,
        roles = setOf(Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    RUTINAS(
        route = "rutinas",
        label = "Mis rutinas",
        icon = Icons.Rounded.Timer,
        roles = setOf(Rol.CONSERJE),
        grupo = GrupoMenu.MANTENIMIENTO,
    ),
    GASTOS(
        route = "gastos",
        label = "Gastos y cuotas",
        icon = Icons.Rounded.MonetizationOn,
        roles = setOf(Rol.ADMIN, Rol.PROPIETARIO),
        grupo = GrupoMenu.PRIVADO,
    ),
    BITACORA(
        route = "bitacora",
        label = "Bitácora",
        icon = Icons.Rounded.History,
        roles = setOf(Rol.ADMIN),
        grupo = GrupoMenu.PRIVADO,
    );

    companion object {
        fun visibles(rol: Rol): List<AppDestination> = entries.filter { rol in it.roles }

        fun visiblesEn(rol: Rol, grupo: GrupoMenu): List<AppDestination> =
            entries.filter { rol in it.roles && it.grupo == grupo }

        fun desdeRuta(ruta: String?): AppDestination? = entries.firstOrNull { it.route == ruta }
    }
}
