package br.com.conferirimovel

import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Acesso serializado pelo ViewModel. Os nomes nunca vêm do provedor de documentos. */
class Archive(private val root: File) {
    private val codec = Json { encodeDefaults = true }
    private fun dir(i: Inspection): File {
        require(UUID.fromString(i.id).toString() == i.id)
        return File(root, i.id)
    }
    private fun manifest(folder: File) = File(folder, "dados.json")

    fun load(): Pair<List<Inspection>, Int> {
        var failures = 0
        val found = root.listFiles().orEmpty().filter { it.isDirectory }.mapNotNull { folder ->
            if (!manifest(folder).exists()) {
                return@mapNotNull null
            }
            try {
                folder.listFiles().orEmpty().filter { it.extension == "part" }.forEach { it.delete() }
                val data = codec.decodeFromString<Inspection>(manifest(folder).readText())
                data.validate()
                require(folder.name == data.id)
                data
            } catch (_: Exception) {
                failures++
                null
            }
        }.sortedByDescending { it.created }
        return found to failures
    }

    fun save(i: Inspection): Inspection {
        i.validate()
        val folder = dir(i)
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Sem espaço para criar a vistoria.")
        val target = manifest(folder)
        val bytes = codec.encodeToString(i).encodeToByteArray()
        val staged = File(folder, "dados.part")
        try {
            staged.outputStream().use { stream ->
                stream.write(bytes)
                stream.fd.sync()
            }
            Files.move(staged.toPath(), target.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            staged.delete()
        }
        return i
    }

    fun delete(i: Inspection) {
        if (!dir(i).deleteRecursively()) throw IOException("Não foi possível apagar todos os arquivos.")
    }

    fun path(i: Inspection, ref: Evidence): File {
        require(ref.name.matches(Regex("[a-f0-9-]{36}[.](jpg|pdf)"))) { "Referência de arquivo inválida." }
        return File(dir(i), ref.name)
    }

    private fun digest(f: File): String = f.inputStream().use { ReportRules.sha256(it) }

    fun verified(i: Inspection, e: Evidence): File {
        val f = path(i, e)
        if (!f.isFile || digest(f) != e.sha) {
            throw IOException("Anexo ausente ou alterado — " + e.name + ". Confira os originais.")
        }
        return f
    }

    fun newPhoto(i: Inspection) = File(dir(i), freshId() + ".jpg")

    fun photo(f: File): Evidence {
        if (f.length() <= 0L) throw IOException("A captura ficou vazia. Fotografe novamente.")
        return Evidence(f.name, now(), digest(f))
    }

    fun importPdf(i: Inspection, input: InputStream): Evidence {
        val f = File(dir(i), freshId() + ".pdf")
        try {
            f.outputStream().use { output ->
                val buf = ByteArray(32768)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n == -1) break
                    total += n
                    require(total <= 25L * 1024 * 1024) { "O limite do laudo é 25 MiB." }
                    output.write(buf, 0, n)
                }
            }
            val head = ByteArray(5)
            f.inputStream().use {
                require(it.read(head) == 5 && head.decodeToString() == "%PDF-") {
                    "O arquivo não parece ser um PDF. Confira o documento."
                }
            }
            // A cópia é opaca. Não interpretamos PDF externo no processo do aplicativo.
            return Evidence(f.name, now(), digest(f))
        } catch (e: Exception) {
            f.delete()
            throw e
        }
    }

    fun issue(i: Inspection, only: Boolean): Inspection {
        require(i.selected(only).isNotEmpty()) { "Nenhum item para este relatório." }
        i.validate()
        val output = File(dir(i), freshId() + ".pdf")
        val date = now()
        var committed = false
        try {
            output.outputStream().use { Reports.write(this, i, only, date, it); it.fd.sync() }
            val edition = Edition(Evidence(output.name, date, digest(output)), only, i.message(only))
            val result = save(i.copy(editions = listOf(edition) + i.editions))
            committed = true
            return result
        } finally {
            if (!committed) output.delete()
        }
    }

    /** Pacote do estado atual, não um backup restaurável. Inclui os originais escolhidos pelo usuário. */
    fun zip(i: Inspection, out: OutputStream) {
        val completed = readyZip(i)
        try {
            completed.inputStream().use { it.copyTo(out) }
        } finally {
            completed.delete()
        }
    }

    fun readyZip(i: Inspection): File {
        val completed = File(dir(i), freshId() + ".part")
        try {
            completed.outputStream().use { buildZip(i, it) }
            return completed
        } catch (ex: Exception) {
            completed.delete()
            throw ex
        }
    }

    private fun buildZip(i: Inspection, out: OutputStream) {
        i.validate()
        require(i.items.isNotEmpty()) { "Inclua pelo menos um cômodo." }
        val tmp = File(dir(i), freshId() + ".part")
        try {
            tmp.outputStream().use { Reports.write(this, i, false, now(), it) }
            ZipOutputStream(out.buffered()).use { z ->
                val hashes = StringBuilder()
                fun add(file: File, name: String, hash: String) {
                    z.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(z) }
                    z.closeEntry()
                    hashes.append(hash).append("  ").append(name).append('\n')
                }
                add(tmp, "vistoria.pdf", digest(tmp))
                i.source?.let { add(verified(i, it), "laudo-recebido.pdf", it.sha) }
                i.items.flatMap { it.photos }.forEach {
                    add(verified(i, it), "originais/" + it.name, it.sha)
                }
                i.editions.forEach { ed ->
                    add(verified(i, ed.file), "versoes/" + ed.file.name, ed.file.sha)
                }
                z.putNextEntry(ZipEntry("historico.txt"))
                val history = i.editions.joinToString("\n\n") { ed ->
                    ed.file.name + "\n" + displayTime(ed.file.created) + "\n" + ed.receipt
                }.encodeToByteArray()
                z.write(history)
                z.closeEntry()
                hashes.append(ReportRules.sha256(history.inputStream())).append("  historico.txt\n")
                z.putNextEntry(ZipEntry("SHA256SUMS.txt"))
                z.write(hashes.toString().encodeToByteArray())
                z.closeEntry()
            }
        } finally {
            tmp.delete()
        }
    }
}
