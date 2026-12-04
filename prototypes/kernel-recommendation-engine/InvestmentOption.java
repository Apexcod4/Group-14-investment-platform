package com.kernel.recommendation;

public class InvestmentOption {

    String name;
    String currency;
    int riskScore;
    double minimumAmount;
    String investmentLimits;
    int returnScore;
    String expectedAnnualReturn;

    public InvestmentOption(String name, String currency, int riskScore, double minimumAmount, String investmentLimits, int returnScore, String expectedAnnualReturn) {
        this.name = name;
        this.currency = currency;
        this.riskScore = riskScore;
        this.minimumAmount = minimumAmount;
        this.investmentLimits = investmentLimits;
        this.returnScore = returnScore;
        this.expectedAnnualReturn = expectedAnnualReturn;
    }
}
