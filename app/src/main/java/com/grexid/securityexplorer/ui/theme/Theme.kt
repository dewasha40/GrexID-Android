package com.grexid.securityexplorer.ui.theme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.grexid.securityexplorer.core.model.AppColor
import com.grexid.securityexplorer.core.ui.*

@Composable internal fun GrexIDSecurityExplorerTheme(darkTheme:Boolean=true,
    accentColor:AppColor=AppColor.BLUE, tabColor:AppColor=AppColor.GREEN, content:@Composable ()->Unit){
    val palette=personalizedPalette(darkTheme,accentColor,tabColor)
    val onAccent=if(palette.accent.luminance()>.20f) Color(0xFF0A192F) else Color.White
    val scheme=if(darkTheme)darkColorScheme(primary=palette.accent,onPrimary=onAccent,
        primaryContainer=palette.selected,onPrimaryContainer=palette.mainText,secondary=palette.green,
        secondaryContainer=palette.selected,onSecondaryContainer=palette.mainText,
        background=palette.background,onBackground=palette.mainText,surface=palette.panel,onSurface=palette.mainText,
        surfaceVariant=palette.background,onSurfaceVariant=palette.muted,outline=palette.border,error=palette.red)
    else lightColorScheme(primary=palette.accent,onPrimary=onAccent,
        primaryContainer=palette.selected,onPrimaryContainer=palette.mainText,secondary=palette.green,
        secondaryContainer=palette.selected,onSecondaryContainer=palette.mainText,
        background=palette.background,onBackground=palette.mainText,surface=palette.panel,onSurface=palette.mainText,
        surfaceVariant=palette.background,onSurfaceVariant=palette.muted,outline=palette.border,error=palette.red)
    CompositionLocalProvider(LocalGrexPalette provides palette){MaterialTheme(colorScheme=scheme,typography=Typography,content=content)}
}
