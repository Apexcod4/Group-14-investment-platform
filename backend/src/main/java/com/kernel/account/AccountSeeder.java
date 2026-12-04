package com.kernel.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * On start-up: creates the first administrator when ADMIN_EMAIL and ADMIN_PASSWORD are set, and
 * fills an empty learning hub with four starter lessons. There is no default admin password, and an
 * existing member is never promoted.
 */
@Component
@Order(3)
public class AccountSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AccountSeeder.class);

    private final UserAccountRepository users;
    private final LessonRepository lessons;
    private final PasswordEncoder passwords;
    private final String adminEmail;
    private final String adminPassword;

    public AccountSeeder(UserAccountRepository users, LessonRepository lessons, PasswordEncoder passwords,
                         @Value("${kernel.admin.email:}") String adminEmail,
                         @Value("${kernel.admin.password:}") String adminPassword) {
        this.users = users;
        this.lessons = lessons;
        this.passwords = passwords;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        createAdminIfConfigured();
        seedLessonsIfEmpty();
    }

    private void createAdminIfConfigured() {
        if (adminEmail.isBlank()) {
            return;
        }
        String email = AccountService.normalize(adminEmail);
        if (users.findByEmail(email).isPresent()) {
            return;
        }
        if (adminPassword.length() < 12) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters.");
        }
        AccountService.requireHashablePassword(adminPassword);
        users.save(UserAccount.admin("Workspace administrator", email, passwords.encode(adminPassword)));
        log.info("Created the administrator account {}", email);
    }

    private void seedLessonsIfEmpty() {
        if (lessons.count() > 0) {
            return;
        }
        lessons.save(new Lesson("Understanding bulls and bears", "Market basics", "Learn the language behind rising and falling markets.",
                "A bullish outlook means expecting prices to rise. A bearish outlook means expecting prices to fall. These describe expectations, not guaranteed outcomes.\n\n"
                        + "Markets respond to company earnings, interest rates, economic conditions and investor sentiment. A single signal rarely captures the full picture.\n\n"
                        + "Compare multiple sources, understand the timeframe of an analysis, and consider what evidence could change your view. No prediction removes the possibility of a loss.",
                4, true));
        lessons.save(new Lesson("Risk starts with your own situation", "Risk & planning", "Connect your time horizon and financial cushion to your investing plan.",
                "Before investing, consider essential expenses, debt obligations and emergency savings. Money you need soon has less time to recover from a market decline.\n\n"
                        + "Risk tolerance is your comfort with uncertainty. Risk capacity is your financial ability to absorb losses. A questionnaire gives only a rough educational starting point.\n\n"
                        + "Review your plan when your income, responsibilities or goals change. Our risk quiz is illustrative and does not select suitable investments for you.",
                5, true));
        lessons.save(new Lesson("Building a diversified portfolio", "Investing habits", "Understand why spreading exposure can help manage concentration risk.",
                "Diversification spreads exposure across different investments. Holding several companies in the same industry may still leave you exposed to similar risks.\n\n"
                        + "Consider asset classes, regions, sectors and fees. Diversification can reduce some risks, but cannot guarantee returns or prevent every loss.\n\n"
                        + "Review concentration periodically. Avoid buying an asset solely because a short-term forecast appears positive.",
                6, true));
        lessons.save(new Lesson("Reading a stock forecast thoughtfully", "Research skills", "Ask better questions before acting on a bullish or bearish signal.",
                "First ask what period the forecast covers and which information it uses. A daily signal and a multi-year outlook answer different questions.\n\n"
                        + "Look for assumptions, historical testing, uncertainty and trading costs. Past performance may not continue, and models can fail when market conditions change.\n\n"
                        + "Use analysis to support research. Compare it with company fundamentals and your own financial circumstances before deciding what to do.",
                5, true));
        log.info("Seeded {} starter lessons", lessons.count());
    }
}
