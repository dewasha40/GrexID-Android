package com.grexid.securityexplorer.features.solutions.model

/** Exact server wording templates, never word replacement inside identity names. Unknown wording is not guessed. */
internal fun remediationText(original:String,language:String):String? {
    if(language!="es")return original
    val text=original.trim()
    val types=mapOf("a user account" to "una cuenta de usuario","a group" to "un grupo",
        "a computer" to "un equipo","an organizational unit" to "una unidad organizativa","a GPO" to "una directiva de grupo")
    fun match(pattern:String)=Regex(pattern,RegexOption.DOT_MATCHES_ALL).matchEntire(text)?.groupValues
    match("(.+) \\((a user account|a group|a computer|an organizational unit|a GPO)\\) holds the (.+) permission over (.+) \\((a user account|a group|a computer|an organizational unit|a GPO)\\)\\.")?.let {
        return "${it[1]} (${types[it[2]]}) tiene el permiso ${it[3]} sobre ${it[4]} (${types[it[5]]})."
    }
    match("(.+) \\((a user account|a group|a computer)\\) is a member of (.+) \\(a group\\)\\.")?.let {
        return "${it[1]} (${types[it[2]]}) pertenece al grupo ${it[3]}."
    }
    val only="(\\d+) accounts? could use this as a stepping stone to become Domain Admins, and this is (?:their|its) only way there — removing it closes that route completely\\."
    val alternatives="Another (\\d+) accounts? could also use it, but (?:they have|it has) other routes as well, so (?:they|it) would still be able to reach Domain Admins another way\\."
    match("$only(?: $alternatives)?")?.let {
        val n=it[1]
        val base=if(n=="1")"Una cuenta podría usar esta relación para alcanzar privilegios de administrador del dominio. Es su única ruta; eliminar la relación la interrumpe por completo."
            else "$n cuentas podrían usar esta relación para alcanzar privilegios de administrador del dominio. Es su única ruta; eliminar la relación la interrumpe por completo."
        val more=it.getOrNull(2).orEmpty()
        return base+if(more.isBlank())"" else " Otras $more cuentas también podrían usarla, pero conservarían rutas alternativas para alcanzar esos privilegios."
    }
    match("(\\d+) accounts? (?:holds|hold) this permission directly, with no other way of reaching the same thing, so removing it would leave (?:it|them) without that access\\.")?.let {
        return if(it[1]=="1")"Una cuenta tiene este permiso directamente y no dispone de otra vía equivalente. Eliminarlo le haría perder ese acceso."
            else "${it[1]} cuentas tienen este permiso directamente y no disponen de otra vía equivalente. Eliminarlo les haría perder ese acceso."
    }
    match("We have been recording directory changes since (.+), (\\d+) days?, and in that time none of (?:these accounts|the account that holds it|the accounts that hold it) has used it against this target\\. That is a good sign, though it is not proof: a permission can be needed rarely\\.")?.let {
        val date=spanishRemediationDate(it[1]) ?: return null
        return "Se registran cambios del directorio desde el $date (${it[2]} días). Durante ese periodo no se ha registrado el uso de este permiso sobre el destino por esas cuentas. Es una señal favorable, pero no demuestra que el permiso sea innecesario: podría utilizarse con poca frecuencia."
    }
    match("(\\d+) further accounts appear in this analysis, but they do not hold this permission at all — they could only reach it by attacking something else first\\. Nothing changes for (?:they|them): the same people keep the same access on Monday morning\\.")?.let {
        return "En este análisis aparecen otras ${it[1]} cuentas que no tienen este permiso. Solo podrían alcanzarlo comprometiendo antes otro objeto. Su acceso actual no cambia: las mismas personas conservan los mismos permisos."
    }
    val exact=mapOf(
        "More attack routes are closed than people are left without access, so the trade is in your favour." to "Se cierran más rutas de ataque que cuentas se quedan sin acceso; por eso el balance es favorable.",
        "This needs a human decision before it is applied — open the solution for the reason." to "Se necesita una decisión humana antes de aplicar esta corrección. Consulta su explicación.",
        "This principal loses the removed permission. No equivalent right reaches the same target by another route." to "Esta identidad pierde el permiso eliminado. No dispone de otro derecho equivalente sobre el mismo destino.",
        "No account loses access." to "Ninguna cuenta pierde acceso.",
        "No accounts lose access." to "Ninguna cuenta pierde acceso."
    )
    return exact[text]
}
internal fun lostRightsText(original:String,language:String):String? {
    if(language!="es")return original
    val match=Regex("([A-Za-z][A-Za-z0-9_]*) on (.+)").matchEntire(original.trim()) ?: return null
    return "${match.groupValues[1]} sobre ${match.groupValues[2]}"
}
private fun spanishRemediationDate(original:String):String? {
    val months=listOf("January","February","March","April","May","June","July","August","September","October","November","December")
    val spanish=listOf("enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre")
    val match=Regex("(\\d{1,2}) ([A-Za-z]+) (\\d{4})").matchEntire(original) ?: return null
    val month=months.indexOf(match.groupValues[2]);if(month<0)return null
    return "${match.groupValues[1]} de ${spanish[month]} de ${match.groupValues[3]}"
}
