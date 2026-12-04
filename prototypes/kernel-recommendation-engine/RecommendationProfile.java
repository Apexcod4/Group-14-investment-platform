package com.kernel.recommendation;

public class RecommendationProfile {

    String profileName;
    double simBudget;
    String goal;
    int riskLimit;
    int timeHorizon;

    public RecommendationProfile(String profileName, double simBudget, String goal, int riskLimit, int timeHorizon) {
        this.profileName = profileName;
        this.simBudget = simBudget;
        this.goal = goal;
        this.riskLimit = riskLimit;
        this.timeHorizon = timeHorizon;
    }

}
