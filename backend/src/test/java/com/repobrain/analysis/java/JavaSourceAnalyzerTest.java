package com.repobrain.analysis.java;

import com.repobrain.analysis.model.JavaTypeKind;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JavaSourceAnalyzerTest {

    private final JavaSourceAnalyzer analyzer = new JavaSourceAnalyzer();

    @Test
    void extractsPackageImportsTypesFieldsMethodsConstructorsAndRelationships() {
        var result = analyzer.analyze("""
                package sample;
                import java.util.List;
                public class Child extends Parent implements Runnable {
                    private final List<String> names;
                    public Child(List<String> names) { this.names = names; }
                    @Override public void run() { }
                    interface Nested { String value(); }
                }
                """);

        assertThat(result.parsed()).isTrue();
        assertThat(result.packageName()).isEqualTo("sample");
        assertThat(result.imports()).contains("import java.util.List;");
        assertThat(result.types()).hasSize(2);
        var child = result.types().getFirst();
        assertThat(child.name()).isEqualTo("Child");
        assertThat(child.kind()).isEqualTo(JavaTypeKind.CLASS);
        assertThat(child.superType()).isEqualTo("Parent");
        assertThat(child.interfaces()).containsExactly("Runnable");
        assertThat(child.fields()).singleElement().satisfies(field -> {
            assertThat(field.name()).isEqualTo("names");
            assertThat(field.type()).isEqualTo("List<String>");
            assertThat(field.modifiers()).contains("private", "final");
        });
        assertThat(child.callables()).hasSize(2);
        assertThat(child.callables()).anySatisfy(callable -> {
            assertThat(callable.constructor()).isTrue();
            assertThat(callable.parameterTypes()).containsExactly("List<String>");
        });
        assertThat(child.callables()).anySatisfy(callable -> {
            assertThat(callable.name()).isEqualTo("run");
            assertThat(callable.returnType()).isEqualTo("void");
            assertThat(callable.startLine()).isNotNull();
            assertThat(callable.endLine()).isNotNull();
        });
        assertThat(result.types().get(1).kind()).isEqualTo(JavaTypeKind.INTERFACE);
    }

    @Test
    void handlesEnumsAnnotationsAndRecords() {
        var result = analyzer.analyze("""
                @interface Marked {}
                enum Mode { FAST }
                record Entry(String name, int count) implements java.io.Serializable {}
                """);

        assertThat(result.parsed()).isTrue();
        assertThat(result.types()).extracting(type -> type.kind())
                .containsExactly(JavaTypeKind.ANNOTATION, JavaTypeKind.ENUM, JavaTypeKind.RECORD);
        assertThat(result.types().get(2).interfaces()).containsExactly("java.io.Serializable");
    }

    @Test
    void reportsMalformedSourceWithoutThrowingOrReturningPartialDetails() {
        var result = analyzer.analyze("class Broken { void method( { }");

        assertThat(result.parsed()).isFalse();
        assertThat(result.types()).isEmpty();
        assertThat(result.diagnostic()).isEqualTo("Java source could not be parsed.");
    }
}
