package com.sportzzz.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.sportzzz.app.domain.model.Event
import com.sportzzz.app.ui.components.*
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.utils.*
import com.sportzzz.app.viewmodel.ScreenState
import java.time.*
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DateSelector(date:LocalDate,today:LocalDate,select:(LocalDate)->Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton({expanded=true}) {Text(date.format(DateTimeFormatter.ofPattern("MMMM yyyy  ▾")))}
        TextButton({select(today)}) { Text("Today") }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        (-3..3).forEach { offset ->
            val day=date.plusDays(offset.toLong())
            Surface(onClick={select(day)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp),
                color=if(offset==0)Lime else Tile,contentColor=if(offset==0)Ink else White) {
                Column(Modifier.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(day.format(DateTimeFormatter.ofPattern("EEE")),fontSize=11.sp)
                    Text(day.dayOfMonth.toString(),style=athletic(20))
                }
            }
        }
    }
    if(expanded) {
        val picker=rememberDatePickerState(initialSelectedDateMillis=date.toEpochDay()*86400000L)
        DatePickerDialog(onDismissRequest={expanded=false},confirmButton={
            TextButton({
                picker.selectedDateMillis?.let {select(LocalDate.ofEpochDay(it/86400000L))}
                expanded=false
            }) { Text("Show events") }
        }) { DatePicker(picker) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FeedScreen(tab:String,state:ScreenState,retry:()->Unit,open:(Event)->Unit) {
    val p=state.prefs
    val zone=p.zone.zoneId()
    val today=LocalDate.now(zone)
    var day by rememberSaveable(p.zone){mutableLongStateOf(today.toEpochDay())}
    var sport by rememberSaveable(p.sport){mutableStateOf(p.sport)}
    val events=remember(state.feed,state.error,sport) {
        state.feed?.events.orEmpty().filter {sport=="all"||it.sport==sport}
            .map { if(state.error!=null) it.copy(stale=true) else it }.sortedBy {it.start_time}
    }
    val live=events.filter { it.status=="live" && !it.stale }
    val upcoming=events.filter {it.status=="upcoming"}
    val results=events.filter {it.status=="completed"}.reversed()
    val feature=live.firstOrNull()?:upcoming.firstOrNull()
    val notices=state.feed?.warnings.orEmpty().filter {sport=="all"||it.startsWith(sport,true)}
    fun LazyListScope.group(label:String,rows:List<Event>,empty:String="No events listed.") {
        item {SectionHeader(label)}
        if(rows.isEmpty()) item { EmptyState(empty) }
        items(rows,key={"$label/${it.id}"}) {e->EventCard(e,zone){open(e)}}
    }
    PullToRefreshBox(isRefreshing=state.loading&&state.feed!=null,onRefresh=retry,modifier=Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp,4.dp,16.dp,36.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(tab!="Home") item {Text(tab.uppercase(),style=athletic(36))}
            item {SportFilterChips(sport){sport=it}}
            if(tab=="Calendar") item {
                Column {
                    DateSelector(LocalDate.ofEpochDay(day),today){day=it.toEpochDay()}
                    Text(zone.id,Modifier.padding(top=12.dp),color=Muted,fontSize=13.sp)
                }
            }
            if(state.error!=null) item {ErrorState(state.error+if(state.feed!=null)" Showing stale data." else "",retry)}
            if(state.loading&&state.feed==null) item {SkeletonLoader()}
            if(state.feed==null)return@LazyColumn
            if(notices.isNotEmpty()) item {NetworkStatusBanner(notices.joinToString("\n"))}
            when(tab) {
                "Home"->{
                    if(feature!=null) item {FeaturedEventCard(feature,zone){open(feature)}}
                    group("Live now",live,"No confirmed live events.")
                    group("Today’s events",events.filter {it.local(zone).toLocalDate()==today})
                    group("Upcoming events",upcoming.take(5))
                    group("Recent results",results.take(4))
                }
                "Live"->{
                    item {Text("Last checked  ${state.checked.display(zone,"HH:mm:ss")}  ·  ${zone.id}",color=Muted,fontSize=13.sp)}
                    group("Live now",live,if(notices.isNotEmpty()||state.error!=null)
                        "No verified scores. Some feeds are unavailable." else "Nothing live right now.")
                    val stale=events.filter {it.stale&&it.status=="live"}
                    if(stale.isNotEmpty())group("Last known scores",stale)
                }
                "Calendar"->{
                    val rows=events.filter {it.local(zone).toLocalDate().toEpochDay()==day}
                    rows.firstOrNull {it.status=="upcoming"}?.let {item {CountdownTimer(it.start_time)}}
                    group(LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE, d MMM")),rows)
                }
                else->{
                    if(results.isEmpty())item {EmptyState("No recent results.")}
                    results.groupBy {it.local(zone).toLocalDate()}.forEach {(date,rows)->
                        group(date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),rows)
                    }
                }
            }
        }
    }
}
