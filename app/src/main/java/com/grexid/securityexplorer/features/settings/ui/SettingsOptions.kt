package com.grexid.securityexplorer.features.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.core.model.AppColor

internal fun LazyListScope.settingsOptions(preferences: AppPreferences,
    onChange: (AppPreferences) -> Unit, onTestNotification: () -> Unit) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(tr("PERSONALIZACIÓN", "PERSONALIZATION"))
            Text(tr("Tema de la aplicación", "App theme"), color = MainText)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = preferences.theme == AppTheme.LIGHT,
                    onClick = { onChange(preferences.copy(theme = AppTheme.LIGHT)) },
                    modifier = Modifier.testTag("theme-light"), label = { Text(tr("Claro", "Light")) })
                FilterChip(selected = preferences.theme == AppTheme.DARK,
                    onClick = { onChange(preferences.copy(theme = AppTheme.DARK)) },
                    modifier = Modifier.testTag("theme-dark"), label = { Text(tr("Oscuro", "Dark")) })
            }
            Text(tr("El icono del lanzador cambia con el tema. Puede tardar unos segundos en actualizarse.",
                "The launcher icon follows the theme. It may take a few seconds to refresh."), color = Muted)
            ColorChoices(tr("Color de la interfaz", "Interface color"), preferences.accentColor, "accent") {
                onChange(preferences.copy(accentColor = it))
            }
            ColorChoices(tr("Color de la pestaña seleccionada", "Selected tab color"), preferences.tabColor, "tab") {
                onChange(preferences.copy(tabColor = it))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Halos de color", "Color halos"), color = MainText)
                    Text(tr("Resplandor en tarjetas, anillos y cifras.", "Glow on cards, rings and numbers."), color = Muted)
                }
                Switch(checked = preferences.halosEnabled,
                    onCheckedChange = { onChange(preferences.copy(halosEnabled = it)) },
                    modifier = Modifier.testTag("color-halos"))
            }
            Text(tr("Los tonos se ajustan al tema para mantener los textos legibles.",
                "Shades adapt to the theme to keep text readable."), color = Muted)
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(tr("PREFERENCIAS", "PREFERENCES"))
            Text(tr("Idioma de la interfaz", "Interface language"), color = MainText)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = preferences.language == "es", onClick = { onChange(preferences.copy(language = "es")) }, label = { Text("Español") })
                FilterChip(selected = preferences.language == "en", onClick = { onChange(preferences.copy(language = "en")) }, label = { Text("English") })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Permitir acceso a la API", "Allow API access"), color = MainText)
                    Text(tr("Desactívalo para utilizar solo la copia guardada.", "Disable to use saved data only."), color = Muted)
                }
                Switch(checked = preferences.apiAllowed, onCheckedChange = { onChange(preferences.copy(apiAllowed = it)) }, modifier = Modifier.testTag("api-permission"))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Modo de pruebas", "Test mode"), color = MainText)
                    Text(tr("Datos ficticios separados de los datos reales. Sin llamadas a GrexID.", "Synthetic data kept separate from real data. No GrexID requests."), color = Muted)
                }
                Switch(checked = preferences.testEnabled, onCheckedChange = { onChange(preferences.copy(testEnabled = it)) }, modifier = Modifier.testTag("test-mode"))
            }
            if (preferences.testEnabled) TestOptions(preferences, onChange, onTestNotification)
        }
    }
}
@Composable private fun TestOptions(preferences: AppPreferences, onChange: (AppPreferences) -> Unit,
    onTestNotification: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val names = mapOf(TestScenario.NORMAL to tr("Datos normales", "Normal data"),
        TestScenario.CRITICAL to tr("Alerta crítica", "Critical alert"),
        TestScenario.CONNECTION_FAILURE to tr("Sin conexión", "No connection"),
        TestScenario.PERMISSION_DENIED to tr("Permiso denegado", "Permission denied"),
        TestScenario.RATE_LIMIT to tr("Límite de peticiones", "Rate limit"), TestScenario.EMPTY to tr("Sin datos", "Empty data"),
        TestScenario.RANDOM to tr("Aleatorio reproducible", "Reproducible random"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.testTag("test-scenario")) {
                Text(names.getValue(preferences.scenario))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                names.forEach { (scenario, label) -> DropdownMenuItem(text = { Text(label) }, onClick = {
                    expanded = false; onChange(preferences.copy(scenario = scenario)) }) }
            }
        }
        var seedText by remember(preferences.seed) { mutableStateOf(preferences.seed.toString()) }
        OutlinedTextField(value = seedText, onValueChange = { value ->
            seedText = value; value.toIntOrNull()?.let { onChange(preferences.copy(seed = it)) }
        }, label = { Text(tr("Semilla", "Seed")) }, singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MainText, unfocusedTextColor = MainText),
            modifier = Modifier.testTag("test-seed"))
        TextButton(onClick = { onChange(preferences.copy(seed = preferences.seed + 1)) }) {
            Text(tr("Cambiar semilla", "Change seed"), color = Accent)
        }
        Button(onClick = onTestNotification, modifier = Modifier.testTag("test-notification")) {
            Text(tr("Probar aviso y notificación", "Test alert and notification"))
        }
    }
}

@Composable private fun ColorChoices(title:String, selected:AppColor, tag:String, onSelect:(AppColor)->Unit) {
    Text(title, color=MainText)
    AppColor.entries.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            row.forEach { choice ->
                val label=when(choice) {
                    AppColor.RED -> tr("Rojo","Red")
                    AppColor.BLUE -> tr("Azul","Blue")
                    AppColor.GREEN -> tr("Verde","Green")
                    AppColor.YELLOW -> tr("Amarillo","Yellow")
                    AppColor.PINK -> tr("Rosa","Pink")
                    AppColor.WHITE -> tr("Blanco","White")
                }
                FilterChip(selected=selected==choice,onClick={onSelect(choice)},
                    modifier=Modifier.weight(1f).testTag("$tag-${choice.name.lowercase()}"),
                    leadingIcon={ Box(Modifier.size(12.dp).background(personalizationColor(choice,true),CircleShape)
                        .border(1.dp,Muted,CircleShape)) }, label={Text(label)})
            }
        }
    }
}
