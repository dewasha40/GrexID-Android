package com.grexid.securityexplorer.features.companies.data
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.companies.model.CompanyRecord
internal class CompaniesRepository(private val api: JsonApi) {
    fun load(): List<CompanyRecord> {
        val data = api.get("companies").getJSONArray("data")
        return List(data.length()) { val item = data.getJSONObject(it)
            CompanyRecord(item.text("id"), item.text("name")) }
    }
}
