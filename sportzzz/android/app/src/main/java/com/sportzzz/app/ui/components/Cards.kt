package com.sportzzz.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import coil3.compose.AsyncImage
import com.sportzzz.app.domain.model.Event
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.utils.display
import java.time.*
import kotlinx.coroutines.delay

val sports=listOf("all","f1","ufc","nba")
@Composable fun SportFilterChips(selected:String,choose:(String)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        sports.forEach { sport ->
            val active=selected==sport
            Surface(onClick={choose(sport)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(8.dp),
                color=if(active)Lime else Tile,contentColor=if(active)Ink else White) {
                Box(Modifier.heightIn(min=40.dp),contentAlignment=Alignment.Center) {
                    Text(if(sport=="all") "All" else sport.uppercase(),fontWeight=FontWeight.Bold,fontSize=14.sp)
                }
            }
        }
    }
}
@Composable fun SportBadge(sport:String) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(4.dp,14.dp).graphicsLayer { rotationZ=14f }.background(accent(sport)))
        Text(if(sport=="f1") "FORMULA 1" else sport.uppercase(),fontWeight=FontWeight.Black,fontSize=12.sp,letterSpacing=1.sp)
    }
}
@Composable private fun pulse():Float {
    val alpha by rememberInfiniteTransition(label="signal").animateFloat(.38f,1f,
        infiniteRepeatable(tween(850),RepeatMode.Reverse),label="intensity")
    return alpha
}
@Composable fun LiveStatusIndicator() {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).alpha(pulse()).background(Red,CircleShape))
        Text("LIVE",color=Red,fontWeight=FontWeight.Black,fontSize=12.sp)
    }
}
@Composable fun CountdownTimer(target:Long) {
    val seconds by produceState(target-Instant.now().epochSecond,target) {
        while(value>0) { delay(1000);value=target-Instant.now().epochSecond }
    }
    if(seconds>0) Text("IN  %02dd  %02dh  %02dm  %02ds".format(seconds/86400,seconds/3600%24,
        seconds/60%60,seconds%60),color=Lime,fontWeight=FontWeight.Bold,fontSize=13.sp)
    else Text("Awaiting update",color=Muted)
}
@Composable fun SectionHeader(title:String) {
    Row(Modifier.padding(top=12.dp,bottom=3.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(title.uppercase(),style=athletic(21))
        HorizontalDivider(Modifier.padding(start=14.dp),color=Line)
    }
}
@Composable fun LiveScoreboard(event:Event,large:Boolean) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.SpaceBetween) {
        Text(event.participants.getOrNull(0)?:"—",style=athletic(if(large)27 else 21))
        Text(event.scores.takeIf { it.size==2 }?.joinToString(" : ")?:"VS",
            style=athletic(if(large)42 else 30),color=if(event.scores.isEmpty()) Muted else White)
        Text(event.participants.getOrNull(1)?:"—",style=athletic(if(large)27 else 21))
    }
}
@Composable fun NBAEventCard(e:Event,large:Boolean) {
    LiveScoreboard(e,large)
    Text(e.title,color=Muted,fontSize=13.sp)
    if(e.status=="live") {
        val p=e.metadata.period?:0
        val phase=when {p>4 -> "OT ${p-4}";p>0 -> "Q$p";else -> ""}
        Text("$phase  ${e.metadata.clock.orEmpty()}",fontWeight=FontWeight.Bold)
    }
}
@Composable fun F1EventCard(e:Event,large:Boolean) {
    Text(e.title.uppercase(),style=athletic(if(large)31 else 24))
    Text(listOf(e.venue,e.subtitle).filter(String::isNotBlank).joinToString("  ·  "),color=Muted,fontSize=14.sp)
    e.metadata.positions.firstOrNull()?.let { Text("P1   $it",fontWeight=FontWeight.Bold) }
}
@Composable fun UFCEventCard(e:Event,large:Boolean) {
    Text(e.title.uppercase(),fontSize=13.sp,color=Muted,fontWeight=FontWeight.Bold)
    val main=e.metadata.fights.firstOrNull { it.main==true }
    Text((main?.name?:e.subtitle.ifBlank { e.title }).uppercase(),style=athletic(if(large)32 else 24))
    main?.result?.takeIf { it.isNotBlank() }?.let { Text(it,fontWeight=FontWeight.Bold) }
}
@Composable fun FeaturedEventCard(event:Event,zone:ZoneId,open:()->Unit) =
    EventCard(event,zone,true,open)

@Composable fun EventCard(e:Event,zone:ZoneId,large:Boolean=false,open:()->Unit) {
    Surface(onClick=open,shape=RoundedCornerShape(16.dp),color=Tile,
        border=BorderStroke(1.dp,if(large) accent(e.sport).copy(alpha=.55f) else Line)) {
        Box(Modifier.fillMaxWidth()) {
            if(large) Canvas(Modifier.matchParentSize()) {
                val w=size.width
                val h=size.height
                for(i in 0..4) {
                    val x=w*(.65f+.1f*i)
                    drawLine(accent(e.sport).copy(alpha=.08f),androidx.compose.ui.geometry.Offset(x,h),
                        androidx.compose.ui.geometry.Offset(x+h*.48f,0f),w*.055f)
                }
            }
            Column(Modifier.padding(if(large)20.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    SportBadge(e.sport)
                    Spacer(Modifier.weight(1f))
                    when {
                        e.stale -> Text("STALE",color=Muted)
                        e.status=="live" -> LiveStatusIndicator()
                        else -> Text(when(e.status) {
                            "completed"->"FINAL"
                            "upcoming"->"SCHEDULED"
                            else->e.status.uppercase()
                        },fontSize=11.sp,color=Muted,fontWeight=FontWeight.Bold)
                    }
                }
                e.image_url?.takeIf { it.startsWith("https://") }?.let {
                    AsyncImage(it,null,Modifier.height(38.dp))
                }
                when(e.sport) {
                    "nba"->NBAEventCard(e,large)
                    "f1"->F1EventCard(e,large)
                    else->UFCEventCard(e,large)
                }
                HorizontalDivider(color=Line)
                Text(e.start_time.display(zone),color=Muted,fontSize=13.sp)
                if(large && e.status=="upcoming") CountdownTimer(e.start_time)
            }
        }
    }
}
@Composable fun SkeletonLoader() {
    Column(verticalArrangement=Arrangement.spacedBy(14.dp),modifier=Modifier.alpha(pulse())) {
        repeat(3){Box(Modifier.fillMaxWidth().height(148.dp).background(Tile,RoundedCornerShape(16.dp)))}
    }
}
@Composable fun EmptyState(message:String) {
    Text(message,color=Muted,modifier=Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(20.dp))
}
@Composable fun NetworkStatusBanner(message:String) {
    Text(message,color=White,fontSize=13.sp,modifier=Modifier.fillMaxWidth()
        .background(Line,RoundedCornerShape(8.dp)).padding(12.dp))
}
@Composable fun ErrorState(message:String,retry:()->Unit) {
    Column { NetworkStatusBanner(message); TextButton(onClick=retry) {Text("Retry")} }
}
@Preview(showBackground=true,backgroundColor=0xFF080A0D)
@Composable private fun DemoPreview() {
    SportTheme {
        Column {
            NetworkStatusBanner("DEMO • simulated scores")
            FeaturedEventCard(Event("nba-1","nba","Boston Celtics vs Miami Heat",1760000000,"live",
                scores=listOf(86,81),participants=listOf("BOS","MIA")),ZoneId.of("Asia/Kolkata")){}
        }
    }
}
