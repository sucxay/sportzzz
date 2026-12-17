package com.sportzzz.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.*
import androidx.navigation.compose.*
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.ui.components.*
import com.sportzzz.app.ui.screens.*
import com.sportzzz.app.utils.*
import com.sportzzz.app.viewmodel.*
import java.time.Instant
import kotlinx.coroutines.delay

private val tabs=linkedMapOf("Home" to Icons.Rounded.Home,"Live" to Icons.Rounded.Sensors,
    "Calendar" to Icons.Rounded.CalendarMonth,"Results" to Icons.Rounded.Leaderboard)

@Composable fun BottomNavigationBar(active:String,onSelect:(String)->Unit) {
    NavigationBar(containerColor=Panel,tonalElevation=0.dp) {
        tabs.forEach {(name,icon)->
            NavigationBarItem(selected=name==active,onClick={onSelect(name)},
                icon={Icon(icon,null)},label={Text(name,fontSize=12.sp)},
                colors=NavigationBarItemDefaults.colors(selectedIconColor=Lime,selectedTextColor=Lime,
                    indicatorColor=Line,unselectedIconColor=Muted,unselectedTextColor=Muted))
        }
    }
}
@Composable fun Wordmark() {
    Row {
        Text("SPORT",style=athletic(29),fontStyle=FontStyle.Italic)
        Text("ZZZ",style=athletic(29),fontStyle=FontStyle.Italic,color=Lime)
    }
}
@Composable fun SportApp(vm:SportsVM) {
    val state by vm.state.collectAsStateWithLifecycle()
    val nav=rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route=entry?.destination?.route?:"Home"
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val prefs=state.prefs
    val zone=prefs.zone.zoneId()
    LaunchedEffect(lifecycle,route,prefs) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if(!prefs.demo) {
                // The ViewModel owns the first request once DataStore has loaded.
                val lastCheck = vm.state.value.checked
                if(lastCheck > 0 && Instant.now().epochSecond-lastCheck>=prefs.interval) vm.refresh()
                while(route=="Live"||route.startsWith("event/")) {
                    delay(prefs.interval*1000L)
                    vm.refresh()
                }
            }
        }
    }
    Scaffold(containerColor=Ink,topBar={
        Column(Modifier.background(Ink).statusBarsPadding().padding(horizontal=16.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min=70.dp),verticalAlignment=Alignment.CenterVertically) {
                if(route !in tabs) IconButton({nav.popBackStack()}) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack,"Back")
                }
                Column(Modifier.weight(1f)) {
                    Wordmark()
                    Text(Instant.now().epochSecond.display(zone,"EEEE, d MMMM"),color=Muted,fontSize=12.sp)
                }
                if(prefs.demo||state.feed?.demo==true) Text("DEMO",color=Lime,fontWeight=FontWeight.Bold,fontSize=12.sp)
                if(route!="Settings") IconButton({nav.navigate("Settings"){launchSingleTop=true}}) {
                    Icon(Icons.Rounded.Settings,"Settings")
                }
            }
        }
    },bottomBar={
        if(route in tabs) BottomNavigationBar(route){ tab->
            if(tab!=route) nav.navigate(tab) {
                popUpTo("Home"){saveState=true}
                launchSingleTop=true
                restoreState=true
            }
        }
    }) {padding->
        NavHost(nav,"Home",Modifier.padding(padding),enterTransition={fadeIn()},exitTransition={fadeOut()}) {
            tabs.keys.forEach { name->
                composable(name){FeedScreen(name,state,{vm.refresh()}){nav.navigate("event/${it.id}")}}
            }
            composable("Settings"){SettingsScreen(state,vm::save){vm.refresh()}}
            composable("event/{id}") { back->
                val event=state.feed?.events?.find {it.id==back.arguments?.getString("id")}
                when {
                    event!=null->DetailsScreen(event.copy(stale=event.stale||state.error!=null),zone)
                    state.loading->SkeletonLoader()
                    else->ErrorState("Event unavailable"){vm.refresh()}
                }
            }
        }
    }
}
