package app.flake.client

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- Colori Flake: viola e nero ----
private val Ink = Color(0xFF0B0B10)
private val Surface1 = Color(0xFF16161F)
private val Violet = Color(0xFF7C3AED)
private val VioletLight = Color(0xFFA78BFA)
private val VioletDark = Color(0xFF3B1A78)
private val TextMain = Color(0xFFEDEDF5)
private val TextDim = Color(0xFF9A9AB0)

private val FlakeColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = VioletLight,
    background = Ink,
    surface = Surface1,
    onBackground = TextMain,
    onSurface = TextMain,
)

// ---- Dati ----
data class Server(val name: String, val host: String, val port: Int)

object ServerStore {
    private const val PREFS = "flake"
    private const val KEY = "servers"

    fun load(ctx: Context): List<Server> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        return raw.lines().mapNotNull { line ->
            val p = line.split("\t")
            if (p.size == 3) p[2].toIntOrNull()?.let { Server(p[0], p[1], it) } else null
        }
    }

    fun save(ctx: Context, list: List<Server>) {
        val raw = list.joinToString("\n") { "${it.name}\t${it.host}\t${it.port}" }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, raw).apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = FlakeColors) {
                FlakeApp(applicationContext)
            }
        }
    }
}

@Composable
fun FlakeApp(ctx: Context) {
    val servers = remember { mutableStateListOf<Server>().also { it.addAll(ServerStore.load(ctx)) } }
    var selected by remember { mutableStateOf<Server?>(null) }
    var running by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    fun persist() = ServerStore.save(ctx, servers.toList())

    Scaffold(
        containerColor = Ink,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = Violet,
                contentColor = Color.White,
            ) { Text("+", fontSize = 28.sp) }
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(horizontal = 20.dp),
        ) {
            Text(
                "FLAKE CLIENT",
                color = VioletLight,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 24.dp),
            )
            Text(
                "I tuoi server",
                color = TextDim,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            if (servers.isEmpty()) {
                Text(
                    "Nessun server salvato. Tocca + per aggiungerne uno.",
                    color = TextDim,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(servers) { s ->
                    val isSel = s == selected
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSel) VioletDark else Surface1,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = s },
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                Text("${s.host}:${s.port}", color = TextDim, fontSize = 13.sp)
                            }
                            TextButton(onClick = {
                                servers.remove(s)
                                if (selected == s) selected = null
                                persist()
                            }) { Text("Elimina", color = VioletLight) }
                        }
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .background(Surface1, RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Text("Stato", color = TextDim, fontSize = 12.sp)
                Text(
                    when {
                        selected == null -> "Seleziona un server."
                        running -> "Pronto su ${selected!!.name}. (v0.1: il collegamento di rete arriva nella prossima versione)"
                        else -> "${selected!!.name} selezionato."
                    },
                    color = TextMain,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Button(
                onClick = { if (selected != null) running = !running },
                enabled = selected != null,
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) { Text(if (running) "Ferma" else "Avvia") }
        }
    }

    if (showAdd) {
        AddServerDialog(
            onDismiss = { showAdd = false },
            onAdd = { s ->
                servers.add(s)
                persist()
                showAdd = false
            },
        )
    }
}

@Composable
fun AddServerDialog(onDismiss: () -> Unit, onAdd: (Server) -> Unit) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("19132") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text("Nuovo server", color = TextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(host, { host = it }, label = { Text("Indirizzo (IP o dominio)") }, singleLine = true)
                OutlinedTextField(
                    port,
                    { port = it },
                    label = { Text("Porta Bedrock") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && host.isNotBlank(),
                onClick = {
                    val clean = { t: String -> t.trim().replace(Regex("[\\t\\r\\n]"), " ") }
                    val p = port.toIntOrNull()?.takeIf { it in 1..65535 } ?: 19132
                    onAdd(Server(clean(name), clean(host), p))
                },
            ) { Text("Aggiungi", color = VioletLight) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla", color = TextDim) }
        },
    )
}
