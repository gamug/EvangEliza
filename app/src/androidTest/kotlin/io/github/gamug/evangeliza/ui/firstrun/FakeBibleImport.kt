package io.github.gamug.evangeliza.ui.firstrun

import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import kotlinx.coroutines.flow.MutableStateFlow

/** Test helper: an import whose state the test sets by hand. */
class FakeBibleImport(initial: FirstRunState) : BibleImport {
    override val state = MutableStateFlow(initial)
    var retries = 0

    override fun start() = Unit

    override fun retry() {
        retries++
    }
}
