package com.grexid.securityexplorer.core.ui
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.grexid.securityexplorer.core.model.AppColor

internal data class GrexPalette(val background:Color,val panel:Color,val border:Color,val accent:Color,
    val green:Color,val orange:Color,val red:Color,val mainText:Color,val muted:Color,val selected:Color,
    val isDark:Boolean=true, val navigationAccent:Color=Color(0xFF34D399),
    val navigationSelected:Color=Color(0xFF193E36))
internal val DarkGrexPalette=GrexPalette(Color(0xFF0B1020),Color(0xFF151E30),Color(0xFF28364D),Color(0xFF38BDF8),
    Color(0xFF34D399),Color(0xFFFBBF24),Color(0xFFF87171),Color(0xFFF1F5F9),Color(0xFF94A3B8),Color(0xFF20344A))
internal val LightGrexPalette=GrexPalette(Color(0xFFF3F5F9),Color.White,Color(0xFFCBD5E1),Color(0xFF0369A1),
    Color(0xFF047857),Color(0xFF92400E),Color(0xFFB91C1C),Color(0xFF0A192F),Color(0xFF475569),Color(0xFFE0F2FE), isDark=false, navigationAccent=Color(0xFF047857), navigationSelected=Color(0xFFD7EEE5))
internal val LocalGrexPalette=staticCompositionLocalOf{DarkGrexPalette}
internal val Background:Color @Composable get()=LocalGrexPalette.current.background
internal val Panel:Color @Composable get()=LocalGrexPalette.current.panel
internal val Border:Color @Composable get()=LocalGrexPalette.current.border
internal val Accent:Color @Composable get()=LocalGrexPalette.current.accent
internal val Green:Color @Composable get()=LocalGrexPalette.current.green
internal val Orange:Color @Composable get()=LocalGrexPalette.current.orange
internal val Red:Color @Composable get()=LocalGrexPalette.current.red
internal val MainText:Color @Composable get()=LocalGrexPalette.current.mainText
internal val Muted:Color @Composable get()=LocalGrexPalette.current.muted

internal fun personalizationColor(choice:AppColor, dark:Boolean):Color = when(choice) {
    AppColor.RED -> if(dark) Color(0xFFFB7185) else Color(0xFFB91C1C)
    AppColor.BLUE -> if(dark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    AppColor.GREEN -> if(dark) Color(0xFF34D399) else Color(0xFF04694E)
    AppColor.YELLOW -> if(dark) Color(0xFFFACC15) else Color(0xFF854D0E)
    AppColor.PINK -> if(dark) Color(0xFFF472B6) else Color(0xFFBE185D)
    AppColor.WHITE -> if(dark) Color(0xFFF1F5F9) else Color(0xFF334155)
}
internal fun personalizedPalette(dark:Boolean, accent:AppColor, tab:AppColor):GrexPalette {
    val base = if(dark) DarkGrexPalette else LightGrexPalette
    val accentColor = personalizationColor(accent,dark)
    val tabColor = personalizationColor(tab,dark)
    return base.copy(accent=accentColor,selected=accentColor.copy(alpha=.16f).compositeOver(base.panel),
        navigationAccent=tabColor,navigationSelected=tabColor.copy(alpha=.16f).compositeOver(base.panel))
}
