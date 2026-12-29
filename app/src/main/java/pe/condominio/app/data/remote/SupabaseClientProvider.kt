package pe.condominio.app.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.PropertyConversionMethod
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

/** Cliente Supabase único para toda la app. */
object SupabaseClientProvider {
    private var cliente: SupabaseClient? = null

    @Synchronized
    fun obtener(): SupabaseClient {
        cliente?.let { return it }

        val nuevo = createSupabaseClient(SupabaseConfig.url, SupabaseConfig.anonKey) {
            defaultSerializer = KotlinXSerializer(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = false
                },
            )

            install(Auth) {
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
                autoSaveToStorage = true
            }

            install(Postgrest) {
                defaultSchema = "condominio"
                propertyConversionMethod = PropertyConversionMethod.NONE
            }

            install(Realtime)

            install(Storage)
        }
        cliente = nuevo
        return nuevo
    }
}
