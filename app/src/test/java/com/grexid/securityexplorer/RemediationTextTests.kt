package com.grexid.securityexplorer

import com.grexid.securityexplorer.features.solutions.model.*
import org.junit.Assert.*
import org.junit.Test

class RemediationTextTests {
    @Test fun permissionMessageKeepsIdentityNamesAndTechnicalPermission(){
        val original="SALES DEPARTMENT@TEST.LOCAL (a group) holds the GenericWrite permission over TEST.USER@TEST.LOCAL (a user account)."
        assertEquals("SALES DEPARTMENT@TEST.LOCAL (un grupo) tiene el permiso GenericWrite sobre TEST.USER@TEST.LOCAL (una cuenta de usuario).",remediationText(original,"es"))
        assertEquals(original,remediationText(original,"en"))
    }
    @Test fun membershipMessageIsLocalizedWithoutRenamingObjects(){
        assertEquals("TEST.USER (una cuenta de usuario) pertenece al grupo SALES DEPARTMENT.",
            remediationText("TEST.USER (a user account) is a member of SALES DEPARTMENT (a group).","es"))
    }
    @Test fun securityBenefitKeepsBothCountsAndDoesNotAddThem(){
        val original="14 accounts could use this as a stepping stone to become Domain Admins, and this is their only way there — removing it closes that route completely. Another 25 accounts could also use it, but they have other routes as well, so they would still be able to reach Domain Admins another way."
        val translated=remediationText(original,"es")!!
        assertTrue(translated.startsWith("14 cuentas"));assertTrue(translated.contains("Otras 25 cuentas"));assertFalse(translated.contains("39"))
    }
    @Test fun oneAffectedAccountUsesSingularAndKeepsLossWarning(){
        val translated=remediationText("1 account holds this permission directly, with no other way of reaching the same thing, so removing it would leave it without that access.","es")!!
        assertTrue(translated.startsWith("Una cuenta"));assertTrue(translated.contains("perder ese acceso"))
    }
    @Test fun usageEvidenceTranslatesDateAndPreservesUncertainty(){
        val translated=remediationText("We have been recording directory changes since 2 September 2026, 49 days, and in that time none of the account that holds it has used it against this target. That is a good sign, though it is not proof: a permission can be needed rarely.","es")!!
        assertTrue(translated.contains("2 de septiembre de 2026 (49 días)"))
        assertTrue(translated.contains("no demuestra que el permiso sea innecesario"))
    }
    @Test fun unaffectedAccountsRemainUnaffected(){
        val translated=remediationText("21 further accounts appear in this analysis, but they do not hold this permission at all — they could only reach it by attacking something else first. Nothing changes for they: the same people keep the same access on Monday morning.","es")!!
        assertTrue(translated.contains("otras 21 cuentas"));assertTrue(translated.contains("Su acceso actual no cambia"))
    }
    @Test fun unknownMessageIsNotMistranslatedOrAssumedSafe(){
        assertNull(remediationText("New server text with an unknown assessment.","es"))
    }
    @Test fun lostRightsKeepPermissionAndTarget(){
        assertEquals("GenericAll sobre SALES DEPARTMENT@TEST.LOCAL",lostRightsText("GenericAll on SALES DEPARTMENT@TEST.LOCAL","es"))
    }
}
