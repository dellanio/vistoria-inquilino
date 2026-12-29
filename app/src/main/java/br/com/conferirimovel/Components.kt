package br.com.conferirimovel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun Page(title: String, back: (() -> Unit)? = null, side: String = "",
         content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = if (back == null) 20.dp else 6.dp, end = 20.dp)
            .heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
            if (back != null) IconButton(onClick = back, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_back), "Voltar")
            }
            Text(title, Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (side.isNotEmpty()) Text(side, style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() })
}

@Composable
fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp).semantics { heading() })
}

@Composable
fun Hint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun Action(text: String, primary: Boolean = false, action: () -> Unit) {
    val size = Modifier.fillMaxWidth().heightIn(min = 54.dp)
    val shape = RoundedCornerShape(14.dp)
    if (primary) Button(onClick = action, modifier = size, shape = shape) {
        Text(text, fontWeight = FontWeight.Bold)
    } else OutlinedButton(onClick = action, modifier = size, shape = shape) { Text(text) }
}

@Composable
fun Entry(name: String, hint: String, onPress: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .clickable(role = Role.Button, onClick = onPress).padding(vertical = 12.dp)) {
        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Hint(hint)
    }
    HorizontalDivider()
}

@Composable
fun Field(label: String, value: String, limit: Int = 120, lines: Int = 1,
          error: String? = null, update: (String) -> Unit) {
    val help = error ?: if (value.length >= limit) "Limite de $limit caracteres." else null
    OutlinedTextField(value, { update(it.take(limit)) },
        modifier = Modifier.fillMaxWidth(), label = { Text(label) },
        shape = RoundedCornerShape(12.dp), singleLine = lines == 1, minLines = lines,
        supportingText = if (help != null) ({ Text(help) }) else null,
        isError = error != null, textStyle = MaterialTheme.typography.bodyLarge)
}

@Composable
fun Confirm(title: String, message: String, action: String, close: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = accept) { Text(action) } },
        dismissButton = { TextButton(onClick = close) { Text("Cancelar") } })
}

@Composable
fun Prompt(title: String, label: String, initial: String = "", action: String = "Adicionar",
           limit: Int = 60, lines: Int = 1, close: () -> Unit, accept: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = close, title = { Text(title) },
        text = { Field(label, value, limit, lines) { value = it } },
        confirmButton = {
            TextButton(onClick = { accept(value.trim()) }, enabled = value.isNotBlank() || initial.isNotEmpty()) {
                Text(action)
            }
        }, dismissButton = { TextButton(onClick = close) { Text("Cancelar") } })
}

@Composable
fun guardedBack(changed: Boolean, back: () -> Unit): () -> Unit {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val go: () -> Unit = { if (changed) confirm = true else back() }
    BackHandler { go() }
    if (confirm) Confirm("Descartar alterações?", "As fotos já salvas serão mantidas.",
        "Descartar", { confirm = false }) { confirm = false; back() }
    return go
}
