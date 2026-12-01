package com.grexid.securityexplorer.features.solutions.model
internal data class SolutionRecord(
    val name: String, val company: String, val priority: String, val impact: String,
    val blocked: String, val inPath: String, val tierZero: Boolean?, val recommendation: String,
    val objectId:String="", val objectType:String="", val companyId:String="", val ingestionId:String="", val rank:Int?=null
) {
    fun detailKey():SolutionKey? = if(objectId.isBlank() || companyId.isBlank() || objectType !in setOf("ace","membership")) null
        else SolutionKey(objectType,objectId,companyId,ingestionId)
}
internal data class SolutionsData(val records: List<SolutionRecord>, val total: Int?)
