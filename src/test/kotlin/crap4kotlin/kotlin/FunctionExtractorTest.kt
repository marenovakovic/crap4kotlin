package crap4kotlin.kotlin

import crap4kotlin.support.SharedParser
import kotlin.test.Test
import kotlin.test.assertEquals

class FunctionExtractorTest {

    private val nesting = """
        package com.example.app

        fun topLevel() = 1

        class Outer {
            fun member() = 2

            class Inner {
                fun nested() = 3

                inner class Deeper {
                    fun deepest() = 4
                }
            }

            companion object {
                fun fromCompanion() = 5
            }

            object Registry {
                fun lookup() = 6
            }
        }

        class Named {
            companion object Factory {
                fun create() = Named()
            }
        }

        object Singleton {
            fun instance() = 7
        }

        interface Shape {
            fun area(): Double
            fun describe() = "shape"
        }

        enum class Mode {
            FAST {
                override fun speed() = 10
            },
            SLOW;

            open fun speed() = 1
        }
    """

    private fun owners(source: String, fileName: String = "Sample.kt"): Map<String, String> =
        SharedParser.functions(source, fileName).associate { it.name to it.className }

    @Test
    fun `classes use JVM binary names`() {
        assertEquals(
            mapOf(
                "topLevel" to "com.example.app.SampleKt",
                "member" to "com.example.app.Outer",
                "nested" to "com.example.app.Outer\$Inner",
                "deepest" to "com.example.app.Outer\$Inner\$Deeper",
                "fromCompanion" to "com.example.app.Outer\$Companion",
                "lookup" to "com.example.app.Outer\$Registry",
                "create" to "com.example.app.Named\$Factory",
                "instance" to "com.example.app.Singleton",
                "describe" to "com.example.app.Shape",
            ),
            owners(nesting).filterKeys { it != "speed" },
        )
    }

    @Test
    fun `enum entry bodies are nested classes of the enum`() {
        val speeds = SharedParser.functions(nesting).filter { it.name == "speed" }.map { it.className }
        assertEquals(listOf("com.example.app.Mode\$FAST", "com.example.app.Mode"), speeds)
    }

    @Test
    fun `functions without a body are not reported`() {
        val names = SharedParser.functions(nesting).map { it.name }
        assertEquals(false, "area" in names)
        assertEquals(1, SharedParser.functions("abstract class A { abstract fun f(): Int\n fun g() = 1 }").size)
        assertEquals(0, SharedParser.functions("expect fun platform(): String").size)
    }

    @Test
    fun `top level functions use the file facade name`() {
        assertEquals("com.example.StringUtilsKt", owners("package com.example\nfun f() = 1", "stringUtils.kt")["f"])
        assertEquals("ToolKt", owners("fun f() = 1", "Tool.kt")["f"])
    }

    @Test
    fun `file JvmName renames the facade`() {
        val source = """
            @file:JvmName("Pricing")
            package com.example

            fun f() = 1
        """
        assertEquals("com.example.Pricing", owners(source)["f"])
    }

    @Test
    fun `multifile class parts report the facade`() {
        val source = """
            @file:JvmName("Collections")
            @file:JvmMultifileClass
            package com.example

            fun f() = 1
        """
        assertEquals("com.example.Collections", owners(source)["f"])
    }

    @Test
    fun `lines start at the fun keyword and end at the closing brace`() {
        val source = """
            package com.example

            /**
             * Documented.
             */
            @Suppress("unused")
            @Deprecated(
                "old"
            )
            fun documented(x: Int): Int {
                return x
            }

            fun expression(x: Int) =
                x + 1

            @JvmStatic fun sameLine() = 1
        """
        val functions = SharedParser.functions(source).associateBy { it.name }
        assertEquals(10 to 12, functions.getValue("documented").let { it.startLine to it.endLine })
        assertEquals(14 to 15, functions.getValue("expression").let { it.startLine to it.endLine })
        assertEquals(17 to 17, functions.getValue("sameLine").let { it.startLine to it.endLine })
    }

    @Test
    fun `property accessors with bodies are reported`() {
        val source = """
            package com.example

            class Box(private val items: List<Int>) {
                val empty: Boolean
                    get() = items.isEmpty()

                var label: String = ""
                    @Synchronized
                    set(value) {
                        field = if (value.isBlank()) "none" else value
                    }

                val plain = 3
                val defaulted: Int get
            }

            val Int.isEven: Boolean get() = this % 2 == 0
        """
        val accessors = SharedParser.functions(source).map { Triple(it.name, it.className, it.startLine to it.endLine) }
        assertEquals(
            listOf(
                Triple("<get-empty>", "com.example.Box", 5 to 5),
                Triple("<set-label>", "com.example.Box", 9 to 11),
                Triple("<get-isEven>", "com.example.SampleKt", 17 to 17),
            ),
            accessors,
        )
    }

    @Test
    fun `local functions, lambdas, and anonymous object members are not reported separately`() {
        val source = """
            fun outer(): Int {
                fun local() = 1
                val anon = object { fun inside() = 2 }
                val lambda = { x: Int -> x + 1 }
                return local() + anon.inside() + lambda(1)
            }
        """
        assertEquals(listOf("outer"), SharedParser.functions(source).map { it.name })
    }

    @Test
    fun `property initializers and init blocks are not functions`() {
        val source = """
            class A {
                val handler: () -> Unit = { println() }
                init { println() }
                constructor(x: Int) { println(x) }
            }
        """
        assertEquals(emptyList(), SharedParser.functions(source))
    }

    @Test
    fun `parser reports the package and keeps the file name`() {
        val parsed = SharedParser.parse("package a.b.c\nclass X", "X.kt")
        assertEquals("a.b.c", parsed.packageName)
        assertEquals("X.kt", parsed.fileName)
        assertEquals("", SharedParser.parse("class X").packageName)
    }

    @Test
    fun `windows line endings keep line numbers`() {
        val functions = SharedParser.functions("package a\r\n\r\nfun f(): Int {\r\n    return 1\r\n}\r\n")
        assertEquals(3 to 5, functions.single().let { it.startLine to it.endLine })
    }

    @Test
    fun `syntax errors do not stop extraction of valid functions`() {
        val functions = SharedParser.functions("fun ok() = 1\nfun broken( {\n")
        assertEquals("ok", functions.first().name)
    }
}
