package com.grexid.securityexplorer.features.directory.model
internal enum class DirectoryFilter { ALL,TIER_ZERO,DA_PATH }
internal fun filterDirectory(records:List<DirectoryRecord>,filter:DirectoryFilter,search:String):List<DirectoryRecord> = records.filter {
    (when(filter){DirectoryFilter.ALL->true;DirectoryFilter.TIER_ZERO->it.tierZero==true;DirectoryFilter.DA_PATH->it.hasPath==true}) &&
    (search.isBlank() || listOf(it.name,it.domain,it.detail,it.company).any { value->value.contains(search,true) })
}
