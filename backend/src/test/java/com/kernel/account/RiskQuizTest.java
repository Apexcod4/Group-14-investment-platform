package com.kernel.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiskQuizTest {

    @Test
    void thereAreFiveQuestionsWithFourOptionsEach() {
        assertThat(RiskQuiz.questions()).hasSize(5);
        assertThat(RiskQuiz.questions()).allSatisfy(q -> assertThat(q.options()).hasSize(4));
    }

    @Test
    void scoreAddsUpTheAnswers() {
        assertThat(RiskQuiz.score(List.of(0, 0, 0, 0, 0))).isZero();
        assertThat(RiskQuiz.score(List.of(1, 2, 3, 0, 1))).isEqualTo(7);
        assertThat(RiskQuiz.score(List.of(3, 3, 3, 3, 3))).isEqualTo(15);
    }

    @Test
    void categoryBoundaries() {
        assertThat(RiskQuiz.category(0)).isEqualTo(RiskQuiz.CONSERVATIVE);
        assertThat(RiskQuiz.category(5)).isEqualTo(RiskQuiz.CONSERVATIVE);
        assertThat(RiskQuiz.category(6)).isEqualTo(RiskQuiz.MODERATE);
        assertThat(RiskQuiz.category(10)).isEqualTo(RiskQuiz.MODERATE);
        assertThat(RiskQuiz.category(11)).isEqualTo(RiskQuiz.GROWTH);
        assertThat(RiskQuiz.category(15)).isEqualTo(RiskQuiz.GROWTH);
    }

    @Test
    void wrongNumberOfAnswersIsRejected() {
        assertThatThrownBy(() -> RiskQuiz.score(List.of(1, 1, 1, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RiskQuiz.score(List.of(1, 1, 1, 1, 1, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RiskQuiz.score(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anAnswerOutsideZeroToThreeIsRejected() {
        assertThatThrownBy(() -> RiskQuiz.score(List.of(4, 0, 0, 0, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RiskQuiz.score(List.of(-1, 0, 0, 0, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RiskQuiz.score(Arrays.asList(1, null, 1, 1, 1))).isInstanceOf(IllegalArgumentException.class);
    }
}
