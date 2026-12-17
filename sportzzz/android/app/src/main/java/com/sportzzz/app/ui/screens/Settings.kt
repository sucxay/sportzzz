package com.sportzzz.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.sportzzz.app.BuildConfig
import com.sportzzz.app.data.model.Preferences
import com.sportzzz.app.data.model.DEFAULT_BACKEND_URL
import com.sportzzz.app.ui.components.*
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.viewmodel.ScreenState
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.time.ZoneId

@Composable fun SettingsScreen(state:ScreenState,save:(Preferences)->Unit,retry:()->Unit) {
    val p=state.prefs
    var url by rememberSaveable(p.url) {mutableStateOf(p.url)}
    var zone by rememberSaveable(p.zone) {mutableStateOf(p.zone)}
    val parsed=url.trim().toHttpUrlOrNull()
    val valid=parsed!=null && (BuildConfig.DEBUG||parsed.isHttps)&&parsed.username.isBlank()&&
        parsed.password.isBlank()&&parsed.query==null&&parsed.fragment==null
    val validZone=zone=="Device" || zone in remember {ZoneId.getAvailableZoneIds()}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("SETTINGS",style=athletic(34))
        SectionHeader("Data source")
        NetworkStatusBanner(when {
            p.demo->"Local demo • simulated events and scores"
            state.loading->"Checking backend…"
            state.error!=null->"Disconnected • ${state.error}"
            state.feed?.demo==true->"Connected • server demo"
            else->"Connected • Jolpica and BALLDONTLIE"
        })
        OutlinedTextField(url,{url=it},label={Text("Backend URL")},singleLine=true,
            modifier=Modifier.fillMaxWidth(),isError=url.isNotEmpty()&&!valid)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick={save(p.copy(url=url.trim(),demo=false));if(!p.demo&&url.trim()==p.url)retry()},enabled=valid) {
                Text("Connect")
            }
            OutlinedButton(onClick={save(p.copy(demo=true))},enabled=!p.demo){Text("Use demo")}
        }
        if (p.demo || url != DEFAULT_BACKEND_URL) {
            TextButton(onClick = {
                url = DEFAULT_BACKEND_URL
                save(p.copy(demo = false, url = DEFAULT_BACKEND_URL))
            }) { Text("Use Sportzzz server") }
        }
        Text("F1 schedules and latest result. NBA scores and UFC listings require a server key. Live F1 timing is unavailable.",color=Muted,fontSize=14.sp)
        SectionHeader("Default sport")
        SportFilterChips(p.sport){save(p.copy(sport=it))}
        SectionHeader("Live refresh")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf(60,120,300).forEach { seconds->
                FilterChip(p.interval==seconds,{save(p.copy(interval=seconds))},{Text("${seconds/60} min")})
            }
        }
        SectionHeader("Time zone")
        OutlinedTextField(zone,{zone=it},label={Text("IANA zone or Device")},isError=!validZone,
            modifier=Modifier.fillMaxWidth(),singleLine=true)
        Row {
            TextButton({zone="Device"}){Text("Device")}
            TextButton({zone="Asia/Kolkata"}){Text("Kolkata")}
            Button({save(p.copy(zone=zone))},enabled=validZone&&p.zone!=zone){Text("Apply")}
        }
        Text("Sportzzz  ${BuildConfig.VERSION_NAME}   /   Never miss the action.",color=Muted,fontSize=13.sp)
    }
}
