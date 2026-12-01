package com.grexid.securityexplorer.features.alerts.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.alerts.model.*
@Composable
internal fun AlertCard(alert: SecurityAlert, onOpen: ((String) -> Unit)? = null) {
    val color = when (alert.severity) { "CRÍTICO" -> Red; "ALTO" -> Orange; else -> Accent }
    Row(modifier = Modifier.testTag("alert-card-${alert.id}").fillMaxWidth().clickable(enabled = alert.id.isNotBlank() && onOpen != null) { onOpen?.invoke(alert.id) }.background(Panel, RoundedCornerShape(14.dp)).padding(15.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(4.dp).height(54.dp).background(color, RoundedCornerShape(4.dp)))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(alertTitleLabel(alert.title,LocalLanguage.current), color = MainText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(alertDescriptionLabel(alert,LocalLanguage.current), color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        UiText(alert.severity, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
