package com.ibeonennada.nada.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dh_login_id", nullable = false, unique = true, length = 100)
    private String dhLoginId;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(length = 255)
    private String email;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected User() {}

    public User(String dhLoginId, String passwordHash, String email) {
        this.dhLoginId = dhLoginId;
        this.passwordHash = passwordHash;
        this.email = email;
    }

    /** 이메일 알림을 끄려면 null을 넘긴다. */
    public void changeEmail(String email) { this.email = email; }

    public Long getId() { return id; }
    public String getDhLoginId() { return dhLoginId; }
    public String getPasswordHash() { return passwordHash; }
    public String getEmail() { return email; }
    public Instant getCreatedAt() { return createdAt; }
}
