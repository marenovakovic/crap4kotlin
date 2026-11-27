package crap4kotlin.kotlin

import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtPropertyAccessor

internal object FunctionExtractor {

    fun extract(file: KtFile): List<KotlinFunction> {
        val context = Context(LineIndex(file.text))
        val facade = JvmClassNames.facade(file)
        return file.declarations.flatMap { declaration ->
            when (declaration) {
                is KtClassOrObject -> context.members(declaration, JvmClassNames.topLevel(file, declaration))
                else -> context.declared(declaration, facade)
            }
        }
    }

    private class Context(private val lines: LineIndex) {

        fun members(declaration: KtClassOrObject, className: String): List<KotlinFunction> =
            declaration.declarations.flatMap { member ->
                when (member) {
                    is KtClassOrObject -> members(member, JvmClassNames.nested(className, member))
                    else -> declared(member, className)
                }
            }

        fun declared(declaration: KtDeclaration, className: String): List<KotlinFunction> = when (declaration) {
            is KtNamedFunction -> listOfNotNull(function(declaration, className))
            is KtProperty -> declaration.accessors.mapNotNull { accessor(it, declaration, className) }
            else -> emptyList()
        }

        private fun function(function: KtNamedFunction, className: String): KotlinFunction? {
            val name = function.name ?: return null
            if (!function.hasBody()) return null
            return describe(name, className, function.funKeyword ?: function, function)
        }

        private fun accessor(accessor: KtPropertyAccessor, property: KtProperty, className: String): KotlinFunction? {
            if (!accessor.hasBody()) return null
            val kind = if (accessor.isGetter) "get" else "set"
            return describe("<$kind-${property.name}>", className, accessor.namePlaceholder, accessor)
        }

        private fun describe(name: String, className: String, start: PsiElement, body: KtDeclaration) =
            KotlinFunction(
                name = name,
                className = className,
                startLine = lines.lineOf(start.textRange.startOffset),
                endLine = lines.lineOf(body.textRange.endOffset - 1),
                complexity = Complexity.of(body),
            )
    }
}
