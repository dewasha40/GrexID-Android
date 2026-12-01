package com.grexid.securityexplorer.features.compliance.model
internal data class ComplianceFinding(val id:String,val checkId:String,val name:String,val category:String,val status:String,val severity:String,
    val affected:Int,val checked:Int,val percentage:Double,val companyId:String,val companyName:String,val ingestionId:String,val source:String="ad",val overrideType:String?=null)
internal data class ComplianceCounts(val total:Int,val passed:Int,val failed:Int,val warnings:Int,val information:Int,val other:Int,val critical:Int,val high:Int,val overridden:Int)
internal fun complianceCounts(rows:List<ComplianceFinding>):ComplianceCounts {
    val passed=rows.count{it.status=="pass"};val failed=rows.count{it.status=="fail"}
    val warning=rows.count{it.status=="warning"};val info=rows.count{it.status=="info"}
    return ComplianceCounts(rows.size,passed,failed,warning,info,rows.size-passed-failed-warning-info,
        rows.count{it.status=="fail" && it.severity=="critical"},rows.count{it.status=="fail" && it.severity=="high"},rows.count{it.overrideType!=null})
}
