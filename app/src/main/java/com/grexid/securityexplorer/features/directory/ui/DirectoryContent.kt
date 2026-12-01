package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.*
internal fun LazyListScope.directoryContent(users: Fetch<List<DirectoryRecord>>?, groups: Fetch<List<DirectoryRecord>>?, loading: Boolean,
    directoryTab: String, search: String, onDirectoryTab: (String) -> Unit, onSearch: (String) -> Unit, filter: DirectoryFilter = DirectoryFilter.ALL, onFilter: (DirectoryFilter) -> Unit = {},onOpen:(DirectoryKey)->Unit = {}) {
    item { SectionTitle("EXPLORADOR DE IDENTIDADES") }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Usuarios", "Grupos").forEach { kind ->
                FilterChip(selected = directoryTab == kind, onClick = { onDirectoryTab(kind) },
                    label = { UiText(kind) })
            }
        }
    }
    item { OutlinedTextField(value = search, onValueChange = { onSearch(it) },
        label = { UiText("Buscar en el directorio") }, singleLine = true,
        modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MainText, unfocusedTextColor = MainText,
            focusedBorderColor = Accent, unfocusedBorderColor = Border,
            focusedLabelColor = Accent, unfocusedLabelColor = Muted)) }
    val source = if (directoryTab == "Usuarios") users else groups
    val records = filterDirectory(source?.value.orEmpty(), filter, search)
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == DirectoryFilter.ALL, { onFilter(DirectoryFilter.ALL) }, label = { Text(tr("Todos", "All")) })
            val special = if (directoryTab == "Grupos") DirectoryFilter.TIER_ZERO else DirectoryFilter.DA_PATH
            FilterChip(filter == special, { onFilter(special) }, label = { Text(if (special == DirectoryFilter.TIER_ZERO) tr("Solo Tier 0", "Tier 0 only") else tr("Con ruta DA", "With DA path")) })
        }
        if (filter != DirectoryFilter.ALL) Text(tr("${records.size} objetos del filtro seleccionado", "${records.size} objects in the selected filter"), color = Accent)
        if (source?.value != null && records.isEmpty()) Text(tr("No hay objetos que cumplan este filtro.", "No objects match this filter."), color = Muted)
    }
    item {
        DatasetStatus(source, loading, directoryTab.lowercase())
        if (source?.value != null && search.isNotBlank())
            UiText("${records.size} coincidencias", color = Muted, fontSize = 12.sp)
    }
    items(records) { DirectoryCard(it, directoryTab == "Grupos",onOpen) }
                
}
