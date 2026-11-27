package crap4kotlin.kotlin

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCatchClause
import org.jetbrains.kotlin.psi.KtDoWhileExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtForExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtWhenEntry
import org.jetbrains.kotlin.psi.KtWhileExpression

internal object Complexity {

    private val decisionOperators = setOf(KtTokens.ANDAND, KtTokens.OROR, KtTokens.ELVIS)

    fun of(element: KtElement): Int {
        val counter = DecisionCounter()
        element.accept(counter)
        return 1 + counter.decisions
    }

    private class DecisionCounter : KtTreeVisitorVoid() {
        var decisions = 0

        override fun visitIfExpression(expression: KtIfExpression) {
            decisions++
            super.visitIfExpression(expression)
        }

        override fun visitWhenEntry(jetWhenEntry: KtWhenEntry) {
            if (!jetWhenEntry.isElse) decisions += jetWhenEntry.conditions.size
            if (jetWhenEntry.guard != null) decisions++
            super.visitWhenEntry(jetWhenEntry)
        }

        override fun visitForExpression(expression: KtForExpression) {
            decisions++
            super.visitForExpression(expression)
        }

        override fun visitWhileExpression(expression: KtWhileExpression) {
            decisions++
            super.visitWhileExpression(expression)
        }

        override fun visitDoWhileExpression(expression: KtDoWhileExpression) {
            decisions++
            super.visitDoWhileExpression(expression)
        }

        override fun visitCatchSection(catchClause: KtCatchClause) {
            decisions++
            super.visitCatchSection(catchClause)
        }

        override fun visitBinaryExpression(expression: KtBinaryExpression) {
            if (expression.operationToken in decisionOperators) decisions++
            super.visitBinaryExpression(expression)
        }
    }
}
