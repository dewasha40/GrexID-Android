package com.grexid.securityexplorer.features.overview.model

internal enum class RiskHaloTone { GREEN, YELLOW, RED, UNKNOWN }

/** Uses a supplied score only. This does not calculate a risk score from alert counts. */
internal fun riskHaloTone(alertCount:Int?, score:Double?):RiskHaloTone = when {
    alertCount == null || alertCount < 0 -> RiskHaloTone.UNKNOWN
    alertCount == 0 -> RiskHaloTone.GREEN
    score == null || !score.isFinite() || score !in 0.0..100.0 -> RiskHaloTone.UNKNOWN
    score <= 50.0 -> RiskHaloTone.GREEN
    score <= 80.0 -> RiskHaloTone.YELLOW
    else -> RiskHaloTone.RED
}
