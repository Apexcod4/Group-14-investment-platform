package com.kernel.recommendation;

import java.util.ArrayList;
import java.util.List;

public class InvestmentOptionCatalogue {
    public static List<InvestmentOption> getInvestmentOptions() {

        List<InvestmentOption> assets = new ArrayList<>();

        assets.add(new InvestmentOption("Bank Savings Account", "NGN", 1, 1, "Bank account limits apply", 2, "3-7%"));
        assets.add(new InvestmentOption("Bank Fixed deposit", "NGN", 2, 10000, "Bank-dependent; usually negotiable", 4, "10-16%"));
        assets.add(new InvestmentOption("Money Market mutual Fund", "NGN", 2, 1000, "Fund-dependent; usually no fixed universal cap", 5, "14-19%"));
        assets.add(new InvestmentOption("Short-term fixed-income mutual fund", "NGN", 3, 5000, "Fund-dependent", 5, "12-18%"));
        assets.add(new InvestmentOption("Bond mutual fund", "NGN", 3, 5000, "Fund-dependant", 5, "12-18%"));
        assets.add(new InvestmentOption("Balanced mutual fund", "NGN", 5, 10000, "Fund-dependent", 7, "10-22%"));
        assets.add(new InvestmentOption("Nigerian Equity mutual fund", "NGN", 7, 5000, "Fund-dependant", 8, "10-25%"));
        assets.add(new InvestmentOption("Halal/ethical mutual fund", "NGN", 4, 5000, "Fund-dependant", 6, "10-20%"));
        assets.add(new InvestmentOption("FGN Savings Bond", "NGN", 2, 5000, "N50 million per offer", 4, "13-15%"));
        assets.add(new InvestmentOption("Nigerian Treasury Bills", "NGN", 2, 50000, "Depends on auction allocation and dealer", 5, "16-21%"));
        assets.add(new InvestmentOption("FGN Bonds(through a broker or secondary market)", "NGN", 3, 10000, "Market availability and broker requirements", 6, "15-21%"));
        assets.add(new InvestmentOption("Nigerian Exchange(NGX) Shares", "NGN", 7, 5000, "No universal retail maximum; share price and broker rules apply", 8, "-10-25%"));
        assets.add(new InvestmentOption("Nigerian Exchange-traded funds(ETFs)", "NGN", 6, 5000, "No universal retail maximum; depends on ETF price and broker", 7, "-5-20%"));
        assets.add(new InvestmentOption("Nigerian Real Estate Investment Trust(REIT)", "NGN", 6, 10000, "No universal retail maximum; depends on unit price and broker", 6, "8-18%"));
        assets.add(new InvestmentOption("Nigerian dollar-denominated mutual fund", "USD", 4, 10, "Fund-dependant", 5, "4-9% in USD"));


        return assets;
    }
}
