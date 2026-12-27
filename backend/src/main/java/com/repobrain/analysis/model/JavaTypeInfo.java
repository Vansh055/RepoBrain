package com.repobrain.analysis.model;

import java.util.List;

public record JavaTypeInfo(
        String name,
        JavaTypeKind kind,
        List<String> modifiers,
        String superType,
        List<String> interfaces,
        List<JavaFieldInfo> fields,
        List<JavaCallableInfo> callables) {

    public JavaTypeInfo {
        modifiers = List.copyOf(modifiers);
        interfaces = List.copyOf(interfaces);
        fields = List.copyOf(fields);
        callables = List.copyOf(callables);
    }
}
