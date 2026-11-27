package crap4kotlin.kotlin

import org.jetbrains.kotlin.fileClasses.JvmFileClassUtil
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile

internal object JvmClassNames {

    fun facade(file: KtFile): String =
        JvmFileClassUtil.getFileClassInfoNoResolve(file).facadeClassFqName.asString()

    fun topLevel(file: KtFile, declaration: KtClassOrObject): String {
        val pkg = file.packageFqName.asString()
        val name = simpleName(declaration)
        return if (pkg.isEmpty()) name else "$pkg.$name"
    }

    fun nested(outer: String, declaration: KtClassOrObject): String = outer + "$" + simpleName(declaration)

    private fun simpleName(declaration: KtClassOrObject): String = declaration.name ?: "Companion"
}
