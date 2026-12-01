package com.grexid.securityexplorer

import com.grexid.securityexplorer.features.overview.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class RiskHaloToneTests {
    @Test fun zeroAlertsTakePriorityOverThePreviewOrMissingScore(){
        for(score in listOf(null,0.0,50.0,96.4,100.0)) assertEquals(RiskHaloTone.GREEN,riskHaloTone(0,score))
    }
    @Test fun thresholdsMatchIndividualRiskRule(){
        for(score in listOf(0.0,25.0,50.0)) assertEquals(RiskHaloTone.GREEN,riskHaloTone(3,score))
        for(score in listOf(50.01,80.0)) assertEquals(RiskHaloTone.YELLOW,riskHaloTone(3,score))
        for(score in listOf(80.01,96.4,100.0)) assertEquals(RiskHaloTone.RED,riskHaloTone(3,score))
    }
    @Test fun missingOrInvalidDataIsNotClassifiedAsSafe(){
        assertEquals(RiskHaloTone.UNKNOWN,riskHaloTone(null,96.4))
        for(score in listOf(null,-1.0,101.0,Double.NaN)) assertEquals(RiskHaloTone.UNKNOWN,riskHaloTone(2,score))
    }
}
