package com.sportzzz.app.data.model

import com.sportzzz.app.domain.model.Event
import kotlinx.serialization.Serializable

@Serializable data class Feed(val events:List<Event>, val demo:Boolean, val warnings:List<String> = emptyList())

const val DEFAULT_BACKEND_URL = "https://sportzzz-gu1p.onrender.com/"

data class Preferences(val demo:Boolean=false,val url:String=DEFAULT_BACKEND_URL,val zone:String="Asia/Kolkata",
    val sport:String="all",val interval:Int=60)
