package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.solutions.model.*
import org.junit.Test
import org.junit.Assert.*
class DirectoryPresentationTests {
    private val key=DirectoryKey(false,"user","company","snapshot")
    private val group=DirectoryRecord("group","Administradores","Company","domain","","80.98765","ALTO",true,false,"2","company","snapshot")
    @Test fun resolvesOnlyExactIdsWithinCompanyAndSnapshot(){
        assertEquals(group,resolveExposureGroup("group",key,listOf(group)))
        for(wrong in listOf(group.copy(companyId="other"),group.copy(ingestionId="other"),group.copy(id="other")))assertNull(resolveExposureGroup("group",key,listOf(wrong)))
        assertNull(resolveExposureGroup("Administradores",key,listOf(group)))
        assertNull(resolveExposureGroup("group",key.copy(ingestionId=""),listOf(group)))
    }
    @Test fun ambiguousAndNamelessReferencesStayUnresolved(){
        assertNull(resolveExposureGroup("group",key,listOf(group,group.copy(name="Other name"))))
        assertNull(resolveExposureGroup("group",key,listOf(group.copy(name="group"))))
        assertNull(resolveExposureGroup("group",key,listOf(group.copy(name=""))))
    }
    @Test fun solutionNamesRequireTheirOwnIdAndExactScope(){
        val s=SolutionRecord("Permission","Company","ALTO","1","1","1",false,"","edge","ace","company","snapshot")
        assertEquals(s,resolveExposureSolution("edge",key,listOf(s)))
        for(wrong in listOf(s.copy(companyId="other"),s.copy(ingestionId="other"),s.copy(objectId="other"),s.copy(objectType="user")))assertNull(resolveExposureSolution("edge",key,listOf(wrong)))
        assertNull(resolveExposureSolution("edge",key,listOf(s,s.copy(name="Other"))))
    }
    @Test fun scoreFormattingIsLocalizedAndDoesNotMutateOrClampValues(){
        assertEquals("93,23",directoryNumber("93.23062021359749","es"))
        assertEquals("93.23",directoryNumber("93.23062021359749","en"))
        assertEquals("0",directoryNumber("0.0","es"));assertEquals("123,46",directoryNumber("123.456","es"))
        for(value in listOf("","No disponible","NaN","Infinity"))assertNull(directoryNumber(value,"es"))
    }
}
