package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.solutions.model.*
import org.junit.Test
import org.junit.Assert.*
class AffectedLabelsTests {
    @Test fun userCountsReferToAccountsNotPhysicalPeople(){
        val rows=List(22){AffectedIdentity("$it","","User","")}
        val text=affectedListCaption(rows,"es")
        assertTrue(text.contains("GrexID: 22"));assertTrue(text.contains("22 cuentas de usuario"));assertFalse(text.contains("personas"))
    }
    @Test fun mixedAndMissingTypesAreNotAssumedToBeUsers(){
        val rows=listOf("user","group","computer","","custom").map{AffectedIdentity(it,"",it,"")}
        val text=affectedListCaption(rows,"es")
        assertTrue(text.contains("1 cuenta de usuario"));assertTrue(text.contains("1 grupo"));assertTrue(text.contains("1 equipo"));assertTrue(text.contains("2 objetos de otro tipo o sin tipo informado"))
    }
    @Test fun partialListOnlyDescribesReturnedEntriesAndSupportsEnglish(){
        val text=affectedListCaption(listOf(AffectedIdentity("id","","group","")),"en")
        assertTrue(text.contains("GrexID: 1"));assertTrue(text.contains("1 group"));assertFalse(text.contains("1 user"))
        assertTrue(affectedListCaption(emptyList(),"es").endsWith("0."))
    }
}
