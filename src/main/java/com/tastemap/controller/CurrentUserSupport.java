package com.tastemap.controller;

import com.tastemap.domain.UserAccount;
import com.tastemap.repository.UserAccountRepository;
import com.tastemap.service.AuthService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CurrentUserSupport {

    private static final String DEMO_EMAIL = "guest@tastemap.kr";

    private final AuthService authService;
    private final UserAccountRepository userAccountRepository;

    public UserAccount user(HttpSession session) {
        return currentUser(session).orElseGet(authService::demoUser);
    }

    public Optional<UserAccount> currentUser(HttpSession session) {
        String userId = (String) session.getAttribute(authService.sessionKey());
        if (userId == null) {
            return Optional.empty();
        }
        Optional<UserAccount> user = userAccountRepository.findById(userId);
        if (user.isEmpty() || DEMO_EMAIL.equals(user.get().getEmail())) {
            session.removeAttribute(authService.sessionKey());
            return Optional.empty();
        }
        return user;
    }

    public void login(HttpSession session, UserAccount user) {
        session.setAttribute(authService.sessionKey(), user.getId());
    }

    public void logout(HttpSession session) {
        session.removeAttribute(authService.sessionKey());
    }
}
