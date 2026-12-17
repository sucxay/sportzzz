package com.sportzzz.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.sportzzz.app.domain.model.Event
import com.sportzzz.app.ui.components.*
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.utils.*
import java.time.ZoneId

@Composable fun DetailsScreen(e:Event,zone:ZoneId) {
    val d=e.metadata
    LazyColumn(contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { FeaturedEventCard(e,zone){} }
        if(e.venue.isNotBlank()&&e.sport!="f1") item {Text(e.venue)}
        when(e.sport) {
            "f1" -> {
                if(d.sessions.isNotEmpty())item { SectionHeader("Race weekend") }
                items(d.sessions){s->
                    Row {Text(s.name,Modifier.weight(1f)); Text(s.time.display(zone),color=Muted)}
                }
                if(d.positions.isNotEmpty())item {SectionHeader("Classification")}
                itemsIndexed(d.positions){i,name->Text("%02d     %s".format(i+1,name),style=athletic(21))}
            }
            "nba" -> {
                if(d.quarters.isNotEmpty())item {SectionHeader("Points by quarter")}
                itemsIndexed(d.quarters){i,score->Text("Q${i+1}      $score",style=athletic(23))}
            }
            "ufc" -> {
                if(d.fights.isEmpty())item { EmptyState("Fight card unavailable from this feed.") }
                d.fights.sortedByDescending {it.main==true}.groupBy {it.segment}.forEach {(segment,bouts)->
                    item {SectionHeader(when(segment){"main_card"->"Main card";null->"Fights";else->segment.replace('_',' ')})}
                    items(bouts) {f->
                        Column {
                            Text(f.name,style=athletic(23))
                            Text(listOfNotNull(f.weight,f.result).joinToString("  ·  "),color=Muted)
                        }
                    }
                }
            }
        }
        item {Text("${e.data_source}  ·  Updated ${e.last_updated.display(zone)}  ·  ${zone.id}",color=Muted,fontSize=12.sp)}
    }
}
