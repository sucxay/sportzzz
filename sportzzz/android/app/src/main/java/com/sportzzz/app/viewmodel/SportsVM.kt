package com.sportzzz.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sportzzz.app.data.model.*
import com.sportzzz.app.data.repository.Repository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.time.Instant

data class ScreenState(val prefs:Preferences=Preferences(),val feed:Feed?=null,
    val preferencesLoaded:Boolean=false,val loading:Boolean=true,val error:String?=null,val checked:Long=0)
class SportsVM(private val repo:Repository, preferences:Flow<Preferences>,
    private val persist:suspend (Preferences)->Unit):ViewModel() {
    private val mutable=MutableStateFlow(ScreenState())
    val state=mutable.asStateFlow()
    private var job:Job?=null
    init {
        viewModelScope.launch {
            preferences.collect { p ->
                val old=mutable.value
                if(old.checked==0L || old.prefs.demo!=p.demo || old.prefs.url!=p.url) {
                    job?.cancel()
                    mutable.value=ScreenState(p, preferencesLoaded=true)
                    refresh(true)
                } else mutable.value=old.copy(prefs=p)
            }
        }
    }
    fun save(p:Preferences) { viewModelScope.launch { persist(p) } }
    fun refresh(force:Boolean=false) {
        if(!mutable.value.preferencesLoaded || (!force && job?.isActive==true)) return
        job=viewModelScope.launch {
            val old=mutable.value
            mutable.update { it.copy(loading=true) }
            try {
                val data=repo.load(old.prefs)
                ensureActive()
                mutable.update { it.copy(feed=data,loading=false,error=null,checked=Instant.now().epochSecond) }
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) {
                val msg=when {
                    e is HttpException && e.code()==429 -> "Rate limited. Try again later."
                    e is kotlinx.serialization.SerializationException -> "Invalid response from server."
                    else -> "Cannot reach server. Check the address and connection."
                }
                mutable.update { it.copy(loading=false,error=msg) }
            }
        }
    }
}
