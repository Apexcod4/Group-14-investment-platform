package com.stockwise;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class SeedData {
    @Bean CommandLineRunner seed(AccountRepository accounts,LessonRepository lessons,PasswordEncoder passwords,@Value("${stockwise.admin.email}") String adminEmail,@Value("${stockwise.admin.password}") String adminPassword) {
        return args -> {
            boolean firstRun=accounts.count()==0 && lessons.count()==0;
            if(!adminEmail.isBlank() && accounts.findByEmail(ApiController.normalize(adminEmail)).isEmpty()) {
                if(adminPassword.length()<12) throw new IllegalArgumentException("ADMIN_PASSWORD must be at least 12 characters.");
                ApiController.validatePassword(adminPassword);
                var a=new Account(); a.name="Workspace administrator"; a.email=ApiController.normalize(adminEmail); a.passwordHash=passwords.encode(adminPassword); a.role="ADMIN"; accounts.save(a);
            }
            if(firstRun) {
                add(lessons,"Understanding bulls and bears","Market basics",4,"Learn the language behind rising and falling markets.","A bullish outlook means expecting prices to rise. A bearish outlook means expecting prices to fall. These describe expectations, not guaranteed outcomes.\n\nMarkets respond to company earnings, interest rates, economic conditions and investor sentiment. A single signal rarely captures the full picture.\n\nCompare multiple sources, understand the timeframe of an analysis, and consider what evidence could change your view. No prediction removes the possibility of a loss.");
                add(lessons,"Risk starts with your own situation","Risk & planning",5,"Connect your time horizon and financial cushion to your investing plan.","Before investing, consider essential expenses, debt obligations and emergency savings. Money you need soon has less time to recover from a market decline.\n\nRisk tolerance is your comfort with uncertainty. Risk capacity is your financial ability to absorb losses. A questionnaire gives only a rough educational starting point.\n\nReview your plan when your income, responsibilities or goals change. Our risk quiz is illustrative and does not select suitable investments for you.");
                add(lessons,"Building a diversified portfolio","Investing habits",6,"Understand why spreading exposure can help manage concentration risk.","Diversification spreads exposure across different investments. Holding several companies in the same industry may still leave you exposed to similar risks.\n\nConsider asset classes, regions, sectors and fees. Diversification can reduce some risks, but cannot guarantee returns or prevent every loss.\n\nReview concentration periodically. Avoid buying an asset solely because a short-term forecast appears positive.");
                add(lessons,"Reading a stock forecast thoughtfully","Research skills",5,"Ask better questions before acting on a bullish or bearish signal.","First ask what period the forecast covers and which information it uses. A daily signal and a multi-year outlook answer different questions.\n\nLook for assumptions, historical testing, uncertainty and trading costs. Past performance may not continue, and models can fail when market conditions change.\n\nUse analysis to support research. Compare it with company fundamentals and your own financial circumstances before deciding what to do.");
            }
        };
    }
    private void add(LessonRepository repo,String title,String category,int minutes,String summary,String content) { var a=new Lesson(); a.title=title;a.category=category;a.minutes=minutes;a.summary=summary;a.content=content;repo.save(a); }
}