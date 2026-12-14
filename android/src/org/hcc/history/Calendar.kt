package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar as Cal

/** One feast or memory: name, traditions, note, link (an episode id or empty). */
data class Feast(val name: String, val trads: String, val note: String, val link: String)

object Saints {
    // Widgets.trads names the four traditions it knows; the Alexandrian rows add Coptic and Ethiopian
    private val extra = mapOf('C' to "Coptic", 'T' to "Ethiopian")
    fun trads(c: Context, t: String) = (listOf(Widgets.trads(c, t)) + t.mapNotNull { extra[it] }).filter { it.isNotEmpty() }.joinToString(" · ")
    fun on(c: Context, day: Cal) = Feasts.on(Widgets.saints(c), day).map { Feast(it[0], trads(c, it[1]), it[2], it[3]) }
}

/** The church calendar: the feasts and saints of a day, in every tradition, a day at a time. */
@Composable
fun CalendarScreen(open: (String) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val day = remember(offset) { Cal.getInstance().apply { add(Cal.DAY_OF_YEAR, offset) } }
    val feasts = remember(offset) { Saints.on(c, day) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("← Pray", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = close).padding(vertical = 8.dp))
                Text("CHURCH CALENDAR", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                Text(DateFormat.getDateInstance(DateFormat.FULL).format(day.time), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 4.dp))
            }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("← Day before", false) { offset-- }
                Chip("Today", offset == 0) { offset = 0 }
                Chip("Day after →", false) { offset++ }
            }
        }
        if (feasts.isEmpty()) item {
            Text("No feast or memory in the calendar for this day.", style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        }
        items(feasts) { f ->
            val go = f.link.takeIf { it.isNotEmpty() }
            Column(Modifier.fillMaxWidth().then(if (go != null) Modifier.clickable(role = Role.Button) { open(go) } else Modifier).padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(f.trads.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(f.name, style = MaterialTheme.typography.titleLarge)
                if (f.note.isNotEmpty()) Text(f.note, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                if (go != null) Text("Read the episode →", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item {
            Text("Fasting rules and the full year →", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary,
                modifier = Modifier.clickable(role = Role.Button) { open("ref-calendar") }.padding(horizontal = 20.dp, vertical = 16.dp))
        }
    }
}
