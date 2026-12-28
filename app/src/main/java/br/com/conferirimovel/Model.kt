package br.com.conferirimovel

import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.serialization.Serializable

fun freshId(): String = UUID.randomUUID().toString()
fun now(): String = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
fun displayTime(iso: String): String = OffsetDateTime.parse(iso)
    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss XXX"))

@Serializable
enum class Condition(val label: String) {
    PENDING("Não conferido"), GOOD("Bom"), WORN("Desgaste"), DAMAGED("Avaria"), NA("Não se aplica")
}

@Serializable
data class Evidence(val name: String, val created: String, val sha: String)

@Serializable
data class Edition(
    val file: Evidence,
    val onlyDisputes: Boolean,
    val message: String,
    val receipt: String = ""
)

@Serializable
data class Item(
    val id: String = freshId(),
    val name: String,
    val condition: Condition = Condition.PENDING,
    val page: String = "",
    val declared: String = "",
    val sourceHash: String? = null,
    val note: String = "",
    val dispute: Boolean = false,
    val photos: List<Evidence> = emptyList()
) {
    fun needsReview(source: Evidence?): Boolean =
        (declared.isNotBlank() || page.isNotBlank() || dispute) && sourceHash != source?.sha

    fun statement(room: String): String = ReportRules.statement(room, name, page, declared, note)
}

private val basics = listOf("Paredes", "Pisos", "Tomadas", "Janelas", "Louças", "Eletrodomésticos")

@Serializable
data class Room(
    val id: String = freshId(),
    val name: String,
    val items: List<Item> = basics.map { Item(name = it) }
)

@Serializable
data class Inspection(
    val version: Int = 1,
    val id: String = freshId(),
    val property: String,
    val date: String = "",
    val channel: String = "",
    val created: String = now(),
    val source: Evidence? = null,
    val rooms: List<Room> = emptyList(),
    val editions: List<Edition> = emptyList()
) {
    val items get() = rooms.flatMap { it.items }
    val checked get() = items.count { it.condition != Condition.PENDING }
    val toRecheck get() = items.count { it.needsReview(source) }
    val disputes get() = items.count { it.dispute }

    fun selected(onlyDisputes: Boolean) = rooms.flatMap { room ->
        room.items.filter { ReportRules.include(onlyDisputes, it.dispute) }.map { room.name to it }
    }

    fun replace(item: Item): Inspection {
        require(items.any { it.id == item.id }) { "Item não encontrado." }
        return copy(rooms = rooms.map { room ->
            room.copy(items = room.items.map { if (it.id == item.id) item else it })
        })
    }

    fun validate() {
        require(version == 1 && UUID.fromString(id).toString() == id) { "Versão incompatível." }
        require(property.isNotBlank() && ReportRules.validDate(date)) { "Confira o imóvel e a data." }
        require(items.all { ReportRules.acceptable(it.dispute, it.note) }) {
            "Descreva o que diverge do laudo."
        }
        require(items.all { !it.dispute || it.condition != Condition.PENDING }) {
            "Escolha o estado do item antes de registrar a ressalva."
        }
    }

    fun message(only: Boolean): String = buildString {
        append("Olá! Encaminho ")
        append(if (only) "as ressalvas à vistoria de entrada" else "o registro de entrada")
        append(" do imóvel ").append(property).append(".")
        if (disputes > 0) {
            append("\n\n")
            append(selected(true).joinToString("\n\n") { (room, item) -> item.statement(room) })
            append("\n\nSolicito a inclusão das ressalvas no registro de entrada.")
        }
        append("\nPor favor, confirme o recebimento.")
    }
}
