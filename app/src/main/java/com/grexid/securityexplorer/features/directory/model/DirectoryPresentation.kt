package com.grexid.securityexplorer.features.directory.model
import com.grexid.securityexplorer.features.solutions.model.SolutionRecord
import java.text.NumberFormat
import java.util.Locale

internal fun directoryNumber(raw:String,language:String):String? {
    val number=raw.toDoubleOrNull()?.takeIf{it.isFinite()}?:return null
    return NumberFormat.getNumberInstance(if(language=="es")Locale.forLanguageTag("es-ES") else Locale.US).apply{
        maximumFractionDigits=2;minimumFractionDigits=0;isGroupingUsed=false
    }.format(number)
}
/** Only stable IDs within the exact company and ingestion can supply display names. */
internal fun resolveExposureGroup(id:String,key:DirectoryKey,groups:List<DirectoryRecord>):DirectoryRecord? {
    if(key.companyId.isBlank() || key.ingestionId.isBlank())return null
    val matches=groups.filter{it.id==id && it.companyId==key.companyId && it.ingestionId==key.ingestionId}
    return matches.singleOrNull()?.takeIf{it.name.isNotBlank() && it.name!=it.id}
}
internal fun resolveExposureSolution(id:String,key:DirectoryKey,solutions:List<SolutionRecord>):SolutionRecord? {
    if(key.companyId.isBlank() || key.ingestionId.isBlank())return null
    return solutions.filter{it.objectId==id && it.companyId==key.companyId && it.ingestionId==key.ingestionId}
        .singleOrNull()?.takeIf{it.name.isNotBlank() && it.detailKey()!=null}
}
