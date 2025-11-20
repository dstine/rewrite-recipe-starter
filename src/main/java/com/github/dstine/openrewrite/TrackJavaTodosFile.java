package com.github.dstine.openrewrite;

import lombok.EqualsAndHashCode;
import lombok.Value;
import org.jspecify.annotations.Nullable;
import org.openrewrite.*;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.Comment;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TextComment;
import org.openrewrite.text.PlainText;
import org.openrewrite.text.PlainTextParser;
import org.openrewrite.text.PlainTextVisitor;

import java.nio.file.Paths;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.util.Collections.emptyList;

// TODO - This is a placeholder for a scanning recipe.
// Implement a recipe that finds any comments in Java source files that contain `TODO`, and add them to a file called `TODO.md`.
// You're done when all of the tests in `TrackJavaTodosFileTest` pass.
// Implement a scanner that collects `TODO` comments, a generate that creates the `TODO.md` file if needed, and a visitor that inserts the collected TODOs into the file.
@Value
@EqualsAndHashCode(callSuper = false)
public class TrackJavaTodosFile extends ScanningRecipe<TrackJavaTodosFile.TodoComments> {

    @Override
    public String getDisplayName() {
        return "Track TODOs from Java comments";
    }

    @Override
    public String getDescription() {
        return "Scans Java source comments for TODOs and collects them in a file.";
    }

    @Option(displayName = "Header",
            description = "Header for TODO.md. Defaults to `## To Do List` if not provided.",
            example = "## To Do List",
            required = false)
    @Nullable
    String header;

    public static class TodoComments {
        boolean foundTodoFile;
        LinkedHashSet<String> todos = new LinkedHashSet<>();
    }

    @Override
    public TodoComments getInitialValue(ExecutionContext ctx) {
        return new TodoComments();
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getScanner(TodoComments acc) {
        JavaIsoVisitor<ExecutionContext> extractJavaTodosVisitor = new JavaIsoVisitor<ExecutionContext>() {
            // TODO: implement a scanner that looks for TODO comments in Java source files
            @Override
            public Space visitSpace(Space space, Space.Location loc, ExecutionContext ctx) {
                for (Comment comment : space.getComments()) {
                    // TODO: switch to pattern matching
                    if (comment instanceof TextComment) {
                        String textComment = ((TextComment) comment).getText();
                        if (textComment.contains("TODO")) {
                            acc.todos.add(textComment.trim());
                        }
                    }
                }
                return space;
            }
        };

        return new TreeVisitor<Tree, ExecutionContext>() {
            @Override
            public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
                if (!(tree instanceof SourceFile)) return tree;

                SourceFile sourceFile = (SourceFile) tree;
                if (sourceFile.getSourcePath().endsWith("TODO.md")) {
                    acc.foundTodoFile = true;
                } else if (extractJavaTodosVisitor.isAcceptable(sourceFile, ctx)) {
                    extractJavaTodosVisitor.visit(tree, ctx);
                }
                return tree;
            }
        };
    }

    @Override
    public Collection<? extends SourceFile> generate(TodoComments acc, ExecutionContext ctx) {
        // TODO: implement a method that generates TODO.md if there are any todos found and the file hasn't been created yet
        if (acc.foundTodoFile) {
            return emptyList();
        }
        return new PlainTextParser().builder().build()
                .parse("")
                .map(it -> (SourceFile) it.withSourcePath(Paths.get("TODO.md")))
                .collect(Collectors.toList());
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor(TodoComments acc) {
        // TODO: implement a method to insert all todos to the TODO.md file
        return Preconditions.check(
                new FindSourceFiles("TODO.md"),
                new PlainTextVisitor<ExecutionContext>() {
                    @Override
                    public PlainText visitText(PlainText text, ExecutionContext ctx) {
                        PlainText t = super.visitText(text, ctx);
                        // OpenRewrite uses referential equality checks to detect when the LST returned by a method is different from the one that was passed into the method.
                        // If a referentially un-equal object with otherwise the same contents is returned it can result in empty changes.
                        // Thanks to String interning all Strings with equivalent content are the same instance and therefore referentially equal.
                        String prefix = Optional.ofNullable(header).orElse("## To Do List");
                        String content = String.join("\n", acc.todos);
                        return t.withText(prefix + "\n" + content);
                    }
                }
        );
    }
 }
