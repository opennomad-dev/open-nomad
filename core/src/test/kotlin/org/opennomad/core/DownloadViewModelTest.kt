package org.opennomad.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

private class FakeStorage(override val modulesDir: File, var free: Long = 1_000_000L) : StorageSource {
    override fun freeBytes() = free
}

/** Escreve [content] no arquivo. Pode falhar ou travar no meio para simular problemas. */
private class FakeDownloader(private val content: ByteArray) : Downloader {
    var failAfter: Int? = null
    var hang = false

    override suspend fun download(url: String, target: File, onProgress: (Long, Long) -> Unit) {
        val start = if (target.exists()) target.length().toInt() else 0
        val limit = failAfter ?: content.size
        target.appendBytes(content.copyOfRange(start, limit))
        onProgress(limit.toLong(), content.size.toLong())
        if (hang) awaitCancellation()
        if (failAfter != null) throw IOException("sem rede")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadViewModelTest {

    @get:Rule val tmp = TemporaryFolder()

    private val content = ByteArray(100) { it.toByte() }
    private val module = ModuleInfo("m1", "Módulo 1", "Teste", "https://exemplo/m1.bin", 100L, "m1.bin")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun newVm(
        downloader: Downloader,
        storage: FakeStorage = FakeStorage(tmp.newFolder("modules")),
        catalog: List<ModuleInfo> = listOf(module)
    ) = DownloadViewModel(catalog, downloader, storage, UnconfinedTestDispatcher(), safetyMarginBytes = 0L)

    private fun DownloadViewModel.ui(id: String = "m1") = state.value.modules.first { it.id == id }

    @Test fun startsNotInstalled() {
        val vm = newVm(FakeDownloader(content))
        assertEquals(DownloadStatus.NOT_INSTALLED, vm.ui().status)
        assertEquals(0f, vm.ui().progress, 0.001f)
    }

    @Test fun downloadInstallsModule() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val vm = newVm(FakeDownloader(content), storage)

        vm.start("m1")

        assertEquals(DownloadStatus.INSTALLED, vm.ui().status)
        assertEquals(1f, vm.ui().progress, 0.001f)
        assertTrue(File(storage.modulesDir, "m1.bin").exists())
        assertFalse(File(storage.modulesDir, "m1.bin.part").exists())
        assertEquals(100L, vm.state.value.usedBytes)
    }

    @Test fun notEnoughSpaceFailsWithoutDownloading() {
        val storage = FakeStorage(tmp.newFolder("modules"), free = 10L)
        val vm = newVm(FakeDownloader(content), storage)

        vm.start("m1")

        assertEquals(DownloadStatus.FAILED, vm.ui().status)
        assertEquals(DownloadError.NOT_ENOUGH_SPACE, vm.ui().error)
        assertFalse(File(storage.modulesDir, "m1.bin.part").exists())
    }

    @Test fun networkFailureKeepsPartialAndCanResume() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val fake = FakeDownloader(content)
        val vm = newVm(fake, storage)

        fake.failAfter = 40
        vm.start("m1")
        assertEquals(DownloadStatus.FAILED, vm.ui().status)
        assertEquals(DownloadError.NETWORK, vm.ui().error)
        assertEquals(40L, File(storage.modulesDir, "m1.bin.part").length())
        assertEquals(40L, vm.ui().downloadedBytes)

        fake.failAfter = null
        vm.start("m1")
        assertEquals(DownloadStatus.INSTALLED, vm.ui().status)
        assertEquals(100L, File(storage.modulesDir, "m1.bin").length())
    }

    @Test fun wrongChecksumIsCorrupted() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val bad = module.copy(sha256 = "0000")
        val vm = newVm(FakeDownloader(content), storage, listOf(bad))

        vm.start("m1")

        assertEquals(DownloadStatus.FAILED, vm.ui().status)
        assertEquals(DownloadError.CORRUPTED, vm.ui().error)
        assertFalse(File(storage.modulesDir, "m1.bin").exists())
        assertFalse(File(storage.modulesDir, "m1.bin.part").exists())
    }

    @Test fun correctChecksumInstalls() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val hello = "hello".toByteArray()
        val m = ModuleInfo(
            "h", "Hello", "Teste", "https://exemplo/h", hello.size.toLong(), "h.bin",
            sha256 = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"
        )
        val vm = newVm(FakeDownloader(hello), storage, listOf(m))

        vm.start("h")

        assertEquals(DownloadStatus.INSTALLED, vm.ui("h").status)
    }

    @Test fun pauseKeepsPartialBytes() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val fake = FakeDownloader(content).apply { failAfter = 30; hang = true }
        val vm = newVm(fake, storage)

        vm.start("m1")
        assertEquals(DownloadStatus.DOWNLOADING, vm.ui().status)

        vm.pause("m1")
        assertEquals(DownloadStatus.NOT_INSTALLED, vm.ui().status)
        assertEquals(30L, vm.ui().downloadedBytes)
        assertEquals(30L, File(storage.modulesDir, "m1.bin.part").length())
    }

    @Test fun deleteRemovesEverything() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        val vm = newVm(FakeDownloader(content), storage)
        vm.start("m1")

        vm.delete("m1")

        assertEquals(DownloadStatus.NOT_INSTALLED, vm.ui().status)
        assertEquals(0L, vm.ui().downloadedBytes)
        assertFalse(File(storage.modulesDir, "m1.bin").exists())
        assertEquals(0L, vm.state.value.usedBytes)
    }

    @Test fun alreadyInstalledOnStartup() {
        val storage = FakeStorage(tmp.newFolder("modules"))
        File(storage.modulesDir, "m1.bin").writeBytes(content)

        val vm = newVm(FakeDownloader(content), storage)

        assertEquals(DownloadStatus.INSTALLED, vm.ui().status)
    }
}
