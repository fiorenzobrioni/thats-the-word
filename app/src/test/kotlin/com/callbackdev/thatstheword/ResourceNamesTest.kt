package com.callbackdev.thatstheword

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * A resource's name is one module's (PLANNING.md §12). The app merges every module's resources into
 * one, and of two that share a name it keeps one alone, for both, without a word: a module's own tests
 * read its own and pass. It happened: the notebook's «Add to the notebook» was the end card's
 * «Add %1\$s to the notebook» in the app, its place never filled.
 */
class ResourceNamesTest {
    private val root = File("..").canonicalFile

    @Test
    fun `no name is two modules'`() {
        val holders = mutableMapOf<Pair<String, String>, MutableSet<String>>()
        root.walkTopDown()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.extension == "xml" && VALUES in it.invariantSeparatorsPath }
            .forEach { file ->
                val module = file.relativeTo(root).invariantSeparatorsPath.substringBefore("/src/")
                val entries = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
                for (i in 0 until entries.childNodes.length) {
                    val entry = entries.childNodes.item(i) as? Element ?: continue
                    holders.getOrPut(entry.tagName to entry.getAttribute("name")) { mutableSetOf() } += module
                }
            }
        assertThat(holders).isNotEmpty()
        for ((name, modules) in holders) {
            assertWithMessage("${name.first} «${name.second}»").that(modules).hasSize(1)
        }
    }

    private companion object {
        const val VALUES = "/src/main/res/values"
    }
}
