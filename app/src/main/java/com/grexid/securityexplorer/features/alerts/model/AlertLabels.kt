package com.grexid.securityexplorer.features.alerts.model

/** Translate known API labels at presentation time; keep raw values for matching and storage. */
internal fun alertStatusLabel(value:String,language:String):String {
    if(language!="es")return value
    return when(value.lowercase()){
        "new"->"Nueva";"open"->"Abierta";"acknowledged"->"Reconocida";"resolved"->"Resuelta"
        "closed"->"Cerrada";"in_progress"->"En curso";"dismissed"->"Descartada";else->value
    }
}
internal fun alertTitleLabel(value:String,language:String):String {
    if(language!="es")return value
    if(value.equals("Risk threshold",true))return "Umbral de riesgo"
    val m=Regex("Risk threshold [—–-] (login|user|group|computer|system)",RegexOption.IGNORE_CASE).matchEntire(value)?:return value
    val kind=when(m.groupValues[1].lowercase()){
        "login"->"inicio de sesión";"user"->"usuario";"group"->"grupo";"computer"->"equipo";else->"sistema"
    }
    return "Umbral de riesgo — $kind"
}
internal fun alertDescriptionLabel(alert:SecurityAlert,language:String):String {
    if(language!="es" || alert.status.isBlank())return alert.description
    val suffix=" · ${alert.status}"
    return when{
        alert.description==alert.status->alertStatusLabel(alert.status,language)
        alert.description.endsWith(suffix)->alert.description.removeSuffix(suffix)+" · "+alertStatusLabel(alert.status,language)
        else->alert.description
    }
}
internal fun alertRuleTypeLabel(value:String,language:String):String {
    if(language!="es")return value
    return when(value.lowercase()){
        "risk_threshold"->"Umbral de riesgo";"risk_login"->"Riesgo en el inicio de sesión";"login"->"Inicio de sesión";else->value
    }
}
