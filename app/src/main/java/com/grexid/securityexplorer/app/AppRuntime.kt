package com.grexid.securityexplorer.app
import android.content.Context
import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.features.settings.data.AndroidCredentialStore

// Retains the same transport across Activity recreation, including in-flight cancellation.
internal class AppRuntime(context: Context) : ViewModel() {
    val credentials = AndroidCredentialStore(context.applicationContext)
    val container = AppContainer(credentials)
    override fun onCleared() { container.pauseAccess() }
}
