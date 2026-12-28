package br.com.conferirimovel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Review(i: Inspection, vm: InspectionViewModel, back: () -> Unit, copy: (String) -> Unit) {
    var savingName by rememberSaveable { mutableStateOf("") }
    var receiptFor by rememberSaveable { mutableStateOf("") }
    var confirmZip by rememberSaveable { mutableStateOf(false) }
    var previewFor by rememberSaveable { mutableStateOf("") }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val file = i.editions.find { it.file.name == savingName }?.file
        if (uri != null && file != null) vm.export(i, file, uri)
        savingName = ""
    }
    val saveZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.export(i, null, uri)
    }
    Page("Revisão e envio", back) {
        Title(i.property)
        Text(progress(i))
        if (i.checked < i.items.size) {
            Hint("O relatório completo indicará cada item pendente como não conferido.")
        }
        Section("Ressalvas — " + i.disputes)
        if (i.toRecheck > 0) Text("Confira os itens marcados com “Revisar anexo” antes de gerar outra versão.",
            color = MaterialTheme.colorScheme.error)
        i.selected(true).filterNot { it.second.needsReview(i.source) }.forEach { (room, item) ->
            val text = item.statement(room)
            SelectionContainer { Text(text) }
            TextButton(onClick = { copy(text) }) { Text("Copiar esta ressalva") }
            HorizontalDivider()
        }
        if (i.disputes == 0) Hint("Marque “Diverge do laudo” no item que precisa de correção.")
        else Action("Gerar PDF só de ressalvas", true) { vm.issue(i, true) }
        Action("Gerar PDF completo", i.disputes == 0) { vm.issue(i, false) }
        Section("Histórico de documentos")
        Hint("Abra a versão para revisar. O compartilhamento não confirma envio ou recebimento. Registre o protocolo depois.")
        i.editions.forEach { version ->
            key(version.file.name) {
                HorizontalDivider()
                Section(if (version.onlyDisputes) "Ressalvas" else "Vistoria completa")
                Text(displayTime(version.file.created))
                Text("Versão " + version.file.name.take(8))
                SelectionContainer { Hint("SHA-256\n" + version.file.sha) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { vm.present(i, version.file) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Abrir PDF")
                    }
                    OutlinedButton(onClick = {
                        savingName = version.file.name
                        savePdf.launch("vistoria-" + version.file.name)
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Salvar PDF") }
                }
                TextButton(onClick = { previewFor = if (previewFor == version.file.name) "" else version.file.name }) {
                    Text(if (previewFor == version.file.name) "Ocultar mensagem" else "Revisar mensagem e enviar")
                }
                if (previewFor == version.file.name) {
                    SelectionContainer { Text(version.message) }
                    Action("Copiar mensagem") { copy(version.message) }
                    Hint("O aplicativo escolhido pode omitir o texto. Confira o conteúdo e o destinatário antes de enviar.")
                    Action("Compartilhar PDF e mensagem", true) { vm.present(i, version.file, version.message) }
                }
                if (version.receipt.isNotBlank()) {
                    Text("Registro informado por você")
                    SelectionContainer { Hint(version.receipt) }
                }
                Action(if (version.receipt.isBlank()) "Registrar protocolo" else "Editar protocolo") {
                    receiptFor = version.file.name
                }
            }
        }
        HorizontalDivider()
        Section("Cópia para guardar")
        Hint("Salve as evidências em local seguro. A cópia inclui dados pessoais e não pode ser restaurada automaticamente no app.")
        Action("Exportar acervo em ZIP") { confirmZip = true }
    }
    i.editions.find { it.file.name == receiptFor }?.let { v ->
        Prompt("Registro desta versão", "Data, canal e protocolo", v.receipt, "Salvar", 600, 3,
            close = { receiptFor = "" }) { text ->
            receiptFor = ""
            vm.save(i.copy(editions = i.editions.map { if (it == v) it.copy(receipt = text) else it }))
        }
    }
    if (confirmZip) Confirm("Salvar todos os arquivos?",
        "O ZIP inclui o laudo recebido, fotos originais, todas as versões, os protocolos e os hashes. O arquivo não é criptografado. Evite pastas compartilhadas.",
        "Escolher destino", { confirmZip = false }) {
        confirmZip = false
        saveZip.launch("acervo-" + i.id.take(8) + ".zip")
    }
}
