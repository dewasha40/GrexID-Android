package com.grexid.securityexplorer.features.solutions.model
/** Counts refer to directory identities, never physical people. Summarize only returned rows. */
internal fun affectedListCaption(rows:List<AffectedIdentity>,language:String):String {
    val es=language=="es"
    val types=rows.groupingBy{when(it.type.lowercase()){"user"->"user";"group"->"group";"computer"->"computer";else->"other"}}.eachCount()
    val parts=types.entries.map{(type,n)->when(type){
        "user"->"$n "+if(es){if(n==1)"cuenta de usuario" else "cuentas de usuario"}else{if(n==1)"user account" else "user accounts"}
        "group"->"$n "+if(es){if(n==1)"grupo" else "grupos"}else{if(n==1)"group" else "groups"}
        "computer"->"$n "+if(es){if(n==1)"equipo" else "equipos"}else{if(n==1)"computer" else "computers"}
        else->"$n "+if(es){if(n==1)"objeto de otro tipo o sin tipo informado" else "objetos de otro tipo o sin tipo informado"}else{if(n==1)"other or unspecified object" else "other or unspecified objects"}
    }}
    return if(es)"Identidades incluidas en la lista enviada por GrexID: ${rows.size}."+(if(parts.isEmpty())"" else "\nDesglose: ${parts.joinToString(", ")}.")
        else "Identities included in the list sent by GrexID: ${rows.size}."+(if(parts.isEmpty())"" else "\nBreakdown: ${parts.joinToString(", ")}.")
}
