package br.com.conferirimovel

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InspectionTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val root = File(context.noBackupFilesDir, "test-" + freshId())
    private val archive = Archive(root)
    private lateinit var inspection: Inspection

    @Before fun prepare() {
        inspection = Inspection(property = "Imóvel fictício", rooms = listOf(Room(name = "Cozinha")))
        archive.save(inspection)
    }

    @After fun cleanup() { root.deleteRecursively() }

    @Test fun blankIsNotGood() {
        val room = inspection.rooms.single()
        assertEquals(6, room.items.size)
        assertTrue(room.items.all { it.condition == Condition.PENDING })
        assertEquals(0, inspection.checked)
        assertTrue(inspection.selected(true).isEmpty())
        assertEquals(6, inspection.selected(false).size)
    }

    @Test fun saveRestartAndDelete() {
        val item = inspection.rooms.first().items.first()
        val edited = inspection.replace(item.copy(note = "Fissura", dispute = true, condition = Condition.DAMAGED))
        archive.save(edited)
        assertEquals(edited, Archive(root).load().first.single())
        assertEquals("Fissura", edited.selected(true).single().second.note)
        assertEquals(1, edited.checked)
        archive.delete(edited)
        assertTrue(archive.load().first.isEmpty())
    }

    @Test fun malformedSourceNeverReplacesOriginal() {
        val ref = archive.importPdf(inspection, "%PDF-1.6\n".byteInputStream())
        archive.save(inspection.copy(source = ref))
        assertThrows(IllegalArgumentException::class.java) {
            archive.importPdf(inspection, "texto".byteInputStream())
        }
        assertEquals(ref, archive.load().first.single().source)
        assertTrue(archive.verified(inspection, ref).isFile)
    }

    @Test fun corruptedOriginalBlocksExport() {
        val file = archive.newPhoto(inspection)
        file.writeText("antes")
        val artifact = archive.photo(file)
        file.writeText("depois")
        assertThrows(IOException::class.java) { archive.verified(inspection, artifact) }
    }

    @Test fun reportSurvivesEditsAndSharesOnlyDisputedItems() {
        val room = inspection.rooms.single()
        val first = room.items[0]
        val picture = archive.newPhoto(inspection)
        val bitmap = Bitmap.createBitmap(40, 80, Bitmap.Config.ARGB_8888)
        picture.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        val evidence = archive.photo(picture)
        val withIssue = inspection.replace(first.copy(condition = Condition.DAMAGED, dispute = true,
            note = "Marca junto à janela. ".repeat(60), photos = listOf(evidence)))
        val updated = withIssue.replace(room.items[1].copy(note = "Informação fora da contestação"))
        val issued = archive.issue(updated, true)
        val edition = issued.editions.single()
        assertFalse(edition.message.contains("Informação fora"))
        val pdf = archive.verified(issued, edition.file)
        val before = pdf.readBytes()
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer -> assertTrue(renderer.pageCount >= 2) }
        }
        archive.save(issued.copy(property = "Nova identificação"))
        assertArrayEquals(before, archive.verified(issued, edition.file).readBytes())
        val zip = File(root, "teste.zip")
        zip.outputStream().use { archive.zip(issued, it) }
        ZipFile(zip).use { z ->
            assertNotNull(z.getEntry("SHA256SUMS.txt"))
            assertNotNull(z.getEntry("originais/" + evidence.name))
            assertNotNull(z.getEntry("vistoria.pdf"))
            val sums = z.getInputStream(z.getEntry("SHA256SUMS.txt")).bufferedReader().use { it.readLines() }
            assertEquals(z.size() - 1, sums.size)
            sums.forEach { row ->
                val (expected, path) = row.split("  ", limit = 2)
                val actual = z.getInputStream(z.getEntry(path)).use { ReportRules.sha256(it) }
                assertEquals(expected, actual)
            }
        }
    }

    @Test fun emptyNoteIsNotAClaim() {
        val item = inspection.rooms.single().items.first().copy(dispute = true, condition = Condition.WORN)
        assertThrows(IllegalArgumentException::class.java) { archive.save(inspection.replace(item)) }
    }

    @Test fun uninspectedItemsAreShownButNotClaimed() {
        assertEquals(0, inspection.disputes)
        assertThrows(IllegalArgumentException::class.java) { archive.issue(inspection, true) }
        val updated = archive.issue(inspection, false)
        assertEquals("", updated.editions.first().receipt)
        assertFalse(updated.editions.first().message.contains("ressalvas"))
    }

    @Test fun invalidMetadataIsNeverOverwrittenDuringRead() {
        val data = File(File(root, inspection.id), "dados.json")
        data.writeText("inválido")
        assertEquals(1, archive.load().second)
        assertEquals("inválido", data.readText())
    }


    @Test fun alteredEditionStopsArchiveBeforeWriting() {
        val issued = archive.issue(inspection, false)
        archive.path(issued, issued.editions.first().file).writeText("alterado")
        val bytes = java.io.ByteArrayOutputStream()
        assertThrows(IOException::class.java) { archive.zip(issued, bytes) }
        assertEquals(0, bytes.size())
    }


    @Test fun newSourceNeedsAReview() {
        val first = inspection.rooms.first().items.first()
        val old = Evidence(freshId() + ".pdf", now(), "a".repeat(64))
        val other = Evidence(freshId() + ".pdf", now(), "b".repeat(64))
        val withNote = inspection.copy(source = old).replace(
            first.copy(declared = "Bom", page = "2", sourceHash = old.sha))
        assertEquals(0, withNote.toRecheck)
        assertEquals(1, withNote.copy(source = other).toRecheck)
        assertEquals(1, withNote.copy(source = null).toRecheck)
        assertThrows(IllegalArgumentException::class.java) {
            archive.issue(withNote.copy(source = other), false)
        }
    }

    @Test fun failedWritePreservesPreviousData() {
        val folder = File(root, inspection.id)
        val blocker = File(folder, "dados.part")
        assertTrue(blocker.mkdir())
        File(blocker, "marker").writeText("previne substituição")
        assertThrows(IOException::class.java) { archive.save(inspection.copy(property = "Falha")) }
        assertEquals(inspection, archive.load().first.single())
    }


    @Test fun writeFailureNeverProducesAValidEdition() {
        val full = object : java.io.OutputStream() {
            override fun write(b: Int) { throw IOException("sem espaço") }
            override fun write(b: ByteArray, off: Int, len: Int) { throw IOException("sem espaço") }
        }
        assertThrows(IOException::class.java) { Reports.write(archive, inspection, false, now(), full) }
        assertTrue(archive.load().first.single().editions.isEmpty())
    }


    @Test fun recreateRouteFromSavedState() = InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val handle = androidx.lifecycle.SavedStateHandle()
        val app = context.applicationContext as android.app.Application
        val vm = InspectionViewModel(app, handle)
        val room = inspection.rooms.single()
        vm.go("item", inspection.id, room.id, room.items.first().id)
        val recreated = InspectionViewModel(app, handle)
        assertEquals(vm.route.value, recreated.route.value)
        assertEquals("item", recreated.route.value[0])
    }

    @Test fun exifRotationIsApplied() {
        val pic = archive.newPhoto(inspection)
        val bitmap = Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888)
        pic.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bitmap.recycle()
        val exif = androidx.exifinterface.media.ExifInterface(pic)
        exif.setAttribute("Orientation", "6")
        exif.saveAttributes()
        val image = preview(pic, 160)
        assertEquals(40, image.width)
        assertEquals(80, image.height)
        image.recycle()
    }

    @Test fun originalPhotosSurviveReloadAndExportInTwoRooms() {
        val rooms = listOf("Quarto 1", "Quarto 2").map { Room(name = it) }
        var current = inspection.copy(rooms = rooms)
        val originals = mutableMapOf<String, ByteArray>()
        for ((index, room) in rooms.withIndex()) {
            val photos = (1..6).map { step ->
                val file = archive.newPhoto(current)
                val side = 48 + step
                val bmp = Bitmap.createBitmap(if (index == 0) side else 80,
                    if (index == 0) 80 else side, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.rgb(step * 30, 80, index * 120))
                file.outputStream().use { assertTrue(bmp.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
                bmp.recycle()
                originals[file.name] = file.readBytes()
                archive.photo(file)
            }
            current = current.replace(room.items.first().copy(condition = Condition.WORN,
                note = "Marca próxima à janela.", photos = photos))
        }
        archive.save(current)
        val fresh = Archive(root)
        val loaded = fresh.load().first.single()
        assertEquals(current, loaded)
        val zip = File(root, "duas-salas.zip")
        zip.outputStream().use { fresh.zip(loaded, it) }
        ZipFile(zip).use { z ->
            assertEquals(12, originals.size)
            for ((name, bytes) in originals) {
                val entry = requireNotNull(z.getEntry("originais/$name"))
                assertArrayEquals(bytes, z.getInputStream(entry).use { it.readBytes() })
            }
            val report = File(root, "com-fotos.pdf")
            z.getInputStream(z.getEntry("vistoria.pdf")).use { src ->
                report.outputStream().use { dest -> src.copyTo(dest) }
            }
            ParcelFileDescriptor.open(report, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { pdf ->
                    assertTrue(pdf.pageCount > 1)
                    for (page in 0 until pdf.pageCount) {
                        pdf.openPage(page).use { assertTrue(it.width > 0 && it.height > 0) }
                    }
                }
            }
        }
    }

    @Test fun oversizePdfKeepsPreviousReferenceAndLeavesNoPartialFile() {
        val ref = archive.importPdf(inspection, "%PDF-1.6\n".byteInputStream())
        val saved = archive.save(inspection.copy(source = ref))
        val folder = File(root, inspection.id)
        val before = folder.list()!!.toSet()
        val tooLarge = object : java.io.InputStream() {
            var remaining = 25 * 1024 * 1024 + 1
            override fun read(): Int = if (remaining-- > 0) 0 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0) return -1
                val count = minOf(remaining, len)
                b.fill(0, off, off + count)
                if (remaining == 25 * 1024 * 1024 + 1) "%PDF-".toByteArray().copyInto(b, off)
                remaining -= count
                return count
            }
        }
        val failure = assertThrows(IllegalArgumentException::class.java) {
            archive.importPdf(saved, tooLarge)
        }
        assertTrue(failure.message.orEmpty().contains("25 MiB"))
        assertEquals(before, folder.list()!!.toSet())
        assertEquals(saved, Archive(root).load().first.single())
        assertTrue(archive.verified(saved, ref).isFile)
    }

    @Test fun removedPhotoBlocksZipWithoutPartialOutput() {
        val file = archive.newPhoto(inspection)
        file.writeText("original sintético")
        val ref = archive.photo(file)
        val saved = archive.save(inspection.replace(inspection.items.first().copy(photos = listOf(ref))))
        assertTrue(file.delete())
        val bytes = java.io.ByteArrayOutputStream()
        assertThrows(IOException::class.java) { archive.zip(saved, bytes) }
        assertEquals(0, bytes.size())
        assertEquals(saved, Archive(root).load().first.single())
        assertFalse(File(root, saved.id).list()!!.any { it.endsWith(".part") })
    }
}
