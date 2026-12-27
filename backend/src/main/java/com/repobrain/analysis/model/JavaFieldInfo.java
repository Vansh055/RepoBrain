package com.repobrain.analysis.model;

import java.util.List;

public record JavaFieldInfo(String name, String type, List<String> modifiers) {
    public JavaFieldInfo {
        modifiers = List.copyOf(modifiers);
    }
}
