package com.routina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.routina.app.core.Store
import com.routina.app.core.tr

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val log by Store.log.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("History", "سجل التنفيذ"), onBack)
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (log.isEmpty()) item { Text(tr("Nothing has run yet.", "لم يُنفَّذ أي روتين بعد."), color = Muted) }
            items(log) {
                Text(it, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(14.dp))
            }
        }
    }
}
