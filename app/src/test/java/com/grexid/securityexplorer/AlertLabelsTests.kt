package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.alerts.model.*
import org.junit.Assert.*
import org.junit.Test
class AlertLabelsTests {
    @Test fun knownRiskThresholdAndLoginAreLocalized(){
        assertEquals("Umbral de riesgo — inicio de sesión",alertTitleLabel("Risk threshold — login","es"))
        assertEquals("Umbral de riesgo — usuario",alertTitleLabel("Risk threshold – user","es"))
        assertEquals("Umbral de riesgo",alertTitleLabel("Risk threshold","es"))
    }
    @Test fun englishAndCustomRuleNamesArePreserved(){
        assertEquals("Risk threshold — login",alertTitleLabel("Risk threshold — login","en"))
        assertEquals("Custom login rule",alertTitleLabel("Custom login rule","es"))
    }
    @Test fun lifecycleStatesAreLocalizedWithoutChangingRawData(){
        for((raw,es) in mapOf("new" to "Nueva","acknowledged" to "Reconocida","resolved" to "Resuelta","closed" to "Cerrada")){
            assertEquals(es,alertStatusLabel(raw,"es"));assertEquals(raw,alertStatusLabel(raw,"en"))
        }
        assertEquals("custom_state",alertStatusLabel("custom_state","es"))
    }
    @Test fun cachedDescriptionOnlyTranslatesFinalStatusNotIdentityNames(){
        val a=SecurityAlert("","new company · new · new","ALTO",status="new")
        assertEquals("new company · new · Nueva",alertDescriptionLabel(a,"es"))
        assertEquals("new company · new · new",a.description)
        assertEquals(a.description,alertDescriptionLabel(a,"en"))
    }
    @Test fun unmatchedDescriptionsAndTechnicalValuesAreNotGuessed(){
        val a=SecurityAlert("","SYSTEM custom new text","ALTO",status="new")
        assertEquals(a.description,alertDescriptionLabel(a,"es"))
        assertEquals("Umbral de riesgo",alertRuleTypeLabel("risk_threshold","es"))
        assertEquals("Inicio de sesión",alertRuleTypeLabel("login","es"))
        assertEquals("Riesgo en el inicio de sesión",alertRuleTypeLabel("risk_login","es"))
        assertEquals("custom_rule",alertRuleTypeLabel("custom_rule","es"))
    }
}
