package br.com.conferirimovel

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Editor(vm: InspectionViewModel, i: Inspection, room: Room, item: Item,
           back: () -> Unit, copy: (String) -> Unit, save: (Item) -> Unit) {
    var condition by rememberSaveable { mutableStateOf(item.condition) }
    var claim by rememberSaveable { mutableStateOf(item.dispute) }
    var page by rememberSaveable { mutableStateOf(item.page) }
    var note by rememberSaveable { mutableStateOf(item.note) }
    var declared by rememberSaveable { mutableStateOf(item.declared) }
    var showError by rememberSaveable { mutableStateOf(false) }
    var remove by rememberSaveable { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) showCamera = true
        else vm.notice = "Câmera sem permissão. Continue por texto ou libere nas configurações."
    }
    val edited = item.copy(condition = condition, note = note, dispute = claim, page = page, declared = declared)
    val go = guardedBack(edited != item, back)
    val review = item.needsReview(i.source)
    var confirmed by rememberSaveable { mutableStateOf(false) }
    val pos = room.items.indexOfFirst { it.id == item.id } + 1
    val missingNote = !ReportRules.acceptable(claim, note)
    val missingState = condition == Condition.PENDING && (claim || item.condition == Condition.PENDING)
    Page(room.name, go, "$pos de " + room.items.size) {
        LinearProgressIndicator(progress = { pos.toFloat() / room.items.size },
            modifier = Modifier.fillMaxWidth().height(7.dp))
        Title(item.name)
        Section("No laudo")
        if (review) {
            Text("O laudo de referência mudou. Confira a página, o trecho e a observação antes de salvar.",
                color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .toggleable(confirmed, role = Role.Checkbox, onValueChange = { confirmed = it }),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Checkbox(confirmed, onCheckedChange = null)
                Text(if (i.source == null) "Conferi os dados sem anexo" else "Conferi com o novo anexo")
            }
        }
        Field("Trecho do laudo (opcional)", declared, 1400, 2) { declared = it }
        Field("Página (opcional)", page, 20) { page = it }
        Section("Como está agora?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Condition.entries.filter { it != Condition.PENDING }.forEach { option ->
                val damaged = option == Condition.DAMAGED
                val c = MaterialTheme.colorScheme
                FilterChip(selected = condition == option, onClick = { condition = option },
                    label = { Text(option.label) }, modifier = Modifier.heightIn(min = 48.dp),
                    leadingIcon = if (condition == option) ({ Text("✓") }) else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (damaged) c.tertiaryContainer else c.primaryContainer,
                        selectedLabelColor = if (damaged) c.onTertiaryContainer else c.onPrimaryContainer))
            }
        }
        if (item.condition != Condition.PENDING) {
            TextButton(onClick = { condition = Condition.PENDING; claim = false }) {
                Text(if (condition == Condition.PENDING) "Não conferido" else "Voltar a não conferido")
            }
        }
        if (showError && missingState) Text("Escolha o estado do item.", color = MaterialTheme.colorScheme.error)
        Field("O que você encontrou?", note, 2000, 2,
            if (showError && missingNote) "Descreva o que diverge do laudo." else null) { note = it }
        item.photos.forEachIndexed { index, photo ->
            key(photo.name) {
                val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, photo.name) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { preview(vm.archive.path(i, photo), 420) }.getOrNull()
                    }
                }
                val thumb = bmp
                if (thumb != null) Image(thumb.asImageBitmap(), "Foto " + (index + 1) + " de " + item.name,
                    Modifier.fillMaxWidth().height(156.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit)
                Hint("Foto " + (index + 1) + " · " + displayTime(photo.created))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { vm.present(i, photo) }) { Text("Ampliar") }
                    TextButton(onClick = { vm.present(i, photo, room.name + " · " + item.name) }) { Text("Enviar foto") }
                    TextButton(onClick = { remove = photo.name }) { Text("Excluir") }
                }
            }
        }
        OutlinedButton(onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                showCamera = true
            else permission.launch(Manifest.permission.CAMERA)
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(12.dp)) {
            Icon(painterResource(R.drawable.ic_camera), null)
            Spacer(Modifier.width(10.dp))
            Text("Fotografar")
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(value = claim, role = Role.Checkbox, onValueChange = { claim = it }),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Checkbox(claim, onCheckedChange = null)
            Text("Diverge do laudo")
        }
        if (claim) {
            Hint("Inclua também o que ficou de fora do laudo.")
            if (!missingNote && (!review || confirmed)) Action("Copiar ressalva") { copy(edited.statement(room.name)) }
        }
        Action("Salvar e continuar", true) {
            showError = true
            if (review && !confirmed) vm.notice = "Confirme a nova referência antes de salvar."
            else if (!missingNote && !missingState) save(edited.copy(sourceHash = i.source?.sha))
            else vm.notice = "Confira os campos marcados."
        }
    }
    item.photos.find { it.name == remove }?.let { ref ->
        Confirm("Excluir a foto?", "O original será apagado. As versões de PDF já emitidas permanecem.",
            "Excluir", { remove = "" }) { remove = ""; vm.remove(i, item, ref) }
    }
    if (showCamera) Capture(room.name + " · " + item.name,
        newFile = { vm.beginCapture(i) }, cancel = { showCamera = false },
        failure = { showCamera = false; vm.cameraError(it) },
        success = { showCamera = false; vm.captured(i.id, item.id, it) })
}
