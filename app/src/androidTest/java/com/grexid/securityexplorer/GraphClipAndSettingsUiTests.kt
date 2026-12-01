package com.grexid.securityexplorer
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.features.graph.data.GraphFixtures
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.graph.ui.GraphViewer
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.features.settings.ui.*
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class GraphClipAndSettingsUiTests {
    @get:Rule val compose=createComposeRule()
    @Test fun panningCannotPaintGraphNodesOverTheToolbar(){
        val graph=GraphFixtures.result(GraphQuery("fixture","source","target"),AppPreferences()).value!!
        compose.setContent{GrexIDSecurityExplorerTheme{GraphViewer(graph,Modifier.fillMaxSize())}}
        val top=compose.onNodeWithTag("graph-canvas").fetchSemanticsNode().boundsInRoot.top.toInt()
        val before=compose.onRoot().captureToImage().toPixelMap()
        compose.onNodeWithTag("graph-canvas").performTouchInput{
            swipe(Offset(center.x,height*.9f),Offset(center.x,height*.1f),400)
        }
        compose.waitForIdle()
        val after=compose.onRoot().captureToImage().toPixelMap()
        var changed=0
        for(y in 0 until top step 3)for(x in 0 until before.width step 3){if(before[x,y]!=after[x,y])changed++}
        assertEquals("Graph nodes escaped the canvas into its toolbar",0,changed)
    }
    @Test fun mouseWheelZoomsWithoutPaintingOutsideCanvas(){
        val graph=GraphFixtures.result(GraphQuery("fixture","source","target"),AppPreferences()).value!!
        compose.setContent{GrexIDSecurityExplorerTheme{GraphViewer(graph,Modifier.fillMaxSize())}}
        val bounds=compose.onNodeWithTag("graph-canvas").fetchSemanticsNode().boundsInRoot
        val zoomLabel=compose.onNodeWithTag("graph-zoom-percent").fetchSemanticsNode().boundsInRoot
        val before=compose.onRoot().captureToImage().toPixelMap()
        compose.onNodeWithTag("graph-canvas").performMouseInput{
            moveTo(center)
            scroll(-12f)
        }
        compose.waitForIdle()
        val after=compose.onRoot().captureToImage().toPixelMap()
        var inside=0
        var outside=0
        for(y in 0 until before.height step 3)for(x in 0 until before.width step 3){
            if(before[x,y]!=after[x,y]){
                if(y>=bounds.top && y<bounds.bottom)inside++
                else if(!(x>=zoomLabel.left && x<zoomLabel.right && y>=zoomLabel.top && y<zoomLabel.bottom))outside++
            }
        }
        assertTrue("Mouse wheel did not zoom the graph",inside>0)
        assertEquals("Mouse wheel painted outside the viewport",0,outside)
    }
    @Test fun removeKeyIsAnEnabledButtonAndInvokesOnlyItsCallback(){
        var removed=0
        compose.setContent{GrexIDSecurityExplorerTheme{ApiKeySettings(CredentialUiState(configured=true),{}, {removed++})}}
        compose.onNodeWithTag("remove-api-key").assertHasClickAction().assertIsEnabled().performClick()
        compose.runOnIdle{assertEquals(1,removed)}
    }
}

