package com.grexid.securityexplorer.features.testing

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.data.GrexSnapshot
import com.grexid.securityexplorer.features.alerts.model.*
import com.grexid.securityexplorer.features.companies.model.CompanyRecord
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.settings.model.*
import java.time.Instant
import kotlin.random.Random

/** Synthetic, deterministic fixtures. Never persisted to the real snapshot store. */
internal object TestScenarios {
    fun snapshot(settings: AppPreferences): GrexSnapshot {
        val random = Random(settings.seed)
        val at = Instant.now()
        val empty = settings.scenario == TestScenario.EMPTY
        val count = if (empty) 0 else if (settings.scenario == TestScenario.RANDOM) random.nextInt(3, 12) else 4
        val alerts = List(count) { index -> SecurityAlert("TEST · Synthetic alert ${index + 1}",
            "TEST · Fictitious entity ${index + 1}", if (index == 0 && settings.scenario == TestScenario.CRITICAL) "CRÍTICO"
            else listOf("ALTO", "MEDIO", "BAJO")[random.nextInt(3)], "test-${settings.seed}-$index", "test-company", "new") }
        val users = List(if (empty) 0 else 6) { index -> DirectoryRecord("test-user-$index", "TEST User $index",
            "TEST Company", "test.invalid", "user$index@test.invalid", (index * 10).toString(), "MEDIO", index % 2 == 0, null, "","test-company","TEST-ingestion") }
        val groups = List(if (empty) 0 else 3) { index -> DirectoryRecord("test-group-$index", "TEST Group $index",
            "TEST Company", "test.invalid", "Synthetic fixture", "20", "BAJO", true, index == 0, "2","test-company","TEST-ingestion") }
        val solutions = if (empty) emptyList() else listOf(SolutionRecord("TEST · Review permissions", "TEST Company",
            "ALTO", "25", "2", "4", true, "TEST only. No real remediation is performed.","test-solution","ace","test-company","TEST-ingestion",1))
        val reason = when (settings.scenario) {
            TestScenario.CONNECTION_FAILURE -> "TEST · Simulación: backend sin conexión."
            TestScenario.PERMISSION_DENIED -> "TEST · Simulación: permiso denegado (HTTP 403)."
            TestScenario.RATE_LIMIT -> "TEST · Simulación: límite de peticiones (HTTP 429)."
            else -> null
        }
        fun <T> result(value: T): Fetch<T> = if (reason == null) Fetch(value = value, fetchedAt = at)
            else Fetch(value = value, error = reason, stale = true, fetchedAt = at)
        return GrexSnapshot(result(alerts), result(users), result(groups),
            result(SolutionsData(solutions, solutions.size)), result(if (empty) emptyList() else listOf(CompanyRecord("test-company", "TEST Company"))), at,compliance=result(emptyList()))
    }
    fun detail(id: String): AlertDetail = AlertDetail(id, "TEST · Synthetic alert detail", "TEST Company", "CRÍTICO",
        "new", "test_rule", "TEST Fictitious entity", "user", null, Instant.now().toString(), null, null,
        "{\"TEST\": true}", "Synthetic fixture, no API call", listOf("TEST"), "Not a real security finding.")
}
