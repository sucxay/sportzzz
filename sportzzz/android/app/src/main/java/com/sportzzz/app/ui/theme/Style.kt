package com.sportzzz.app.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

val Ink=Color(0xFF080A0D)
val Panel=Color(0xFF101318)
val Tile=Color(0xFF171B22)
val Lime=Color(0xFFC6FF00)
val White=Color(0xFFF5F7FA)
val Muted=Color(0xFF9299A6)
val Line=Color(0xFF272D36)
val Red=Color(0xFFFF3B4F)
fun accent(sport:String)=when(sport) {
    "nba"->Color(0xFFFF8A00)
    "f1"->Color(0xFFE10600)
    else->Color(0xFFD4D4D8)
}
val condensed by lazy { FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD)) }
fun athletic(size:Int)=TextStyle(fontFamily=condensed,fontWeight=FontWeight.Bold,
    fontSize=size.sp,lineHeight=(size+3).sp,letterSpacing=(-0.5).sp)
@Composable fun SportTheme(content:@Composable ()->Unit) {
    MaterialTheme(colorScheme=darkColorScheme(primary=Lime,onPrimary=Ink,background=Ink,
        onBackground=White,surface=Panel,onSurface=White,surfaceVariant=Tile,onSurfaceVariant=Muted,
        outline=Line,error=Red),content=content)
}
