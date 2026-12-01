package com.grexid.securityexplorer.features.solutions.model

/** Localize known API-generated prose only. Object names and unknown text stay untouched. */
internal fun recommendationText(original:String,language:String):String {
    if(language!="es")return original
    val match=Regex("^Removing this (membership|ace) blocks (\\d+) user\\(s\\) from their only path to Domain Admin\\.$").matchEntire(original.trim()) ?: return original
    val count=match.groupValues[2];val action=if(match.groupValues[1]=="membership")"esta pertenencia al grupo" else "esta entrada de control de acceso (ACE)"
    return if(count=="1")"Eliminar $action interrumpe la única ruta de 1 usuario hacia administrador del dominio."
        else "Eliminar $action interrumpe la única ruta de $count usuarios hacia administrador del dominio."
}
