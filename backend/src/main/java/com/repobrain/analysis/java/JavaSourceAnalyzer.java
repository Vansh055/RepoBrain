package com.repobrain.analysis.java;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.repobrain.analysis.model.JavaCallableInfo;
import com.repobrain.analysis.model.JavaFieldInfo;
import com.repobrain.analysis.model.JavaFileAnalysis;
import com.repobrain.analysis.model.JavaTypeInfo;
import com.repobrain.analysis.model.JavaTypeKind;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class JavaSourceAnalyzer {

    private static final String PARSE_FAILURE = "Java source could not be parsed.";
    private final ParserConfiguration parserConfiguration;

    public JavaSourceAnalyzer() {
        ParserConfiguration configuration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        this.parserConfiguration = configuration;
    }

    public JavaFileAnalysis analyze(String source) {
        try {
            ParseResult<CompilationUnit> result = new JavaParser(parserConfiguration).parse(source);
            if (result.getResult().isEmpty() || !result.isSuccessful()) {
                return failed();
            }
            CompilationUnit unit = result.getResult().orElseThrow();
            List<JavaTypeInfo> types = unit.findAll(TypeDeclaration.class).stream()
                    .map(this::mapType)
                    .toList();
            String packageName = unit.getPackageDeclaration()
                    .map(declaration -> declaration.getNameAsString())
                    .orElse(null);
            List<String> imports = unit.getImports().stream().map(Object::toString)
                    .map(String::trim).toList();
            return new JavaFileAnalysis(packageName, imports, types, true, null);
        } catch (RuntimeException exception) {
            return failed();
        }
    }

    private JavaTypeInfo mapType(TypeDeclaration<?> type) {
        JavaTypeKind kind;
        String superType = null;
        List<String> interfaces = new ArrayList<>();
        if (type instanceof ClassOrInterfaceDeclaration declaration) {
            kind = declaration.isInterface() ? JavaTypeKind.INTERFACE : JavaTypeKind.CLASS;
            if (!declaration.getExtendedTypes().isEmpty()) {
                superType = declaration.getExtendedTypes().getFirst().map(Object::toString).orElse(null);
            }
            interfaces.addAll(declaration.getImplementedTypes().stream().map(Object::toString).toList());
        } else if (type instanceof EnumDeclaration declaration) {
            kind = JavaTypeKind.ENUM;
            interfaces.addAll(declaration.getImplementedTypes().stream().map(Object::toString).toList());
        } else if (type instanceof AnnotationDeclaration) {
            kind = JavaTypeKind.ANNOTATION;
        } else if (type instanceof RecordDeclaration declaration) {
            kind = JavaTypeKind.RECORD;
            interfaces.addAll(declaration.getImplementedTypes().stream().map(Object::toString).toList());
        } else {
            throw new IllegalArgumentException("Unsupported Java type declaration");
        }

        List<JavaFieldInfo> fields = new ArrayList<>();
        List<JavaCallableInfo> callables = new ArrayList<>();
        if (type instanceof RecordDeclaration record) {
            record.getParameters().forEach(parameter -> fields.add(new JavaFieldInfo(
                    parameter.getNameAsString(), parameter.getType().toString(), List.of("private", "final"))));
        }
        for (BodyDeclaration<?> member : type.getMembers()) {
            if (member instanceof FieldDeclaration field) {
                field.getVariables().forEach(variable -> fields.add(new JavaFieldInfo(
                        variable.getNameAsString(), variable.getType().toString(), modifiers(field))));
            } else if (member instanceof MethodDeclaration method) {
                callables.add(new JavaCallableInfo(method.getNameAsString(), method.getType().toString(),
                        method.getParameters().stream().map(parameter -> parameter.getType().toString()).toList(),
                        modifiers(method), false, startLine(method), endLine(method)));
            } else if (member instanceof ConstructorDeclaration constructor) {
                callables.add(new JavaCallableInfo(constructor.getNameAsString(), null,
                        constructor.getParameters().stream().map(parameter -> parameter.getType().toString()).toList(),
                        modifiers(constructor), true, startLine(constructor), endLine(constructor)));
            }
        }
        return new JavaTypeInfo(type.getNameAsString(), kind, modifiers(type), superType,
                interfaces, fields, callables);
    }

    private List<String> modifiers(com.github.javaparser.ast.nodeTypes.NodeWithModifiers<?> node) {
        return node.getModifiers().stream().map(modifier -> modifier.getKeyword().asString()).toList();
    }

    private Integer startLine(com.github.javaparser.ast.Node node) {
        return node.getBegin().map(position -> position.line).orElse(null);
    }

    private Integer endLine(com.github.javaparser.ast.Node node) {
        return node.getEnd().map(position -> position.line).orElse(null);
    }

    private JavaFileAnalysis failed() {
        return new JavaFileAnalysis(null, List.of(), List.of(), false, PARSE_FAILURE);
    }
}
