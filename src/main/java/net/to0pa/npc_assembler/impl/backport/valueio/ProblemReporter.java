//? if <1.21.6 {
package net.to0pa.npc_assembler.impl.backport.valueio;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

// Backport of vanilla's ProblemReporter from newer Minecraft versions (26.x), so the ValueInput/ValueOutput backport
// has the same API here as in vanilla.
public interface ProblemReporter {
    ProblemReporter DISCARDING = new ProblemReporter() {
        @Override
        public ProblemReporter forChild(PathElement path) {
            return this;
        }

        @Override
        public void report(Problem problem) {}
    };

    ProblemReporter forChild(PathElement path);

    void report(Problem problem);

    record CollectionReferencePathElement(TagKey<?> id) implements PathElement {
        @Override
        public String get() {
            return "->{#" + id.location() + "@" + id.registry() + "}";
        }
    }

    class Collector implements ProblemReporter {
        public static final PathElement EMPTY_ROOT = () -> "";
        private final @Nullable Collector parent;
        private final PathElement element;
        private final Set<Entry> problems;

        public Collector() {
            this(EMPTY_ROOT);
        }

        public Collector(PathElement root) {
            this.parent = null;
            this.problems = new LinkedHashSet<>();
            this.element = root;
        }

        private Collector(Collector parent, PathElement path) {
            this.problems = parent.problems;
            this.parent = parent;
            this.element = path;
        }

        @Override
        public ProblemReporter forChild(PathElement path) {
            return new Collector(this, path);
        }

        @Override
        public void report(Problem problem) {
            this.problems.add(new Entry(this, problem));
        }

        public boolean isEmpty() {
            return this.problems.isEmpty();
        }

        public boolean hasFatalProblems() {
            for (Entry entry : this.problems) {
                if (entry.problem.isFatal()) {
                    return true;
                }
            }
            return false;
        }

        public void forEach(BiConsumer<String, Problem> output) {
            List<PathElement> pathElements = new ArrayList<>();
            StringBuilder pathString = new StringBuilder();
            for (Entry entry : this.problems) {
                for (Collector current = entry.source; current != null; current = current.parent) {
                    pathElements.add(current.element);
                }
                for (int i = pathElements.size() - 1; i >= 0; i--) {
                    pathString.append(pathElements.get(i).get());
                }
                output.accept(pathString.toString(), entry.problem());
                pathString.setLength(0);
                pathElements.clear();
            }
        }

        public String getReport() {
            Multimap<String, Problem> groupedProblems = HashMultimap.create();
            this.forEach(groupedProblems::put);
            return groupedProblems.asMap().entrySet().stream()
                    .map(entry -> " at " + entry.getKey() + ": "
                            + entry.getValue().stream().map(Problem::description).collect(Collectors.joining("; ")))
                    .collect(Collectors.joining("\n"));
        }

        public String getTreeReport() {
            List<String> lines = new ArrayList<>();
            this.forEach((path, problem) -> lines.add(path + ": " + problem.description()));
            return String.join("\n", lines);
        }

        private record Entry(Collector source, Problem problem) {
        }
    }

    record ElementReferencePathElement(ResourceKey<?> id) implements PathElement {
        @Override
        public String get() {
            return "->{" + id.location() + "@" + id.registry() + "}";
        }
    }

    record FieldPathElement(String name) implements PathElement {
        @Override
        public String get() {
            return "." + this.name;
        }
    }

    record IndexedFieldPathElement(String name, int index) implements PathElement {
        @Override
        public String get() {
            return "." + this.name + "[" + this.index + "]";
        }
    }

    record IndexedPathElement(int index) implements PathElement {
        @Override
        public String get() {
            return "[" + this.index + "]";
        }
    }

    record MapEntryPathElement(String name, String key) implements PathElement {
        @Override
        public String get() {
            return "." + this.name + "[" + this.key + "]";
        }
    }

    @FunctionalInterface
    interface PathElement {
        String get();
    }

    interface Problem {
        String description();

        default boolean isFatal() {
            return false;
        }
    }

    record RootElementPathElement(ResourceKey<?> id) implements PathElement {
        @Override
        public String get() {
            return "{" + id.location() + "@" + id.registry() + "}";
        }
    }

    record RootFieldPathElement(String name) implements PathElement {
        @Override
        public String get() {
            return this.name;
        }
    }

    class ScopedCollector extends Collector implements AutoCloseable {
        private final Logger logger;

        public ScopedCollector(Logger logger) {
            this.logger = logger;
        }

        public ScopedCollector(PathElement root, Logger logger) {
            super(root);
            this.logger = logger;
        }

        @Override
        public void close() {
            if (!this.isEmpty()) {
                this.logger.warn("[{}] Serialization errors:\n{}", this.logger.getName(), this.getTreeReport());
            }
        }
    }
}
//?}
