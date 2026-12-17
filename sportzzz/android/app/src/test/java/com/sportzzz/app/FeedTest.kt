package com.sportzzz.app

import com.sportzzz.app.data.model.*
import com.sportzzz.app.data.remote.Network
import com.sportzzz.app.data.repository.Repository
import com.sportzzz.app.viewmodel.SportsVM
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class FeedTest {
    @Test fun freshInstallUsesRender() = runBlocking {
        var requested: String? = null
        val repo = Repository({ error("Unexpected fixture load") }) { url ->
            requested = url
            Feed(emptyList(), false)
        }
        assertFalse(repo.load(Preferences()).demo)
        assertEquals("https://sportzzz-gu1p.onrender.com/", requested)
        repo.load(Preferences(url = "https://custom.example/"))
        assertEquals("https://custom.example/", requested)
    }
    @Test fun parsing() {
        val sample="""{"demo":false,"events":[{"id":"nba-7","title":"A vs B","sport":"nba","start_time":0,"status":"live","scores":[1,2],"metadata":{"period":1,"clock":null}}],"total":1}"""
        val e=Network.codec.decodeFromString<Feed>(sample).events.single()
        assertEquals(1,e.metadata.period)
        assertEquals(5,e.local(ZoneId.of("Asia/Kolkata")).hour)
        assertEquals(listOf(1,2),e.scores)
    }
    @Test fun fixtureRepository()=runBlocking {
        val repo=Repository(fixture={File("src/main/assets/demo.json").readText()})
        val data=repo.load(Preferences(demo=true))
        assertTrue(data.demo)
        assertEquals(setOf("nba","ufc","f1"),data.events.map {it.sport}.toSet())
        assertTrue(data.events.all {it.start_time>0})
        assertEquals(data,repo.load(Preferences(demo=true)))
    }
    @Test fun staleOnFailure()=runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            var fail=false
            val gate=CompletableDeferred<Unit>()
            val repo=Repository({error("no fixture")}) {
                gate.await()
                if(fail) error("offline")
                Feed(emptyList(),false)
            }
            val vm=SportsVM(repo,flowOf(Preferences(demo=false)),{})
            assertTrue(vm.state.value.loading)
            gate.complete(Unit)
            val initial=withTimeout(3000){vm.state.first {!it.loading}}
            assertTrue(initial.feed!!.events.isEmpty())
            fail=true
            vm.refresh(true)
            val stale=withTimeout(3000){vm.state.first {it.error!=null}}
            assertEquals(initial.feed,stale.feed)
        } finally {Dispatchers.resetMain()}
    }
}
