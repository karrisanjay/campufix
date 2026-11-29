package com.example.cse226

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun StudentProfile(){
    var expanded by remember { mutableStateOf(false) }
    val buttonColor by animateColorAsState(
        targetValue = if (expanded)
            MaterialTheme.colorScheme.primary
        else
            MaterialTheme.colorScheme.secondary,
        label = "buttonColor",
//        animationSpec = TODO(),
//        finishedListener = TODO()
    )
    Column(modifier= Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement= Arrangement.Center,
        horizontalAlignment= Alignment.CenterHorizontally){
        Card(modifier=Modifier.animateContentSize().padding(16.dp)){
          Column(modifier=Modifier.padding(20.dp)){
              Text(
                  text="karri_sanjay",
                  style=MaterialTheme.typography.headlineSmall
              )
              Text(
                  text="Btech 4th YEAR"
              )
              AnimatedVisibility(visible = expanded,
                  enter=fadeIn(),
                  exit=fadeOut()) {
                  Column(
                      modifier=Modifier.padding(top=12.dp)
                  ){
                      Text("Email:")
                      Text("Phone")
                      Text("address")
                  }

              }
              Button(onClick={expanded=!expanded}){
                  Text(text=if(expanded)"hide details" else "show details")
              }
          }


        }
    }

}
