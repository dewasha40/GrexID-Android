package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.core.model.flagText
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import com.grexid.securityexplorer.features.directory.model.directoryNumber
@Composable internal fun DirectoryCard(record: DirectoryRecord, group: Boolean,onOpen:(DirectoryKey)->Unit = {}) {
    val body = listOfNotNull(record.company.takeIf { it.isNotBlank() }, record.domain.takeIf { it.isNotBlank() },
        record.detail.takeIf { it.isNotBlank() },
        "${tr("Riesgo", "Risk")}: ${directoryNumber(record.risk,LocalLanguage.current)?:tr("No disponible")} · ${tr("Prioridad", "Priority")}: ${tr(record.priority)}",
        "${tr("Ruta de ataque DA", "DA attack path")}: ${tr(flagText(record.hasPath))}",
        if (group) "Tier 0: ${tr(flagText(record.tierZero))} · ${tr("Miembros", "Members")}: ${record.members.ifBlank { tr("No disponible") }}" else null)
    Column {
        InfoPanel(record.name, body.joinToString("\n"))
        Button(onClick={onOpen(DirectoryKey(group,record.id,record.companyId,record.ingestionId))},enabled=record.id.isNotBlank() && record.companyId.isNotBlank(),modifier=Modifier.testTag("directory-open-${record.id}")){
            Text(tr("Ver ficha","View profile"))
        }
    }
}
