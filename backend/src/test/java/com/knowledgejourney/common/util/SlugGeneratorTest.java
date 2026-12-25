package com.knowledgejourney.common.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlugGeneratorTest {

    @Test
    void convertsAccentedAndSpacedTextToSlug() {
        assertThat(SlugGenerator.from("  Relational Databases & SQL  "))
                .isEqualTo("relational-databases-sql");
        assertThat(SlugGenerator.from("Thiết kế Hệ thống Độc lập"))
                .isEqualTo("thiet-ke-he-thong-doc-lap");
    }

    @Test
    void rejectsBlankAndSymbolOnlyInputs() {
        assertThatThrownBy(() -> SlugGenerator.from("   "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SlugGenerator.from("!!! --- ???"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
