package com.tastemap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "user_accounts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    private String id;

    @Column(unique = true)
    private String loginId;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String nickname;

    @Column(nullable = false)
    private String password;

    private String profileTypeKey;
    private String profileTypeName;
    private int tasteScore;
    private int vibeScore;
    private int priceScore;
    private int serviceScore;
    private int trustScore;
    private int adventureScore;
    private int socialScore;
    private LocalDateTime createdAt;

    public UserAccount(String id, String email, String nickname, String password) {
        this(id, email, nickname, password, email);
    }

    public UserAccount(String id, String email, String nickname, String password, String loginId) {
        this.id = id;
        this.loginId = loginId;
        this.email = email;
        this.nickname = nickname;
        this.password = password;
        this.createdAt = LocalDateTime.now();
    }

    public void changePassword(String password) {
        this.password = password;
    }

    public void applyProfile(ProfileResult result) {
        this.profileTypeKey = result.type().key();
        this.profileTypeName = result.type().name();
        this.tasteScore = result.scores().taste();
        this.vibeScore = result.scores().vibe();
        this.priceScore = result.scores().price();
        this.serviceScore = result.scores().service();
        this.trustScore = result.scores().trust();
        this.adventureScore = result.scores().adventure();
        this.socialScore = result.scores().social();
    }

    public boolean hasProfile() {
        return profileTypeKey != null && !profileTypeKey.isBlank();
    }
}
