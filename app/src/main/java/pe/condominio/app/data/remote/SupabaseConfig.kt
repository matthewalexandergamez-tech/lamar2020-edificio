package pe.condominio.app.data.remote

import pe.condominio.app.BuildConfig

/**
 * Configuración pública de Supabase.
 *
 * Los valores se inyectan al compilar desde local.properties:
 *   SUPABASE_URL=https://xxxx.supabase.co
 *   SUPABASE_ANON_KEY=...
 *
 * Si faltan, la app sigue funcionando con el repositorio local de demostración.
 * Nunca debe usarse aquí la service_role key.
 */
object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val configurado: Boolean
        get() = (url.startsWith("https://") || url.startsWith("http://")) && anonKey.isNotBlank()
}
