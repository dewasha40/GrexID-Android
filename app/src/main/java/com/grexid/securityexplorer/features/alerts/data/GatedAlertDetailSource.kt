package com.grexid.securityexplorer.features.alerts.data
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.settings.model.PreferencesStore
import com.grexid.securityexplorer.features.testing.TestScenarios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

internal class GatedAlertDetailSource(private val real: AlertDetailSource,
    private val cache: AlertDetailCache, private val preferences: PreferencesStore) : AlertDetailSource {
    override suspend fun load(id: String) = withContext(Dispatchers.IO) {
        val options = preferences.read()
        when {
            options.testEnabled -> {
                val listed = TestScenarios.snapshot(options).alerts.value?.firstOrNull { it.id == id }
                val detail = TestScenarios.detail(id)
                Fetch(value = if (listed == null) detail else detail.copy(title = listed.title, severity = listed.severity, status = listed.status), fetchedAt = Instant.now())
            }
            !options.apiAllowed -> {
                val previous = cache.read(id)
                val reason = "API desactivada por el usuario. Solo datos guardados."
                if (previous?.value != null) Fetch(value = previous.value, error = reason, stale = true, fetchedAt = previous.fetchedAt)
                else Fetch(error = "No hay detalle guardado para esta alerta. API desactivada.")
            }
            else -> real.load(id)
        }
    }
}

