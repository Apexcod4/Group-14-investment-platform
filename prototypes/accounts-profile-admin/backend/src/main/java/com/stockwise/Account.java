package com.stockwise;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity
@Table(name="accounts")
public class Account {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, unique=true, length=254) public String email;
    @Column(nullable=false, length=100) public String name;
    @Column(nullable=false) public String passwordHash;
    @Column(nullable=false) public String role="USER";
    public boolean enabled=true;
    public String experience="BEGINNER";
    public String currency="USD";
    public BigDecimal budget=BigDecimal.ZERO;
    public BigDecimal targetAmount=BigDecimal.ZERO;
    public Integer horizonMonths=12;
    public String goal="Build long-term wealth";
    public String riskProfile;
    public Integer riskScore;
    public Integer failedLogins=0;
    public Instant lockedUntil;
    public Instant createdAt=Instant.now();
}