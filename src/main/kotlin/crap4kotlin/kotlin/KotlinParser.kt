package crap4kotlin.kotlin

import org.jetbrains.kotlin.CoreEnvironmentDeprecation
import org.jetbrains.kotlin.cli.common.environment.setIdeaIoUseFallback
import org.jetbrains.kotlin.cli.extensionsStorage
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.psi.KtPsiFactory

internal class KotlinParser : AutoCloseable {

    private val disposable = Disposer.newDisposable("crap4kotlin")
    private val factory: KtPsiFactory

    init {
        setIdeaIoUseFallback()
        factory = KtPsiFactory(createEnvironment().project, markGenerated = false)
    }

    fun parse(fileName: String, text: String): KotlinSource {
        val file = factory.createFile(fileName, normalizeLineBreaks(text))
        return KotlinSource(file.packageFqName.asString(), fileName, FunctionExtractor.extract(file))
    }

    override fun close() {
        Disposer.dispose(disposable)
    }

    @OptIn(CoreEnvironmentDeprecation::class, CompilerConfiguration.Internals::class, ExperimentalCompilerApi::class)
    private fun createEnvironment(): KotlinCoreEnvironment =
        KotlinCoreEnvironment.createForProduction(
            disposable,
            CompilerConfiguration().apply { extensionsStorage = CompilerPluginRegistrar.ExtensionStorage() },
            EnvironmentConfigFiles.JVM_CONFIG_FILES,
        )

    private fun normalizeLineBreaks(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')
}
