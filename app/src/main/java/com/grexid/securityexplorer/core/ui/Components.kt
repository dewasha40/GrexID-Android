package com.grexid.securityexplorer.core.ui
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import com.grexid.securityexplorer.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.model.Fetch
@Composable
internal fun Header(connected: Boolean, checking: Boolean, label: String = "CONEXIÓN API", disabled: Boolean = false, onConnectionClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val logo = if (!LocalGrexPalette.current.isDark) R.drawable.brand_mark_light else R.drawable.brand_mark_dark
                Image(painterResource(logo), contentDescription = null, modifier = Modifier.size(32.dp).testTag("header-logo"))
                Text("GREXID", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            }
            Text(tr("EXPLORADOR DE SEGURIDAD", "SECURITY EXPLORER"), color = Accent, fontSize = 10.sp, letterSpacing = 2.sp)
        }
        ConnectionIndicator(connected, checking, onConnectionClick, label, disabled)
    }
}

@Composable
internal fun SectionTitle(title: String) {
    UiText(title, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
}

@Composable
internal fun StatusMessage(message: String) { UiText(message, color = Red, fontSize = 13.sp) }

@Composable
internal fun <T> DatasetStatus(source: Fetch<List<T>>?, loading: Boolean, name: String) {
    val noun = tr(name, when (name) { "usuarios" -> "users"; "grupos" -> "groups"; "alertas" -> "alerts"; "empresas" -> "companies"; else -> name })
    when {
        loading -> Text(tr("Cargando $noun…", "Loading $noun…"), color = Muted)
        source?.error != null -> StatusMessage(source.error)
        source?.value != null -> Text(if (source.value.isEmpty()) tr("No hay $noun accesibles.", "No accessible $noun.")
            else "${source.value.size} $noun · " + if (LocalDataMode.current == "TEST") tr("datos simulados", "simulated data")
            else tr("datos reales", "real data"), color = Muted, fontSize = 12.sp)
    }
}

@Composable
internal fun MetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, enabled: Boolean = true) {
    val action = if (onClick == null) modifier else modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    Column(modifier = action.background(Panel, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(width = 28.dp, height = 4.dp).background(color, RoundedCornerShape(4.dp)))
        Text(value, color = MainText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        UiText(title, color = Muted, fontSize = 12.sp)
    }
}

@Composable
internal fun InfoPanel(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = MainText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(body, color = Muted, fontSize = 13.sp, lineHeight = 20.sp)
    }
}
