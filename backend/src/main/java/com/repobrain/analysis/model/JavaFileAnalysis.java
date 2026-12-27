package com.repobrain.analysis.model;

import java.util.List;

public record JavaFileAnalysis(
        String packageName,
        List<String> imports,
        List<JavaTypeInfo> types,
        boolean parsed,
        String diagnostic) {

    public JavaFileAnalysis {
        imports = List.copyOf(imports);
        types = List.copyOf(types);
    }
}
