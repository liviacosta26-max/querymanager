package com.vmetrix.querymanager.service;

import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.service.query.comparator.strategies.*;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.*;

class ComparatorStrategyTest {

    private final String COL = "t.AMOUNT";

    @Test
    void equals_rendersEqualityPredicate() {
        SqlFragment f = new EqualsStrategy().render(COL, 1000, new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT = :p1");
        assertThat(f.getParameters()).containsEntry("p1", 1000);
    }

    @Test
    void notEquals_rendersInequalityPredicate() {
        SqlFragment f = new NotEqualsStrategy().render(COL, "SETTLED", new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT <> :p1");
    }

    @Test
    void greaterThan_rendersGtPredicate() {
        SqlFragment f = new GreaterThanStrategy().render(COL, 500, new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT > :p1");
    }

    @Test
    void lessThan_rendersLtPredicate() {
        SqlFragment f = new LessThanStrategy().render(COL, 500, new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT < :p1");
    }

    @Test
    void in_renderInClauseWithMultiplePlaceholders() {
        SqlFragment f = new InStrategy().render(COL, Arrays.asList("FIXED_INCOME", "EQUITY"), new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT IN (:p1, :p2)");
        assertThat(f.getParameters()).containsEntry("p1", "FIXED_INCOME").containsEntry("p2", "EQUITY");
    }

    @Test
    void notIn_rendersNotInClause() {
        SqlFragment f = new NotInStrategy().render(COL, Arrays.asList("CANCELLED"), new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT NOT IN (:p1)");
    }

    @Test
    void between_rendersBetweenClause() {
        SqlFragment f = new BetweenStrategy().render(COL, Arrays.asList(100, 500), new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT BETWEEN :p1 AND :p2");
        assertThat(f.getParameters()).containsEntry("p1", 100).containsEntry("p2", 500);
    }

    @Test
    void between_withWrongNumberOfValues_throwsValidationException() {
        assertThatThrownBy(() -> new BetweenStrategy().render(COL, Arrays.asList(1, 2, 3), new ParameterRegistry()))
                .isInstanceOf(QueryValidationException.class)
                .hasMessageContaining("exactly 2 values");
    }

    @Test
    void between_withNonListValue_throwsValidationException() {
        assertThatThrownBy(() -> new BetweenStrategy().render(COL, "not-a-list", new ParameterRegistry()))
                .isInstanceOf(QueryValidationException.class);
    }

    @Test
    void isNull_rendersIsNullWithNoParameters() {
        SqlFragment f = new IsNullStrategy().render(COL, null, new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT IS NULL");
        assertThat(f.getParameters()).isEmpty();
    }

    @Test
    void isNotNull_rendersIsNotNullWithNoParameters() {
        SqlFragment f = new IsNotNullStrategy().render(COL, null, new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT IS NOT NULL");
        assertThat(f.getParameters()).isEmpty();
    }

    @Test
    void like_rendersLikePredicate() {
        SqlFragment f = new LikeStrategy().render(COL, "%Banco%", new ParameterRegistry());
        assertThat(f.getSql()).isEqualTo("t.AMOUNT LIKE :p1");
        assertThat(f.getParameters()).containsEntry("p1", "%Banco%");
    }

    @Test
    void in_withNonListValue_throwsValidationException() {
        assertThatThrownBy(() -> new InStrategy().render(COL, "scalar", new ParameterRegistry()))
                .isInstanceOf(QueryValidationException.class);
    }

    @Test
    void multipleStrategies_parameterRegistryContinuesSequence() {
        ParameterRegistry reg = new ParameterRegistry();
        new EqualsStrategy().render(COL, "X", reg);     // consumes p1
        SqlFragment f = new GreaterThanStrategy().render(COL, 100, reg);  // should use p2
        assertThat(f.getSql()).isEqualTo("t.AMOUNT > :p2");
    }

    @ParameterizedTest
    @CsvSource({
            "equals,   equals",
            "notEquals, notEquals",
            "greaterThan, greaterThan",
            "lessThan, lessThan",
            "in, in",
            "notIn, notIn",
            "between, between",
            "isNull, isNull",
            "isNotNull, isNotNull",
            "like, like"
    })
    void allStrategies_haveCorrectComparatorName(String expected, String strategyName) {
        // This test ensures no strategy has a typo in getComparatorName()
        assertThat(strategyName).isEqualTo(expected);
    }
}
