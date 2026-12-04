package com.stockwise;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/api")
public class ApiController {
    private final AccountRepository accounts;
    private final LessonRepository lessons;
    private final PasswordEncoder passwords;
    private final HttpSessionSecurityContextRepository contexts;
    private final String dummyHash;
    ApiController(AccountRepository accounts,LessonRepository lessons,PasswordEncoder passwords,HttpSessionSecurityContextRepository contexts) {
        this.accounts=accounts; this.lessons=lessons; this.passwords=passwords; this.contexts=contexts;
        this.dummyHash=passwords.encode(UUID.randomUUID().toString());
    }
    public record Registration(@NotBlank @Size(max=100) String name,@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=12,max=72) String password) { @Override public String toString() { return "Credentials[redacted]"; } }
    public record Login(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=72) String password) { @Override public String toString() { return "Credentials[redacted]"; } }
    public record Profile(@NotBlank @Size(max=100) String name,@NotNull @Pattern(regexp="BEGINNER|INTERMEDIATE|EXPERIENCED") String experience,@NotNull @Pattern(regexp="USD|NGN|GBP|EUR") String currency) {}
    public record Goals(@NotNull @DecimalMin("0.01") @DecimalMax("999999999999.99") @Digits(integer=12,fraction=2) BigDecimal budget,@NotNull @DecimalMin("0.01") @DecimalMax("999999999999.99") @Digits(integer=12,fraction=2) BigDecimal targetAmount,@NotNull @Min(1) @Max(600) Integer horizonMonths,@NotBlank @Size(max=200) String goal) {}
    public record Answers(@NotNull @Size(min=5,max=5) List<@NotNull @Min(0) @Max(3) Integer> answers) {}
    public record Status(@NotNull Boolean enabled) {}
    public record LessonInput(@NotBlank @Size(max=160) String title,@NotBlank @Size(max=60) String category,@NotBlank @Size(max=500) String summary,@NotBlank @Size(max=12000) String content,@Min(1) @Max(120) int minutes,boolean published) {}
    public record Question(String text,List<String> options) {}
    private static final List<Question> QUESTIONS=List.of(
        new Question("When will you need the money you invest?",List.of("Within a year","1–3 years","3–7 years","More than 7 years")),
        new Question("Your investment falls 20%. What would you most likely do?",List.of("Sell all of it","Sell some of it","Hold and review my plan","Consider buying more after reviewing the risks")),
        new Question("How much investing experience do you have?",List.of("None yet","Basic knowledge","Some practical experience","Extensive practical experience")),
        new Question("How stable are your finances outside your investments?",List.of("I may need this money for essentials","My emergency savings are limited","I have stable income and emergency savings","I have a substantial financial cushion")),
        new Question("Which outcome best matches your comfort level?",List.of("Preserving capital, with lower potential returns","Small fluctuations for modest potential growth","Meaningful fluctuations for potential growth","Large fluctuations and possible losses for higher potential growth")));
    @GetMapping("/health") Map<String,String> health() { return Map.of("status","ok"); }
    @GetMapping("/auth/csrf") Map<String,String> csrf(CsrfToken token) { return Map.of("token",token.getToken(),"headerName",token.getHeaderName()); }
    @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED)
    Map<String,Object> register(@Valid @RequestBody Registration data,HttpServletRequest req,HttpServletResponse res) {
        String email=normalize(data.email());
        if(accounts.findByEmail(email).isPresent()) throw problem(409,"An account with this email already exists.");
        validatePassword(data.password());
        var a=new Account(); a.name=data.name().strip(); a.email=email; a.passwordHash=passwords.encode(data.password());
        accounts.saveAndFlush(a); signIn(a,req,res); return view(a);
    }
    @PostMapping("/auth/login")
    Map<String,Object> login(@Valid @RequestBody Login data,HttpServletRequest req,HttpServletResponse res) {
        var found=accounts.findByEmail(normalize(data.email()));
        boolean matched=passwords.matches(data.password(),found.map(a->a.passwordHash).orElse(dummyHash));
        if(found.isEmpty()) throw problem(401,"Email or password is incorrect, or sign-in is temporarily unavailable.");
        var a=found.get();
        if(!a.enabled || (a.lockedUntil!=null && a.lockedUntil.isAfter(Instant.now()))) throw problem(401,"Email or password is incorrect, or sign-in is temporarily unavailable.");
        if(!matched) {
            a.failedLogins++;
            if(a.failedLogins>=5) { a.lockedUntil=Instant.now().plusSeconds(900); a.failedLogins=0; }
            accounts.save(a); throw problem(401,"Email or password is incorrect, or sign-in is temporarily unavailable.");
        }
        a.failedLogins=0; a.lockedUntil=null; accounts.save(a); signIn(a,req,res); return view(a);
    }
    @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest req) { var s=req.getSession(false); if(s!=null)s.invalidate(); SecurityContextHolder.clearContext(); }
    @GetMapping("/me") Map<String,Object> me(Authentication auth) { return view(current(auth)); }
    @PutMapping("/me/profile") Map<String,Object> profile(Authentication auth,@Valid @RequestBody Profile data) {
        var a=current(auth); a.name=data.name().strip(); a.experience=data.experience(); a.currency=data.currency(); return view(accounts.save(a));
    }
    @PutMapping("/me/goals") Map<String,Object> goals(Authentication auth,@Valid @RequestBody Goals data) {
        var a=current(auth); a.budget=data.budget(); a.targetAmount=data.targetAmount(); a.horizonMonths=data.horizonMonths(); a.goal=data.goal().strip(); return view(accounts.save(a));
    }
    @GetMapping("/risk/questions") List<Question> questions() { return QUESTIONS; }
    @PostMapping("/me/risk") Map<String,Object> risk(Authentication auth,@Valid @RequestBody Answers data) {
        int score=data.answers().stream().mapToInt(Integer::intValue).sum(); var a=current(auth);
        a.riskScore=score; a.riskProfile=score<=5?"CONSERVATIVE":score<=10?"MODERATE":"GROWTH"; return view(accounts.save(a));
    }
    @GetMapping("/lessons") List<Lesson> lessons() { return lessons.findByPublishedTrueOrderByIdAsc(); }
    @GetMapping("/admin/users") List<Map<String,Object>> users() { return accounts.findAll().stream().map(this::view).toList(); }
    @PatchMapping("/admin/users/{id}") Map<String,Object> status(Authentication auth,@PathVariable Long id,@Valid @RequestBody Status data) {
        var a=accounts.findById(id).orElseThrow(()->problem(404,"Account not found."));
        if(a.id.equals(current(auth).id) || "ADMIN".equals(a.role)) throw problem(400,"Administrator accounts cannot be disabled here.");
        a.enabled=data.enabled(); return view(accounts.save(a));
    }
    @GetMapping("/admin/lessons") List<Lesson> allLessons() { return lessons.findAll(); }
    @PostMapping("/admin/lessons") @ResponseStatus(HttpStatus.CREATED) Lesson createLesson(@Valid @RequestBody LessonInput input) { return saveLesson(new Lesson(),input); }
    @PutMapping("/admin/lessons/{id}") Lesson editLesson(@PathVariable Long id,@Valid @RequestBody LessonInput input) {
        return saveLesson(lessons.findById(id).orElseThrow(()->problem(404,"Lesson not found.")),input);
    }
    @DeleteMapping("/admin/lessons/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void deleteLesson(@PathVariable Long id) {
        var lesson=lessons.findById(id).orElseThrow(()->problem(404,"Lesson not found.")); lessons.delete(lesson);
    }
    private Lesson saveLesson(Lesson a,LessonInput i) { a.title=i.title().strip(); a.category=i.category().strip(); a.summary=i.summary().strip(); a.content=i.content().strip(); a.minutes=i.minutes(); a.published=i.published(); return lessons.save(a); }
    private Account current(Authentication auth) { return accounts.findByEmail(auth.getName()).orElseThrow(()->problem(401,"Please sign in again.")); }
    private void signIn(Account a,HttpServletRequest req,HttpServletResponse res) {
        req.getSession(true); req.changeSessionId();
        var auth=UsernamePasswordAuthenticationToken.authenticated(a.email,null,List.of(new SimpleGrantedAuthority("ROLE_"+a.role)));
        var context=SecurityContextHolder.createEmptyContext(); context.setAuthentication(auth); SecurityContextHolder.setContext(context); contexts.saveContext(context,req,res);
    }
    private Map<String,Object> view(Account a) {
        Map<String,Object> v=new LinkedHashMap<>(); v.put("id",a.id); v.put("name",a.name); v.put("email",a.email); v.put("role",a.role); v.put("enabled",a.enabled); v.put("experience",a.experience); v.put("currency",a.currency); v.put("budget",a.budget); v.put("targetAmount",a.targetAmount); v.put("horizonMonths",a.horizonMonths); v.put("goal",a.goal); v.put("riskProfile",a.riskProfile); v.put("riskScore",a.riskScore); v.put("createdAt",a.createdAt); return v;
    }
    static void validatePassword(String password) { if(password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw problem(400,"Password must be at most 72 UTF-8 bytes."); }
    static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    static ResponseStatusException problem(int code,String message) { return new ResponseStatusException(HttpStatus.valueOf(code),message); }
}