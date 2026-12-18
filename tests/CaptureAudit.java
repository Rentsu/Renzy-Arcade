import com.sun.source.tree.BlockTree;
import com.sun.source.tree.CatchTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TryTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;

import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Source-only Java 7 capture check. No Android dependencies or type resolution.
 * Detects explicit lexical references from inner classes to non-final locals.
 */
class CaptureAudit {
    private static final class Binding {
        final int classDepth;
        final boolean needsFinal;

        Binding(int depth, boolean needsFinal) {
            classDepth = depth;
            this.needsFinal = needsFinal;
        }
    }

    private static final class Scanner extends TreeScanner<Void, Void> {
        final CompilationUnitTree unit;
        final Trees trees;
        final Deque<Map<String, Binding>> scopes = new ArrayDeque<>();
        int classDepth;
        int captures;
        int failures;

        Scanner(CompilationUnitTree unit, Trees trees) {
            this.unit = unit;
            this.trees = trees;
        }

        void push() {
            scopes.push(new HashMap<String, Binding>());
        }

        void pop() {
            scopes.pop();
        }

        void declare(VariableTree node, boolean field) {
            boolean isFinal = node.getModifiers().getFlags().contains(Modifier.FINAL);
            scopes.peek().put(node.getName().toString(), new Binding(classDepth, !field && !isFinal));
        }

        @Override public Void visitClass(ClassTree node, Void unused) {
            ++classDepth;
            push();
            for (Tree member : node.getMembers()) {
                if (member instanceof VariableTree) declare((VariableTree) member, true);
            }
            super.visitClass(node, unused);
            pop();
            --classDepth;
            return null;
        }

        @Override public Void visitMethod(MethodTree node, Void unused) {
            push();
            for (VariableTree parameter : node.getParameters()) declare(parameter, false);
            scan(node.getBody(), unused);
            pop();
            return null;
        }

        @Override public Void visitBlock(BlockTree node, Void unused) {
            push();
            super.visitBlock(node, unused);
            pop();
            return null;
        }

        @Override public Void visitVariable(VariableTree node, Void unused) {
            scan(node.getInitializer(), unused);
            if (!scopes.isEmpty() && !scopes.peek().containsKey(node.getName().toString())) {
                declare(node, false);
            }
            return null;
        }

        @Override public Void visitForLoop(ForLoopTree node, Void unused) {
            push();
            super.visitForLoop(node, unused);
            pop();
            return null;
        }

        @Override public Void visitEnhancedForLoop(EnhancedForLoopTree node, Void unused) {
            scan(node.getExpression(), unused);
            push();
            declare(node.getVariable(), false);
            scan(node.getStatement(), unused);
            pop();
            return null;
        }

        @Override public Void visitCatch(CatchTree node, Void unused) {
            push();
            declare(node.getParameter(), false);
            scan(node.getBlock(), unused);
            pop();
            return null;
        }

        @Override public Void visitTry(TryTree node, Void unused) {
            push();
            super.visitTry(node, unused);
            pop();
            return null;
        }

        @Override public Void visitIdentifier(IdentifierTree node, Void unused) {
            String name = node.getName().toString();
            for (Map<String, Binding> scope : scopes) {
                Binding binding = scope.get(name);
                if (binding == null) continue;
                if (binding.classDepth < classDepth) {
                    ++captures;
                    if (binding.needsFinal) {
                        long offset = trees.getSourcePositions().getStartPosition(unit, node);
                        long line = unit.getLineMap().getLineNumber(offset);
                        System.err.println(unit.getSourceFile().getName() + ":" + line
                                + ": non-final capture " + name);
                        ++failures;
                    }
                }
                break;
            }
            return null;
        }
    }

    public static void main(String[] args) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null, null)) {
            List<File> files = new ArrayList<>();
            for (String arg : args) files.add(new File(arg));
            JavacTask task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    Arrays.asList("-source", "8", "-proc:none"), null,
                    manager.getJavaFileObjectsFromFiles(files));
            int units = 0;
            int captures = 0;
            int failures = 0;
            Trees trees = Trees.instance(task);
            for (CompilationUnitTree unit : task.parse()) {
                Scanner scan = new Scanner(unit, trees);
                scan.scan(unit, null);
                units++;
                captures += scan.captures;
                failures += scan.failures;
            }
            for (Diagnostic<?> diagnostic : diagnostics.getDiagnostics()) {
                if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                    System.err.println(diagnostic);
                    failures++;
                }
            }
            System.out.println("Parsed " + units + " Java files; " + captures
                    + " outer-scope references; " + failures + " findings.");
            if (failures > 0) System.exit(1);
        }
    }
}
