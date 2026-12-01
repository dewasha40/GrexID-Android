package com.grexid.securityexplorer.core.ui

import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit

internal val LocalLanguage = staticCompositionLocalOf { "es" }
internal val LocalDataMode = staticCompositionLocalOf { "REAL" }
internal object UiTranslations {
    private val labels = mapOf(
        "El detalle recibido no corresponde a esta solución." to "The returned detail does not match this solution.",
        "El análisis recibido no corresponde a esta consulta." to "The returned snapshot does not match this request.",
        "No se pudo cargar el detalle." to "Could not load the detail.",
        "TEST · Solución simulada no disponible." to "TEST · Simulated solution unavailable.",
        "No se pudo obtener una respuesta válida de la API. Vuelve a intentarlo." to "Could not obtain a valid API response. Please retry.",
        "Falta configurar la clave API en Ajustes." to "Configure your API key in Settings.",
        "Introduce una clave API de GrexID válida." to "Enter a valid GrexID API key.",
        "GrexID rechazó la clave API. Compruébala en Ajustes." to "GrexID rejected the API key. Check it in Settings.",
        "No se pudo conectar con GrexID. Comprueba Internet." to "Could not connect to GrexID. Check your Internet connection.",
        "GrexID ha tardado demasiado. Comprueba la conexión." to "GrexID took too long to respond. Check your connection.",
        "No se pudo resolver la dirección de GrexID." to "Could not resolve the GrexID address.",
        "No se pudo establecer una conexión segura con GrexID." to "Could not establish a secure connection to GrexID.",
        "GrexID devolvió una respuesta JSON no válida." to "GrexID returned an invalid JSON response.",
        "No se pudo leer la clave guardada. Configúrala de nuevo en Ajustes." to "Could not read the saved key. Configure it again in Settings.",
        "No se pudo completar el cambio de clave. Reinicia la app y vuelve a intentarlo." to "Could not complete the key change. Restart the app and retry.",
        "Inicio" to "Home", "La alerta o el recurso no existe o no está disponible para esta clave." to "The alert or resource does not exist or is not available to this key.",
        "No se pudo comunicar con el backend. Comprueba la conexión." to "Could not communicate with the backend. Check the connection.",
        "El backend devolvió una respuesta JSON no válida." to "The backend returned an invalid JSON response.",
        "No se pudieron cargar los datos. Vuelve a intentarlo." to "Could not load data. Please retry.", "Todas las consultas se completaron correctamente." to "All queries completed successfully.",
        "Comprobando conexión…" to "Checking connection…", "No se pudo conectar o leer la respuesta. Comprueba el backend del PC." to "Could not connect or read the response. Check the PC backend.", "consultando" to "checking", "consulta completada" to "query completed",
        "sin conexión" to "offline", "sin respuesta" to "no response",
        "Todavía no hay consultas registradas." to "No requests have been recorded yet.",
        "Recuentos del directorio accesible con esta clave. Ruta DA indica usuarios con ruta de ataque, no el número de rutas." to "Counts for the directory reachable by this key. DA indicates users with an attack path, not the number of paths.",
        "No se pudo leer la copia local." to "Could not read the local copy.",
        "No se pudo guardar la copia local." to "Could not save the local copy.", "Explorer" to "Explorer", "Soluciones" to "Solutions", "Ajustes" to "Settings",
        "Usuarios" to "Users", "Grupos" to "Groups", "Grupos Tier 0" to "Tier 0 groups",
        "Usuarios con ruta DA" to "Users with DA attack path", "Alertas" to "Alerts", "Empresas" to "Companies",
        "Actualizar datos" to "Refresh data", "Entendido" to "Dismiss", "Reintentar" to "Retry",
        "No disponible" to "Unavailable", "Sin nivel" to "Unspecified", "Sí" to "Yes", "No" to "No",
        "CRÍTICO" to "CRITICAL", "ALTO" to "HIGH", "MEDIO" to "MEDIUM", "BAJO" to "LOW",
        "CONEXIÓN API" to "API CONNECTION", "ALERTAS DE SEGURIDAD" to "SECURITY ALERTS",
        "ENTORNO ANALIZADO" to "ANALYZED ENVIRONMENT", "Alertas de GrexID" to "GrexID alerts",
        "EXPLORADOR DE IDENTIDADES" to "IDENTITY EXPLORER", "Buscar en el directorio" to "Search directory",
        "SOLUCIONES DE REMEDIACIÓN" to "REMEDIATION SOLUTIONS", "CONEXIÓN Y EMPRESAS" to "CONNECTION AND COMPANIES",
        "Conexión" to "Connection", "Empresa accesible" to "Accessible company", "Diagnóstico de conexión" to "Connection diagnostics",
        "No hay soluciones accesibles." to "No accessible solutions.", "Cargando soluciones…" to "Loading solutions…",
        "La API devuelve hasta 100 soluciones por consulta." to "The API returns up to 100 solutions per request.",
        "Índice global de riesgo: no disponible en la API consultada." to "Global risk index: unavailable in the current API.",
        "Conexión API correcta" to "API connection successful", "Comprobando conexión" to "Checking connection",
        "Conexión API incompleta" to "Partial API connection", "No hay conexión con la API" to "No API connection",
        "Los datos podrían estar desactualizados. Puedes continuar viendo la última copia disponible." to "Data may be outdated. You can continue viewing the latest saved copy.",
        "No hay datos guardados para consultar sin conexión." to "No saved data is available offline.",
        "Datos no actualizados · toca CONEXIÓN API para ver el motivo" to "Data is outdated · tap API CONNECTION for details",
        "Todos los datos son simulados. No se consulta GrexID." to "All data is simulated. GrexID is not contacted.",
        "API desactivada por el usuario. Solo datos guardados." to "API access disabled by the user. Saved data only."
    )
    fun translate(text: String, language: String): String {
        if (language != "en") return text
        labels[text]?.let { return it }
        val statusAt = text.indexOf(" (HTTP ")
        if (statusAt > 0) labels[text.substring(0, statusAt)]?.let { return it + text.substring(statusAt) }
        // Only applied to UI-generated labels/messages, never raw entity names or API descriptions.
        val namedText = Regex("\\b(Alertas|Usuarios|Grupos|Soluciones|Empresas)\\b").replace(text) { labels[it.value] ?: it.value }
        return namedText.replace(" críticas · ", " critical · ").replace(" altas", " high")
            .replace(" soluciones recibidas", " solutions received").replace(" objetos de alto impacto", " high-impact objects")
            .replace(" coincidencias", " matches").replace(" · consulta completada", " · query completed")
            .replace("Alertas:", "Alerts:").replace("Usuarios:", "Users:").replace("Grupos:", "Groups:").replace("Soluciones:", "Solutions:")
            .replace("consulta completada", "query completed").replace("consultando", "checking")
            .replace("No se pudo cargar el detalle.", "Could not load the alert detail.")
            .replace("No hay detalle guardado para esta alerta. API desactivada.", "No saved detail for this alert. API access is disabled.")
            .replace("TEST · Simulación: backend sin conexión.", "TEST · Simulation: backend offline.")
            .replace("TEST · Simulación: permiso denegado (HTTP 403).", "TEST · Simulation: permission denied (HTTP 403).")
            .replace("TEST · Simulación: límite de peticiones (HTTP 429).", "TEST · Simulation: request limit (HTTP 429).")
            .replace("Datos guardados desde: ", "Data saved since: ")
            .replace("Últimos datos disponibles desde: ", "Latest saved data since: ")
            .replace("Consulta: ", "Query: ").replace("Secciones afectadas: ", "Affected sections: ")
            .replace("No se puede conectar con el backend del PC. Comprueba que esté abierto y el enlace del emulador esté activo.",
                "Cannot connect to the PC backend. Check that it is running and the emulator link is active.")
            .replace("La conexión ha agotado el tiempo de espera. Comprueba la red y el backend.", "Connection timed out. Check the network and backend.")
            .replace("La clave no tiene permisos para esta consulta.", "The key does not have permission for this query.")
            .replace("La clave no tiene permiso para esta consulta.", "The key does not have permission for this query.")
            .replace("Falta configurar GREXID_API_KEY en el entorno local.", "GREXID_API_KEY is not configured in the local environment.")
            .replace("GrexID rechazó la autenticación del backend.", "GrexID rejected backend authentication.")
            .replace("Límite de peticiones de GrexID alcanzado.", "GrexID request limit reached.")
            .replace("GrexID ha tardado demasiado.", "GrexID took too long to respond.")
            .replace("No se pudo conectar con GrexID.", "Could not connect to GrexID.")
            .replace("API desactivada por el usuario. Solo datos guardados.", "API disabled by the user. Saved data only.")
    }
}
@Composable internal fun tr(spanish: String, english: String = ""): String =
    if (LocalLanguage.current == "en" && english.isNotBlank()) english else UiTranslations.translate(spanish, LocalLanguage.current)
@Composable internal fun UiText(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified, lineHeight: TextUnit = TextUnit.Unspecified) {
    Text(text = tr(text), modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight, letterSpacing = letterSpacing, lineHeight = lineHeight)
}






