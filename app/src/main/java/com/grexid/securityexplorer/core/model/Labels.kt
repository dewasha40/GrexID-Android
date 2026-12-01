package com.grexid.securityexplorer.core.model
import java.util.Locale

internal fun severity(value: String): String = when (value.uppercase(Locale.ROOT)) {
    "CRITICAL" -> "CRÍTICO"
    "HIGH" -> "ALTO"
    "MEDIUM" -> "MEDIO"
    "LOW" -> "BAJO"
    else -> value.ifBlank { "Sin nivel" }
}
internal fun flagText(value: Boolean?): String = when (value) {
    true -> "Sí"; false -> "No"; null -> "No disponible"
}
