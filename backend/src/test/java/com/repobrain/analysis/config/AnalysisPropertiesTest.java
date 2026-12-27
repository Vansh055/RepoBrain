package com.repobrain.analysis.config;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisPropertiesTest {

    @Test
    void usesConservativeDefaultsForMissingValues() {
        AnalysisProperties properties = new AnalysisProperties(null, null, null, 0, 0, 0);

        assertThat(properties.workspaceRoot()).isEqualTo("./workspaces");
        assertThat(properties.maxFileSize()).isEqualTo(DataSize.ofMegabytes(1));
        assertThat(properties.maxTotalSize()).isEqualTo(DataSize.ofMegabytes(50));
        assertThat(properties.maxFiles()).isEqualTo(5_000);
        assertThat(properties.maxDepth()).isEqualTo(64);
        assertThat(properties.resultCacheCapacity()).isEqualTo(16);
    }
}
