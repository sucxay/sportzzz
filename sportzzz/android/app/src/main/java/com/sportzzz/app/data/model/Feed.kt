package com.sportzzz.app.data.model

import com.sportzzz.app.domain.model.Event
import kotlinx.serialization.Serializable

@Serializable data class Feed(val events:List<Event>, val demo:Boolean, val warnings:List<String> = emptyList())
data class Preferences(val demo:Boolean=true,val url:String="",val zone:String="Asia/Kolkata",
    val sport:String="all",val interval:Int=60)
