package com.grexid.securityexplorer.features.graph.ui
internal fun graphRelationLabel(value:String,language:String):String {
    if(language!="es")return value
    return when(value){"MemberOf"->"Miembro de";"GenericAll"->"Control total";"GenericWrite"->"Escritura";"WriteDacl"->"Modificar permisos";"WriteOwner"->"Cambiar propietario";"Owns"->"Propietario de";"AddMember"->"Añadir miembro";"ForceChangePassword"->"Cambiar contraseña";"AdminTo"->"Administrador de";"CanRDP"->"Acceso remoto RDP";"CanPSRemote"->"Acceso remoto PowerShell";else->value}
}
internal fun graphTypeLabel(value:String,language:String):String {
    if(language!="es")return value
    return when(value.lowercase()){ "user"->"Usuario";"group"->"Grupo";"computer"->"Equipo";"domain"->"Dominio";"ou"->"Unidad organizativa";else->value }
}
