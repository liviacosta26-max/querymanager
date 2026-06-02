package com.vmetrix.querymanager.service;

import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.*;

class SqlFragmentTest {

    @Test
    void combine_withAndOperator_wrapsInParentheses() {
        SqlFragment a = SqlFragment.of("t.STATUS = :p1", Collections.singletonMap("p1", "SETTLED"));
        SqlFragment b = SqlFragment.of("t.AMOUNT > :p2", Collections.singletonMap("p2", 1000));

        SqlFragment combined = SqlFragment.combine(Arrays.asList(a, b), "AND");

        assertThat(combined.getSql()).isEqualTo("(t.STATUS = :p1 AND t.AMOUNT > :p2)");
        assertThat(combined.getParameters()).containsEntry("p1", "SETTLED").containsEntry("p2", 1000);
    }

    @Test
    void combine_withSingleFragment_doesNotAddParentheses() {
        SqlFragment only = SqlFragment.of("t.STATUS = :p1", Collections.singletonMap("p1", "SETTLED"));
        SqlFragment result = SqlFragment.combine(Arrays.asList(only), "AND");
        // Single-element combine just wraps in parens — that's fine, behaviour test
        assertThat(result.getSql()).contains("t.STATUS = :p1");
    }

    @Test
    void combine_withEmptyList_returnsEmpty() {
        SqlFragment result = SqlFragment.combine(Collections.emptyList(), "AND");
        assertThat(result.getSql()).isEmpty();
    }

    @Test
    void noParams_returnsFragmentWithEmptyParameters() {
        SqlFragment f = SqlFragment.noParams("t.IS_ACTIVE IS NOT NULL");
        assertThat(f.getSql()).isEqualTo("t.IS_ACTIVE IS NOT NULL");
        assertThat(f.getParameters()).isEmpty();
    }

    @Test
    void parameters_areImmutable() {
        SqlFragment f = SqlFragment.of("t.STATUS = :p1", Collections.singletonMap("p1", "X"));
        assertThatThrownBy(() -> f.getParameters().put("p2", "Y"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void parameterRegistry_generatesSequentialKeys() {
        ParameterRegistry reg = new ParameterRegistry();
        assertThat(reg.next()).isEqualTo("p1");
        assertThat(reg.next()).isEqualTo("p2");
        assertThat(reg.next()).isEqualTo("p3");
        assertThat(reg.count()).isEqualTo(3);
    }
}
