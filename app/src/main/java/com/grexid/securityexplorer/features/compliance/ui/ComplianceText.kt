package com.grexid.securityexplorer.features.compliance.ui
internal fun complianceTitle(name:String,language:String):String {
    if(language=="en") return name
    return titles[name.lowercase().trim()] ?: name
}
private val titles=mapOf(
    "password never expires" to "Contraseñas sin caducidad",
    "as-rep roastable accounts" to "Cuentas expuestas a AS-REP Roasting",
    "password not required" to "Cuentas que no requieren contraseña",
    "gpos providing escalation paths" to "GPO que permiten escalar privilegios",
    "dcsync permissions on non-dc accounts" to "Permisos DCSync en cuentas que no son controladores de dominio",
    "high machine account quota" to "Cuota elevada de cuentas de equipo",
    "kerberoastable accounts" to "Cuentas expuestas a Kerberoasting",
    "containers without acl protection" to "Contenedores sin protección de ACL",
    "protected users group empty" to "Grupo Protected Users vacío",
    "stale passwords (>90 days)" to "Contraseñas antiguas (más de 90 días)",
    "containers with excessive controllers" to "Contenedores con demasiadas entidades con control",
    "objects owned by orphan sids" to "Objetos cuyo propietario es un SID huérfano",
    "accounts with sid history" to "Cuentas con historial de SID",
    "pre-windows 2000 compatible access" to "Acceso compatible con versiones anteriores a Windows 2000",
    "laps not deployed" to "LAPS sin desplegar",
    "krbtgt password age" to "Antigüedad de la contraseña de KRBTGT",
    "reversible encryption enabled" to "Cifrado reversible habilitado",
    "des encryption enabled" to "Cifrado DES habilitado",
    "insecure domain trusts" to "Relaciones de confianza de dominio inseguras",
    "schema admins group has members" to "Grupo Schema Admins con miembros",
    "excessive enterprise admins" to "Exceso de administradores de empresa",
    "inactive user accounts (>90 days)" to "Cuentas de usuario inactivas (más de 90 días)",
    "inactive computer accounts (>90 days)" to "Cuentas de equipo inactivas (más de 90 días)",
    "obsolete operating systems" to "Sistemas operativos obsoletos",
    "excessive domain admins" to "Exceso de administradores del dominio",
    "guest account enabled" to "Cuenta de invitado habilitada",
    "unconstrained delegation" to "Delegación sin restricciones",
    "constrained delegation to sensitive services" to "Delegación restringida a servicios sensibles",
    "inactive privileged accounts" to "Cuentas privilegiadas inactivas",
    "orphaned admincount accounts" to "Cuentas con adminCount sin privilegios asociados"
)
