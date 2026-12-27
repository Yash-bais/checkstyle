///////////////////////////////////////////////////////////////////////////////////////////////
// checkstyle: Checks Java source code and other text files for adherence to a set of rules.
// Copyright (C) 2001-2026 the original author or authors.
//
// This library is free software; you can redistribute it and/or
// modify it under the terms of the GNU Lesser General Public
// License as published by the Free Software Foundation; either
// version 2.1 of the License, or (at your option) any later version.
//
// This library is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
// Lesser General Public License for more details.
//
// You should have received a copy of the GNU Lesser General Public
// License along with this library; if not, write to the Free Software
// Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
///////////////////////////////////////////////////////////////////////////////////////////////

package com.puppycrawl.tools.checkstyle.checks.coding;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.CheckUtil;

/**
 * Resolves pattern variable declarations according to JLS 6.3.1.
 */
final class EqualsAvoidNullCheckPatternScope {

    /**
     * Prevents instantiation of this utility class.
     */
    private EqualsAvoidNullCheckPatternScope() {
    }

    /**
     * Finds the pattern variable declaration referenced by the identifier, if any.
     *
     * @param ident identifier to resolve.
     * @return matching pattern variable declaration, or {@code null}.
     */
    /* package */ static @Nullable DetailAST findPatternVariable(DetailAST ident) {
        final String name = ident.getText();
        DetailAST result = null;
        DetailAST child = ident;
        DetailAST parent = ident.getParent();
        while (result == null && parent != null) {
            result = findPatternVariableForParent(child, parent, name);
            child = parent;
            parent = parent.getParent();
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced into scope by the parent node at the child position.
     *
     * @param child child node on the path from the identifier.
     * @param parent parent of the child node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternVariableForParent(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST result;
        switch (parent.getType()) {
            case TokenTypes.LAND, TokenTypes.LOR -> result =
                findInShortCircuitExpression(parent, child, name);
            case TokenTypes.QUESTION -> result = findInTernary(child, parent, name);
            case TokenTypes.LITERAL_IF -> result = findInIf(child, parent, name);
            case TokenTypes.LITERAL_WHILE -> result =
                findInWhile(child, parent, name);
            case TokenTypes.LITERAL_FOR -> result = findInFor(child, parent, name);
            case TokenTypes.SLIST -> result = findAfterPreviousStatement(child, name);
            case TokenTypes.CASE_GROUP, TokenTypes.SWITCH_RULE -> result =
                findInSwitchLabel(child, parent, name);
            case TokenTypes.LITERAL_WHEN -> result = findInGuard(child, parent, name);
            default -> result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable from the left side of a short-circuit expression.
     *
     * @param parent logical expression node.
     * @param child child node on the path from the identifier.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInShortCircuitExpression(
            DetailAST parent, DetailAST child, String name) {
        final DetailAST result;
        if (CheckUtil.isBeforeInSource(parent, child)) {
            result = findPatternMatchedWhen(parent.getFirstChild(), name,
                    parent.getType() == TokenTypes.LAND);
        }
        else {
            result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable from a ternary condition in the branch containing the child.
     *
     * @param child child node on the path from the identifier.
     * @param parent ternary expression node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInTernary(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST result;
        if (CheckUtil.isBeforeInSource(child, parent)) {
            result = null;
        }
        else {
            final DetailAST colon = parent.findFirstToken(TokenTypes.COLON);
            final boolean whenTrue = colon != null && CheckUtil.isBeforeInSource(child, colon);
            result = findPatternMatchedWhen(parent.getFirstChild(), name, whenTrue);
        }
        return result;
    }

    /**
     * Finds a pattern variable from an if condition in the branch containing the child.
     *
     * @param child child node on the path from the identifier.
     * @param parent if statement node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInIf(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST thenStatement = getBodyAfterRparen(parent);
        final DetailAST elseLiteral = parent.findFirstToken(TokenTypes.LITERAL_ELSE);
        final DetailAST result;
        if (Objects.equals(child, thenStatement)) {
            result = findPatternMatchedWhen(parent.findFirstToken(TokenTypes.EXPR), name, true);
        }
        else if (Objects.equals(child, elseLiteral)) {
            result = findPatternMatchedWhen(parent.findFirstToken(TokenTypes.EXPR), name, false);
        }
        else {
            result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable from a while condition in the loop body.
     *
     * @param child child node on the path from the identifier.
     * @param parent while statement node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInWhile(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST result;
        if (Objects.equals(child, getBodyAfterRparen(parent))) {
            result = findPatternMatchedWhen(parent.findFirstToken(TokenTypes.EXPR), name, true);
        }
        else {
            result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable from a for condition in the body or update of the loop.
     *
     * @param child child node on the path from the identifier.
     * @param parent for statement node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInFor(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST forCondition = parent.findFirstToken(TokenTypes.FOR_CONDITION);
        final DetailAST result;
        if (forCondition == null) {
            result = null;
        }
        else {
            final DetailAST body = getBodyAfterRparen(parent);
            final DetailAST iterator = parent.findFirstToken(TokenTypes.FOR_ITERATOR);
            if (Objects.equals(child, body) || Objects.equals(child, iterator)) {
                result = findPatternMatchedWhen(forCondition.findFirstToken(TokenTypes.EXPR),
                        name, true);
            }
            else {
                result = null;
            }
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced by a switch label in the containing case.
     *
     * @param child child node on the path from the identifier.
     * @param parent case group or switch rule node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInSwitchLabel(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST result;
        if (child.getType() == TokenTypes.LITERAL_CASE) {
            result = null;
        }
        else {
            result = findPatternVariableInSwitchLabels(parent, name);
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced by a switch label in the case containing the child.
     *
     * @param parent case group or switch rule node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternVariableInSwitchLabels(
            DetailAST parent, String name) {
        DetailAST result = null;
        DetailAST label = parent.findFirstToken(TokenTypes.LITERAL_CASE);
        while (label != null && result == null && label.getType() == TokenTypes.LITERAL_CASE) {
            result = findPatternVariableInCaseLabel(label, name);
            label = label.getNextSibling();
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced by a case label.
     *
     * @param label case label node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternVariableInCaseLabel(
            DetailAST label, String name) {
        DetailAST result = null;
        for (DetailAST child = label.getFirstChild(); child != null && result == null;
                child = child.getNextSibling()) {
            if (child.getType() == TokenTypes.PATTERN_DEF) {
                final DetailAST when = child.findFirstToken(TokenTypes.LITERAL_WHEN);
                if (when == null) {
                    result = findPatternVariableInSubtree(child, name);
                }
                else {
                    result = findPatternVariableInSubtree(when.getFirstChild(), name);
                    if (result == null) {
                        result = findPatternMatchedWhen(when.getLastChild(), name, true);
                    }
                }
            }
            else {
                result = findPatternVariableInSubtree(child, name);
            }
        }
        return result;
    }

    /**
     * Finds a pattern variable in scope inside a guarded switch label.
     *
     * @param child child node on the path from the identifier.
     * @param parent guard node.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findInGuard(
            DetailAST child, DetailAST parent, String name) {
        final DetailAST result;
        if (child == parent.getLastChild()) {
            result = findPatternVariableInSubtree(parent.getFirstChild(), name);
        }
        else {
            result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable in scope after a previous statement in the same block.
     *
     * @param statement statement containing the identifier.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findAfterPreviousStatement(
            DetailAST statement, String name) {
        DetailAST result = null;
        for (DetailAST previous = statement.getPreviousSibling();
                previous != null && result == null;
                previous = previous.getPreviousSibling()) {
            result = findIntroducedByPreviousStatement(previous, name);
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced into scope by a previous statement.
     *
     * @param statement previous statement to check.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findIntroducedByPreviousStatement(
            DetailAST statement, String name) {
        final DetailAST ifStatement;
        if (statement.getType() == TokenTypes.LITERAL_IF) {
            ifStatement = statement;
        }
        else if (statement.getType() == TokenTypes.LABELED_STAT
                && statement.getLastChild().getType() == TokenTypes.LITERAL_IF) {
            ifStatement = statement.getLastChild();
        }
        else {
            ifStatement = null;
        }
        final DetailAST result;
        if (ifStatement == null) {
            result = null;
        }
        else {
            result = findIntroducedByIf(ifStatement, name);
        }
        return result;
    }

    /**
     * Finds a pattern variable introduced by an if statement into the scope of following
     * statements.
     *
     * @param ifStatement if statement to check.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findIntroducedByIf(
            DetailAST ifStatement, String name) {
        final DetailAST condition = ifStatement.findFirstToken(TokenTypes.EXPR);
        final DetailAST thenStatement = getBodyAfterRparen(ifStatement);
        final DetailAST elseLiteral = ifStatement.findFirstToken(TokenTypes.LITERAL_ELSE);
        DetailAST result = null;
        if (thenStatement != null && CheckUtil.isTerminated(thenStatement)) {
            result = findPatternMatchedWhen(condition, name, false);
        }
        if (result == null && elseLiteral != null
                && CheckUtil.isTerminated(elseLiteral.getFirstChild())) {
            result = findPatternMatchedWhen(condition, name, true);
        }
        return result;
    }

    /**
     * Finds a pattern variable that is definitely matched when the expression has the given value.
     *
     * @param expression expression to inspect.
     * @param name pattern variable name.
     * @param whenTrue whether the expression evaluates to true.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternMatchedWhen(
            @Nullable DetailAST expression, String name, boolean whenTrue) {
        final DetailAST node = unwrapParens(expression);
        DetailAST result = null;
        if (node != null) {
            switch (node.getType()) {
                case TokenTypes.EXPR ->
                    result = findPatternMatchedWhen(node.getFirstChild(), name, whenTrue);
                case TokenTypes.LNOT ->
                    result = findPatternMatchedWhen(node.getFirstChild(), name, !whenTrue);
                case TokenTypes.LAND, TokenTypes.LOR -> result =
                    findPatternMatchedInLogical(node, name, whenTrue);
                case TokenTypes.LITERAL_INSTANCEOF -> {
                    if (whenTrue) {
                        result = findPatternVariableInSubtree(node.getLastChild(), name);
                    }
                }
                default -> result = null;
            }
        }
        return result;
    }

    /**
     * Finds a pattern variable matched by a logical expression when it has the given value.
     *
     * @param node logical expression node.
     * @param name pattern variable name.
     * @param whenTrue whether the expression evaluates to true.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternMatchedInLogical(
            DetailAST node, String name, boolean whenTrue) {
        final DetailAST left = unwrapParens(node.getFirstChild());
        final DetailAST right = unwrapParensBackward(node.getLastChild());
        final DetailAST leftMatched = findPatternMatchedWhen(left, name, whenTrue);
        final DetailAST rightMatched = findPatternMatchedWhen(right, name, whenTrue);
        final DetailAST result;
        if (whenTrue == (node.getType() == TokenTypes.LAND)) {
            if (leftMatched != null) {
                result = leftMatched;
            }
            else {
                result = rightMatched;
            }
        }
        else if (leftMatched != null && rightMatched != null) {
            result = leftMatched;
        }
        else {
            result = null;
        }
        return result;
    }

    /**
     * Finds a pattern variable with the given name in the subtree.
     *
     * @param ast root of the subtree, may be {@code null}.
     * @param name pattern variable name.
     * @return matching pattern variable declaration, or {@code null}.
     */
    private static @Nullable DetailAST findPatternVariableInSubtree(
            @Nullable DetailAST ast, String name) {
        DetailAST result = null;
        if (ast != null) {
            if (ast.getType() == TokenTypes.PATTERN_VARIABLE_DEF) {
                final DetailAST ident = ast.findFirstToken(TokenTypes.IDENT);
                if (ident != null && name.equals(ident.getText())) {
                    result = ast;
                }
            }
            else {
                for (DetailAST child = ast.getFirstChild(); child != null && result == null;
                        child = child.getNextSibling()) {
                    result = findPatternVariableInSubtree(child, name);
                }
            }
        }
        return result;
    }

    /**
     * Returns the statement after the right parenthesis of a control statement.
     *
     * @param parent control statement node.
     * @return body statement, or {@code null} if none.
     */
    private static @Nullable DetailAST getBodyAfterRparen(DetailAST parent) {
        final DetailAST result;
        final DetailAST rightParen = parent.findFirstToken(TokenTypes.RPAREN);
        if (rightParen == null) {
            result = null;
        }
        else {
            result = CheckUtil.getNextNonCommentAst(rightParen);
        }
        return result;
    }

    /**
     * Skips parenthesis tokens in the forward direction.
     *
     * @param ast node to start from, may be {@code null}.
     * @return first node that is not a parenthesis, or {@code null}.
     */
    private static @Nullable DetailAST unwrapParens(@Nullable DetailAST ast) {
        DetailAST result = ast;
        while (result != null
                && (result.getType() == TokenTypes.LPAREN
                    || result.getType() == TokenTypes.RPAREN)) {
            result = result.getNextSibling();
        }
        return result;
    }

    /**
     * Skips parenthesis tokens in the backward direction.
     *
     * @param ast node to start from, may be {@code null}.
     * @return first node that is not a parenthesis, or {@code null}.
     */
    private static @Nullable DetailAST unwrapParensBackward(@Nullable DetailAST ast) {
        DetailAST result = ast;
        while (result != null
                && (result.getType() == TokenTypes.LPAREN
                    || result.getType() == TokenTypes.RPAREN)) {
            result = result.getPreviousSibling();
        }
        return result;
    }

}
