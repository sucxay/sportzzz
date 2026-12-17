package com.sportzzz.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.sportzzz.app.data.model.Preferences
import com.sportzzz.app.data.model.Feed
import com.sportzzz.app.data.remote.Network
import com.sportzzz.app.domain.model.Event
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.map
import java.time.Instant

private val Context.storage by preferencesDataStore("settings")
class Settings(private val context:Context) {
    private val demo=booleanPreferencesKey("demo")
    private val url=stringPreferencesKey("url")
    private val zone=stringPreferencesKey("zone")
    private val sport=stringPreferencesKey("sport")
    private val interval=intPreferencesKey("interval")
    val flow=context.storage.data.map {
        Preferences(it[demo]?:true,it[url].orEmpty(),it[zone]?:"Asia/Kolkata",it[sport]?:"all",it[interval]?:60)
    }
    suspend fun save(p:Preferences) {
        context.storage.edit {
            it[demo]=p.demo
            it[url]=p.url
            it[zone]=p.zone
            it[sport]=p.sport
            it[interval]=p.interval
        }
    }
}

class Repository(private val fixture:()->String,
    private val remote:suspend (String)->Feed={ Network.api(it).events() }) {
    private val anchor=Instant.now().epochSecond
    suspend fun load(p:Preferences):Feed=withContext(Dispatchers.IO) {
        if(p.demo) Feed(Network.codec.decodeFromString<List<Event>>(fixture()).map {it.relative(anchor)},true)
        else remote(p.url)
    }
}
