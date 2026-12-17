package com.sportzzz.app.utils

import java.time.*
import java.time.format.DateTimeFormatter
fun Long.display(zone:ZoneId,pattern:String="EEE, d MMM  ·  HH:mm"):String =
    Instant.ofEpochSecond(this).atZone(zone).format(DateTimeFormatter.ofPattern(pattern))
fun String.zoneId():ZoneId=if(this=="Device") ZoneId.systemDefault() else ZoneId.of(this)
