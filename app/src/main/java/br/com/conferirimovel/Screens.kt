package br.com.conferirimovel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Home(vm: InspectionViewModel, create: () -> Unit, onOpen: (Inspection) -> Unit) {
    Page("Conferir imóvel") {
        Title("Vistorias de entrada")
        if (vm.warning.isNotEmpty()) Text(vm.warning, color = MaterialTheme.colorScheme.error)
        if (vm.entries.isEmpty() && !vm.busy) {
            Hint("Comece pelo imóvel. Confira cada cômodo e fotografe o que encontrar, mesmo sem internet.")
        }
        Action("Nova vistoria", true, create)
        vm.entries.forEach { i ->
            Entry(i.property, progress(i) + " · " + ReportRules.deadline(i.date, vm.today)) { onOpen(i) }
        }
        Section("Seus dados ficam neste aparelho")
        Hint("Salve uma cópia antes de trocar de celular, desinstalar ou limpar os dados. Não há sincronização.")
        Hint("Use a câmera com cuidado. Evite rostos e documentos pessoais. Só você escolhe o que enviar.")
    }
}

fun progress(i: Inspection) = i.checked.toString() + " de " + i.items.size + " conferidos"

@Composable
fun Settings(initial: Inspection?, back: () -> Unit, save: (Inspection) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.property.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(initial?.date.orEmpty()) }
    var channel by rememberSaveable { mutableStateOf(initial?.channel.orEmpty()) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val valid = ReportRules.validDate(date.trim())
    val go = guardedBack(name != initial?.property.orEmpty() || date != initial?.date.orEmpty() ||
        channel != initial?.channel.orEmpty(), back)
    Page(if (initial == null) "Nova vistoria" else "Dados do imóvel", go) {
        Title("Qual é o imóvel?")
        Hint("Use um apelido ou o endereço que deve aparecer no relatório.")
        Field("Identificação do imóvel", name, 160,
            error = if (attempted && name.isBlank()) "Identifique o imóvel." else null) { name = it }
        Section("Contestação")
        Hint("Confira o prazo no contrato ou portal. Se ainda não souber, deixe em branco. O app não envia alertas.")
        Field("Prazo (DD/MM/AAAA)", date, Int.MAX_VALUE,
            error = if (attempted && !valid) "Use uma data válida, como 15/01/2027." else null) { date = it }
        Field("Canal de envio (opcional)", channel) { channel = it }
        Action(if (initial == null) "Criar vistoria" else "Salvar dados", true) {
            attempted = true
            if (name.isNotBlank() && valid) {
                save((initial ?: Inspection(property = name.trim())).copy(
                    property = name.trim(), date = date.trim(), channel = channel.trim()))
            }
        }
    }
}

@Composable
fun Overview(i: Inspection, vm: InspectionViewModel, back: () -> Unit, settings: () -> Unit,
             onOpen: (Room) -> Unit, reports: () -> Unit, deleted: () -> Unit) {
    var prompt by rememberSaveable { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.attach(i, uri)
    }
    Page("Vistoria de entrada", back) {
        Title(i.property)
        if (i.rooms.isNotEmpty()) {
            LinearProgressIndicator(progress = { i.checked.toFloat() / i.items.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(7.dp))
            Text(progress(i) + " · Ressalvas — " + i.disputes)
        }
        if (i.toRecheck > 0) Text("O anexo mudou. Revise " + i.toRecheck + " item(ns) antes de emitir um PDF.",
            color = MaterialTheme.colorScheme.error)
        val due = ReportRules.deadline(i.date, vm.today)
        Text(if (i.date.isBlank()) due else due + " · " + i.date,
            color = if (due == "Prazo vencido") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        if (i.channel.isNotBlank()) Hint("Canal — " + i.channel)
        TextButton(onClick = settings) { Text("Editar dados e prazo") }
        Section("Cômodos")
        if (i.rooms.isEmpty()) Hint("Inclua um cômodo para começar. Exemplo — Cozinha ou Quarto da frente.")
        i.rooms.forEach { room ->
            val count = room.items.count { it.condition != Condition.PENDING }
            val check = if (room.items.any { it.needsReview(i.source) }) " · Revisar anexo" else ""
            Entry(room.name, "$count de " + room.items.size + " conferidos" + check) { onOpen(room) }
        }
        Action("Adicionar cômodo", i.rooms.isEmpty()) { prompt = "room" }
        if (i.rooms.isNotEmpty()) Action("Revisar e gerar PDF", true, reports)
        Section("Laudo da imobiliária")
        val source = i.source
        if (source == null) {
            Hint("Opcional. Guarde uma cópia do PDF e transcreva os trechos durante a vistoria. Limite de 25 MiB.")
            Action("Anexar laudo") { pick.launch(arrayOf("application/pdf")) }
        } else {
            Hint("Anexado em " + displayTime(source.created) + ". Abra apenas documentos de fonte confiável.")
            Action("Abrir no leitor de PDF") { vm.present(i, source) }
            TextButton(onClick = { prompt = "remove" }) { Text("Remover anexo") }
        }
        Hint("Se houver problema que exija reparo, avise o responsável pelo canal de manutenção sem esperar a conclusão da vistoria.")
        TextButton(onClick = { prompt = "delete" }) {
            Text("Apagar vistoria", color = MaterialTheme.colorScheme.error)
        }
    }
    when (prompt) {
        "room" -> Prompt("Novo cômodo", "Nome do cômodo", close = { prompt = "" }) {
            prompt = ""
            if (i.rooms.any { r -> r.name.equals(it, true) }) vm.notice = "Use um nome diferente para cada cômodo."
            else vm.save(i.copy(rooms = i.rooms + Room(name = it)))
        }
        "remove" -> Confirm("Remover o laudo recebido?", "A cópia privada será apagada. Os PDFs já gerados permanecem.",
            "Remover", { prompt = "" }) { prompt = ""; i.source?.let { vm.remove(i, null, it) } }
        "delete" -> Confirm("Apagar a vistoria?", "O registro, fotos, anexos e versões do PDF serão apagados deste app. As cópias já exportadas permanecem.",
            "Apagar", { prompt = "" }) { prompt = ""; vm.delete(i, deleted) }
    }
}

@Composable
fun RoomView(i: Inspection, room: Room, vm: InspectionViewModel, back: () -> Unit, onOpen: (Item) -> Unit) {
    var add by rememberSaveable { mutableStateOf(false) }
    Page("Conferir cômodo", back) {
        Title(room.name)
        room.items.forEach { item ->
            val details = listOfNotNull(item.condition.label,
                if (item.needsReview(i.source)) "Revisar anexo" else null,
                if (item.dispute) "Ressalva" else null,
                if (item.photos.isNotEmpty()) "Fotos — " + item.photos.size else null)
            Entry(item.name, details.joinToString(" · ")) { onOpen(item) }
        }
        Action("Adicionar item") { add = true }
        Action("Voltar aos cômodos", true, back)
    }
    if (add) Prompt("Novo item", "Nome do item", close = { add = false }) { name ->
        add = false
        if (room.items.any { it.name.equals(name, true) }) vm.notice = "Esse item já existe no cômodo."
        else vm.save(i.copy(rooms = i.rooms.map {
            if (it.id == room.id) it.copy(items = it.items + Item(name = name)) else it
        }))
    }
}
