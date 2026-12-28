package br.com.conferirimovel

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InspectionViewModel(private val app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    val route = state.getStateFlow("route", arrayListOf("home", "", "", ""))
    fun go(screen: String, id: String = "", room: String = "", item: String = "") {
        state["route"] = arrayListOf(screen, id, room, item)
    }

    val archive = Archive(File(app.noBackupFilesDir, "vistorias"))
    private val shareFolder = File(app.cacheDir, "compartilhar")
    var entries by mutableStateOf<List<Inspection>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var capturing by mutableStateOf(false)
        private set
    var today by mutableStateOf(LocalDate.now())
        private set
    var warning by mutableStateOf("")
        private set
    var notice by mutableStateOf<String?>(null)
    var pendingShare by mutableStateOf<Intent?>(null)

    private fun cleanShares(matches: (File) -> Boolean): Boolean {
        var success = true
        shareFolder.listFiles().orEmpty().filter(matches).forEach { file ->
            runCatching {
                val uri = FileProvider.getUriForFile(app, app.packageName + ".share", file)
                app.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (!file.delete() && file.exists()) success = false
        }
        return success
    }

    init {
        runTask({
            val expiry = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            cleanShares { it.lastModified() < expiry }
            archive.load()
        }) { (data, failures) ->
            entries = data
            if (failures > 0) warning = "Não foi possível ler $failures registro(s). Mantivemos os arquivos."
        }
    }

    fun refreshDay() { today = LocalDate.now() }

    private fun <T> runTask(work: () -> T, done: (T) -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { work() }
                done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (_: OutOfMemoryError) {
                notice = "Memória insuficiente. Feche outros aplicativos e tente de novo."
            } catch (e: Exception) {
                notice = when (e) {
                    is IllegalArgumentException -> e.message ?: "Confira os dados."
                    is SecurityException -> "O acesso foi recusado. Selecione o arquivo novamente."
                    is IOException -> e.message?.takeIf {
                        it.startsWith("Anexo ausente") || it.startsWith("A imagem") || it.startsWith("A captura") || it.startsWith("Cópia incompleta")
                    } ?: "Não foi possível ler ou salvar. Confira o espaço livre e o arquivo."
                    else -> "A operação não foi concluída. Tente novamente."
                }
            } finally {
                busy = false
            }
        }
    }

    private fun updated(i: Inspection) {
        entries = listOf(i) + entries.filterNot { it.id == i.id }
    }

    fun save(i: Inspection, done: () -> Unit = {}) {
        runTask({ archive.save(i) }) { updated(it); done() }
    }

    fun delete(i: Inspection, done: () -> Unit) {
        runTask({
            archive.delete(i)
            cleanShares { it.name.startsWith(i.id) }
        }) { cleaned ->
            entries = entries.filterNot { it.id == i.id }
            if (!cleaned) notice = "Algumas cópias temporárias não puderam ser removidas."
            done()
        }
    }

    fun attach(i: Inspection, uri: Uri) {
        runTask({
            val source = app.contentResolver.openInputStream(uri)?.use { archive.importPdf(i, it) }
                ?: throw IOException()
            try {
                archive.save(i.copy(source = source))
            } catch (e: Exception) {
                archive.path(i, source).delete()
                throw e
            }
        }) { updated(it); notice = "Laudo guardado neste aparelho." }
    }

    fun remove(i: Inspection, item: Item?, ref: Evidence) {
        runTask({
            val next = if (item == null) i.copy(source = null)
                else i.replace(item.copy(photos = item.photos - ref))
            archive.save(next)
            val cleaned = cleanShares { it.name.startsWith(i.id + "-" + ref.name + "-") }
            next to (archive.path(i, ref).delete() && cleaned)
        }) { (next, erased) ->
            updated(next)
            if (!erased) notice = "Referência removida. Não foi possível apagar o arquivo."
        }
    }

    fun beginCapture(i: Inspection): File {
        capturing = true
        return archive.newPhoto(i)
    }

    fun cameraError(message: String) {
        capturing = false
        notice = message
    }

    fun captured(inspectionId: String, itemId: String, file: File) {
        capturing = false
        val i = entries.find { it.id == inspectionId }
        val item = i?.items?.find { it.id == itemId }
        if (i == null || item == null) {
            file.delete()
            notice = "O item da foto não está mais disponível."
            return
        }
        runTask({
            try {
                val photo = archive.photo(file)
                archive.save(i.replace(item.copy(photos = item.photos + photo)))
            } catch (e: Exception) {
                file.delete()
                throw e
            }
        }) { updated(it); notice = "Foto salva. Confirme os dados do item ao terminar." }
    }

    fun issue(i: Inspection, only: Boolean) {
        runTask({ archive.issue(i, only) }) {
            updated(it)
            notice = "PDF guardado no histórico. Revise antes de compartilhar."
        }
    }

    fun export(i: Inspection, artifact: Evidence?, uri: Uri) {
        runTask({
            val verified = if (artifact == null) archive.readyZip(i) else archive.verified(i, artifact)
            try {
                val stream = app.contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
                stream.use { output -> verified.inputStream().use { it.copyTo(output) } }
            } catch (e: IOException) {
                throw IOException("Cópia incompleta. Descarte o arquivo de destino e tente novamente.", e)
            } finally {
                if (artifact == null) verified.delete()
            }
        }) { notice = "Arquivo salvo no destino escolhido." }
    }

    fun present(i: Inspection, ref: Evidence, message: String? = null) {
        runTask({
            val original = archive.verified(i, ref)
            val mime = if (ref.name.endsWith(".jpg")) "image/jpeg" else "application/pdf"
            shareFolder.mkdirs()
            val copy = File(shareFolder, i.id + "-" + ref.name + "-" + freshId() + "." + original.extension)
            original.copyTo(copy)
            val uri = FileProvider.getUriForFile(app, app.packageName + ".share", copy)
            val intent = if (message == null) {
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            } else {
                Intent(Intent.ACTION_SEND).setType(mime)
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, message)
                    .putExtra(Intent.EXTRA_SUBJECT, "Vistoria de entrada")
            }
            intent.clipData = ClipData.newRawUri("Arquivo da vistoria", uri)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Intent.createChooser(intent, if (message == null) "Abrir com" else "Compartilhar com")
        }) { pendingShare = it }
    }
}
