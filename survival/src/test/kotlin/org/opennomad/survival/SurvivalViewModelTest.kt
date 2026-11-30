package org.opennomad.survival

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeChapters(private val list: List<Chapter>) : ChapterSource {
    override fun chapters(): List<Chapter> = list
}

private class BrokenChapters : ChapterSource {
    override fun chapters(): List<Chapter> = throw IllegalStateException("sem assets")
}

@OptIn(ExperimentalCoroutinesApi::class)
class SurvivalViewModelTest {

    private val agua = ChapterParser.fromMarkdown("01-agua", "# 01 — Água\n\n## Purificação\n\nFerva a água por 1 minuto.")
    private val lista = ChapterParser.fromMarkdown("26-checklist", "# 26 — Lista\n\n- [ ] Lanterna\n- [ ] Apito")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun newVm(source: ChapterSource = FakeChapters(listOf(agua, lista))) =
        SurvivalViewModel(source, UnconfinedTestDispatcher())

    @Test fun loadsChapterList() {
        val s = newVm().state.value
        assertFalse(s.isLoading)
        assertEquals(listOf("Água", "Lista"), s.chapters.map { it.title })
        assertEquals("01", s.chapters[0].number)
    }

    @Test fun loadFailureEndsLoadingWithEmptyList() {
        val s = newVm(BrokenChapters()).state.value
        assertFalse(s.isLoading)
        assertTrue(s.chapters.isEmpty())
    }

    @Test fun searchFillsResultsAndBlankClearsThem() {
        val vm = newVm()
        vm.onQueryChange("ferva")
        assertEquals(1, vm.state.value.results.size)
        vm.onQueryChange("")
        assertTrue(vm.state.value.results.isEmpty())
    }

    @Test fun openAndCloseChapter() {
        val vm = newVm()
        vm.openChapter("01-agua")
        assertNotNull(vm.state.value.reader)
        assertEquals("Água", vm.state.value.reader!!.title)
        assertTrue(vm.state.value.reader!!.blocks.isNotEmpty())

        vm.closeChapter()
        assertNull(vm.state.value.reader)
    }

    @Test fun openingUnknownChapterDoesNothing() {
        val vm = newVm()
        vm.openChapter("nao-existe")
        assertNull(vm.state.value.reader)
    }

    @Test fun searchSurvivesOpeningAndClosing() {
        val vm = newVm()
        vm.onQueryChange("ferva")
        vm.openChapter("01-agua")
        vm.closeChapter()
        assertEquals("ferva", vm.state.value.query)
        assertEquals(1, vm.state.value.results.size)
    }

    @Test fun checkboxToggles() {
        val vm = newVm()
        vm.openChapter("26-checklist")
        val checkbox = vm.state.value.reader!!.blocks.filterIsInstance<Block.Checkbox>().first()

        assertFalse(vm.state.value.isChecked(checkbox.id))
        vm.toggleCheck(checkbox.id)
        assertTrue(vm.state.value.isChecked(checkbox.id))
        vm.toggleCheck(checkbox.id)
        assertFalse(vm.state.value.isChecked(checkbox.id))
    }

    @Test fun checksStayWhenReopeningTheChapter() {
        val vm = newVm()
        vm.openChapter("26-checklist")
        val id = vm.state.value.reader!!.blocks.filterIsInstance<Block.Checkbox>().first().id
        vm.toggleCheck(id)
        vm.closeChapter()
        vm.openChapter("26-checklist")
        assertTrue(vm.state.value.isChecked(id))
    }
}
