package com.kernel.wallet;                       // which folder this file lives in

import jakarta.persistence.*;                    // tools that connect Java to the database

@Entity                                          // "this class is a database table"
@Table(name = "wallets")                         // the table is called "wallets"
public class Wallet {

    @Id                                          // this field is the unique ID of each row
    @GeneratedValue(strategy = GenerationType.IDENTITY) // database numbers them 1, 2, 3 automatically
    private Long id;                             // the wallet's ID number

    private Long userId;                         // which user owns this wallet

    private long balance = 0;                    // money in KOBO (₦1 = 100 kobo). Starts at 0

    public Wallet() {}                           // empty constructor: the database tool needs this

    public Wallet(Long userId) {                 // constructor: lets us write new Wallet(5)
        this.userId = userId;                    // save the user's ID inside this wallet
    }

    public Long getId() { return id; }           // getters: let other code READ the fields
    public Long getUserId() { return userId; }
    public long getBalance() { return balance; }

    public void setBalance(long balance) {       // setter: lets other code CHANGE the balance
        this.balance = balance;
    }
}