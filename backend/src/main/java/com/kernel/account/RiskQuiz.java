package com.kernel.account;

import java.util.List;

/**
 * The five-question risk quiz. Each answer scores 0 to 3, so the total is 0 to 15.
 * The result is an educational starting point, not a validated suitability assessment.
 */
public final class RiskQuiz {

    public record Question(String text, List<String> options) {}

    public static final String CONSERVATIVE = "CONSERVATIVE";
    public static final String MODERATE = "MODERATE";
    public static final String GROWTH = "GROWTH";

    public static final int QUESTION_COUNT = 5;
    public static final int MAX_ANSWER = 3;

    private static final List<Question> QUESTIONS = List.of(
            new Question("When will you need the money you invest?",
                    List.of("Within a year", "1–3 years", "3–7 years", "More than 7 years")),
            new Question("Your investment falls 20%. What would you most likely do?",
                    List.of("Sell all of it", "Sell some of it", "Hold and review my plan",
                            "Consider buying more after reviewing the risks")),
            new Question("How much investing experience do you have?",
                    List.of("None yet", "Basic knowledge", "Some practical experience", "Extensive practical experience")),
            new Question("How stable are your finances outside your investments?",
                    List.of("I may need this money for essentials", "My emergency savings are limited",
                            "I have stable income and emergency savings", "I have a substantial financial cushion")),
            new Question("Which outcome best matches your comfort level?",
                    List.of("Preserving capital, with lower potential returns",
                            "Small fluctuations for modest potential growth",
                            "Meaningful fluctuations for potential growth",
                            "Large fluctuations and possible losses for higher potential growth")));

    private RiskQuiz() {}

    public static List<Question> questions() { return QUESTIONS; }

    /** Adds up the answers. Throws if there are not exactly five, each from 0 to 3. */
    public static int score(List<Integer> answers) {
        if (answers == null || answers.size() != QUESTION_COUNT) {
            throw new IllegalArgumentException("Answer all " + QUESTION_COUNT + " questions.");
        }
        int total = 0;
        for (Integer answer : answers) {
            if (answer == null || answer < 0 || answer > MAX_ANSWER) {
                throw new IllegalArgumentException("Each answer must be from 0 to " + MAX_ANSWER + ".");
            }
            total += answer;
        }
        return total;
    }

    /** 0 to 5 is Conservative, 6 to 10 Moderate, 11 to 15 Growth. */
    public static String category(int score) {
        if (score <= 5) return CONSERVATIVE;
        if (score <= 10) return MODERATE;
        return GROWTH;
    }
}
