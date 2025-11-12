/*
 * Copyright 2024 the original author or authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * https://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.github.dstine.openrewrite;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeUtils;

// TODO - This is a placeholder for an imperative recipe.
// Implement a recipe that replaces all `new Integer(x)` constructors with Integer.valueOf(x) for int values, or Integer.parseInt(x) for String values.
// You're done when all of the tests in `UseIntegerValueOfTest` pass.
public class UseIntegerValueOf extends Recipe {

    private static final MethodMatcher NEW_INTEGER_OF_INT = new MethodMatcher("java.lang.Integer#<init>(int)");
    private static final MethodMatcher NEW_INTEGER_OF_STRING = new MethodMatcher("java.lang.Integer#<init>(java.lang.String)");

    @Override
    public String getDisplayName() {
        return "Use Integer.valueOf(x) or Integer.parseInt(x) instead of new Integer(x)";
    }

    @Override
    public String getDescription() {
        return "Replaces unnecessary boxing constructor calls with the more efficient Integer.valueOf(x) for int values, or Integer.parseInt(x) for String values.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                // Any change to the AST made by the preconditions check will lead to the visitor returned by Recipe
                // .getVisitor() being applied
                // No changes made by the preconditions check will be kept
                Preconditions.or(
                        new UsesMethod<>(NEW_INTEGER_OF_INT),
                        new UsesMethod<>(NEW_INTEGER_OF_STRING)),

                        new JavaVisitor<ExecutionContext>() {
                            private final JavaTemplate integerValueOf = JavaTemplate.builder("Integer.valueOf(#{any(int)})").build();
                            private final JavaTemplate integerParseInt = JavaTemplate.builder("Integer.parseInt(#{any(java.lang.String)})").build();

                            @Override
                            public J visitNewClass(J.NewClass newClass, ExecutionContext ctx) {
                                J visit = super.visitNewClass(newClass, ctx);
                                if (!(visit instanceof J.NewClass)) {
                                    return visit;
                                }

                                J.NewClass newClassVisit = (J.NewClass) visit;
                                if (!NEW_INTEGER_OF_INT.matches(newClassVisit) && !NEW_INTEGER_OF_STRING.matches(newClassVisit)) {
                                    return newClassVisit;
                                }

                                Expression arg0 = newClassVisit.getArguments().get(0);
                                if (TypeUtils.isString(arg0.getType())) {
                                    return integerParseInt.apply(getCursor(), newClassVisit.getCoordinates().replace(), arg0);
                                }
                                return integerValueOf.apply(getCursor(), newClassVisit.getCoordinates().replace(), arg0);
                            }
                        }
                );
    }
}
