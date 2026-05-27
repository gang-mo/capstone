package com.tastemap.service;

import com.tastemap.domain.UserAccount;
import com.tastemap.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String SESSION_USER_ID = "LOGIN_USER_ID";

    private final UserAccountRepository userAccountRepository;
    private final IdGenerator idGenerator;

    @Transactional
    public UserAccount signup(String loginId, String email, String password, String passwordConfirm, String nickname) {
        String normalizedLoginId = normalize(loginId);
        String normalizedEmail = normalize(email);
        if (!password.equals(passwordConfirm)) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }
        userAccountRepository.findByLoginId(normalizedLoginId).ifPresent(user -> {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        });
        userAccountRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        });
        return userAccountRepository.save(new UserAccount(idGenerator.create("user"), normalizedEmail, nickname, password, normalizedLoginId));
    }

    @Transactional(readOnly = true)
    public UserAccount login(String loginId, String password) {
        UserAccount user = userAccountRepository.findByLoginId(normalize(loginId))
                .orElseThrow(() -> new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다."));
        if (!user.getPassword().equals(password)) {
            throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public String findLoginId(String nickname, String email) {
        return userAccountRepository.findByNicknameAndEmail(nickname, normalize(email))
                .map(UserAccount::getLoginId)
                .filter(value -> value != null && !value.isBlank())
                .orElseThrow(() -> new IllegalArgumentException("일치하는 계정 정보가 없습니다."));
    }

    @Transactional
    public void resetPassword(String loginId, String email, String password, String passwordConfirm) {
        if (!password.equals(passwordConfirm)) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }
        UserAccount user = userAccountRepository.findByLoginIdAndEmail(normalize(loginId), normalize(email))
                .orElseThrow(() -> new IllegalArgumentException("일치하는 계정 정보가 없습니다."));
        user.changePassword(password);
    }

    @Transactional
    public UserAccount demoUser() {
        return userAccountRepository.findByEmail("guest@tastemap.kr")
                .orElseGet(() -> userAccountRepository.save(new UserAccount(
                        idGenerator.create("user"),
                        "guest@tastemap.kr",
                        "맛 탐험가",
                        "guest",
                        "guest"
                )));
    }

    public String sessionKey() {
        return SESSION_USER_ID;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}
