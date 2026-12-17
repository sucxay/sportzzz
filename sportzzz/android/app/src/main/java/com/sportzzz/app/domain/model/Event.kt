package com.sportzzz.app.domain.model

import kotlinx.serialization.Serializable
import java.time.*

@Serializable data class Session(val name:String, val time:Long)
@Serializable data class Fight(val name:String, val main:Boolean?=false, val segment:String?=null,
    val weight:String?=null, val result:String?=null)
@Serializable data class Details(
    val period:Int?=null, val clock:String?=null, val quarters:List<String> = emptyList(),
    val positions:List<String> = emptyList(), val sessions:List<Session> = emptyList(),
    val fights:List<Fight> = emptyList()
)
@Serializable data class Event(
    val id:String, val sport:String, val title:String, val start_time:Long, val status:String,
    val subtitle:String="", val venue:String="", val end_time:Long?=null,
    val scores:List<Int> = emptyList(), val participants:List<String> = emptyList(),
    val image_url:String?=null, val metadata:Details=Details(), val data_source:String="Demo",
    val last_updated:Long=0, val stale:Boolean=false
) {
    fun local(zone:ZoneId):ZonedDateTime = Instant.ofEpochSecond(start_time).atZone(zone)
    fun relative(anchor:Long) = copy(start_time=start_time+anchor,last_updated=anchor,
        metadata=metadata.copy(sessions=metadata.sessions.map { it.copy(time=it.time+anchor) }))
}
