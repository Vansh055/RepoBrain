package com.repobrain.analysis.model;

import java.util.List;

public record JavaCallableInfo(
        String name,
        String returnType,
        List<String> parameterTypes,
        List<String> modifiers,
        boolean constructor,
        Integer startLine,
        Integer endLine) {

    public JavaCallableInfo {
        parameterTypes = List.copyOf(parameterTypes);
        modifiers = List.copyOf(modifiers);
    }
}
