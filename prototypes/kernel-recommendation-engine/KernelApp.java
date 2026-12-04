package com.kernel.recommendation;

import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;

public class KernelApp {
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Kernel Reccomendation Engine Starting.....");

        System.out.print("Enter Profile Name: ");
        String profileName = scanner.nextLine();

        double simBudget;

        while (true) {
            System.out.print("Enter Budget in NGN: ");

            try {
                simBudget = Double.parseDouble(scanner.nextLine());

                if (simBudget <= 0) {
                    System.out.println("Budget must be greater than zero.");
                    continue;
                }

                break;

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a numerical value.");
            }
        }

        System.out.print("Goal: ");
        String goal = scanner.nextLine();

        int riskLimit;

        while (true) {
            System.out.print("Enter Risk Limit (1-10): ");

            try {
                riskLimit = Integer.parseInt(scanner.nextLine());

                if (riskLimit < 1 || riskLimit > 10) {
                    System.out.println("Enter a value between 1 and 10.");
                    continue;
                }

                break;

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter a whole number.");
            }
        }

        int timeHorizon;

        while (true) {
            System.out.print("Enter Time Horizon (1-60 months): ");

            try {
                timeHorizon = Integer.parseInt(scanner.nextLine());

                if (timeHorizon < 1 || timeHorizon > 60) {
                    System.out.println("Time horizon must be between 1 and 60 months.");
                    continue;
                }

                break;

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number.");
            }
        }

        RecommendationProfile profile = new RecommendationProfile(profileName, simBudget, goal, riskLimit, timeHorizon);

        System.out.println("\n===== USER PROFILE =====");
        System.out.println("Profile Name: " + profile.profileName);
        System.out.println("Budget: " + profile.simBudget);
        System.out.println("Goal: " + profile.goal);
        System.out.println("Risk Limit: " + profile.riskLimit);
        System.out.println("Time Horizon: " + profile.timeHorizon + " months");
        scanner.close();

        List<InvestmentOption> assets = InvestmentOptionCatalogue.getInvestmentOptions();

        List<InvestmentOption> filteredAssets = new ArrayList<>();

        for (InvestmentOption asset : assets) {

            if (asset.currency.equals("NGN")
                    && asset.minimumAmount <= profile.simBudget
                    && asset.riskScore <= profile.riskLimit) {

                filteredAssets.add(asset);
            }
        }
        filteredAssets.sort(
                Comparator.comparingInt((InvestmentOption asset) -> asset.returnScore).reversed()
        );

        System.out.println("\n===== KERNEL SIMULATION RESULTS =====");

        if (filteredAssets.isEmpty()) {
            System.out.println("No entries matched the simulation criteria.");
        } else {


            System.out.println("\n--- Matching Entries ---");

            for (int i = 0; i < filteredAssets.size(); i++) {

                InvestmentOption asset = filteredAssets.get(i);

                System.out.println("\nOption #" + (i + 1));
                System.out.println("Name: " + asset.name);
                System.out.println("Currency: " + asset.currency);
                System.out.println("Risk Score: " + asset.riskScore + "/10");
                System.out.println("Return Score: " + asset.returnScore + "/10");
                System.out.println("Expected Annual Return: " + asset.expectedAnnualReturn);
                System.out.println("Minimum Starting Amount: ₦" + asset.minimumAmount);
                System.out.println("Investment Limits: " + asset.investmentLimits);
                System.out.println("Budget Check: PASSED");
                System.out.println("Risk Check: PASSED");
            }
        }


    }
}
