package com.grexid.securityexplorer.features.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.grexid.securityexplorer.core.ui.*

internal data class CredentialUiState(val configured: Boolean = false, val busy: Boolean = false, val error: String? = null)
@Composable internal fun ApiKeySettings(state: CredentialUiState, onSave: (String) -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("ACCESO A GREXID", "GREXID ACCESS"), color = MainText)
        Text(tr("Tu clave API se guarda cifrada en este dispositivo.",
            "Your API key is stored encrypted on this device."), color = Muted)
        Text(if (state.configured) tr("Clave guardada", "Key saved") else tr("Falta configurar la clave", "API key not configured"), color = if (state.configured) Green else Orange)
        state.error?.let { UiText(it, color = Red) }
        Button(onClick = { open = true }, enabled = !state.busy, modifier = Modifier.testTag("configure-api-key")) {
            Text(if (state.configured) tr("Cambiar clave API", "Change API key") else tr("Configurar clave API", "Configure API key"))
        }
        if (state.configured) OutlinedButton(onClick = onRemove, enabled = !state.busy,
            border = BorderStroke(1.dp, if (state.busy) Muted else Red),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Red, disabledContentColor = Muted),
            modifier = Modifier.fillMaxWidth().testTag("remove-api-key")) {
            Text(tr("Eliminar clave y datos guardados", "Remove key and saved data"))
        }
    }
    if (open) {
        var value by remember { mutableStateOf("") } // Never save password to saved-instance state.
        AlertDialog(onDismissRequest = { value = ""; open = false }, containerColor = Panel,
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            title = { Text(tr("Clave API de GrexID", "GrexID API key"), color = MainText) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Utiliza tu clave personal. Cambiarla elimina la copia local anterior para separar los datos de cada acceso.",
                    "Use your own key. Changing it removes the previous local copy to keep access data separate."), color = Muted)
                OutlinedTextField(value, onValueChange = { value = it }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    label = { Text(tr("Clave API", "API key")) }, modifier = Modifier.testTag("api-key-input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MainText, unfocusedTextColor = MainText))
            } },
            confirmButton = { TextButton(onClick = { val submitted = value; value = ""; open = false; onSave(submitted) }, enabled = value.isNotBlank()) {
                Text(tr("Guardar y conectar", "Save and connect"), color = Accent) } },
            dismissButton = { TextButton(onClick = { value = ""; open = false }) { Text(tr("Cancelar", "Cancel"), color = Muted) } })
    }
}


