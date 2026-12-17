package com.sportzzz.app

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sportzzz.app.data.repository.*
import com.sportzzz.app.ui.navigation.*
import com.sportzzz.app.ui.theme.*
import com.sportzzz.app.viewmodel.*

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val context=applicationContext
        setContent {
            SportTheme {
                val vm=viewModel<SportsVM> {
                    val settings=Settings(context)
                    SportsVM(Repository(fixture={context.assets.open("demo.json").bufferedReader().use {it.readText()}}),
                        settings.flow,settings::save)
                }
                val state by vm.state.collectAsState()
                Box(Modifier.fillMaxSize()) {
                    SportApp(vm)
                    AnimatedVisibility(state.loading&&state.feed==null&&state.error==null&&state.prefs.demo,
                        exit=fadeOut()+scaleOut(targetScale=1.08f)) {
                        Column(Modifier.fillMaxSize().background(Ink),horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.Center) {
                            Image(painterResource(R.drawable.mark),null,Modifier.size(130.dp))
                            Wordmark()
                            Text("Never miss the action.",color=Muted)
                        }
                    }
                }
            }
        }
    }
}
