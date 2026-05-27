package com.tastemap.repository;

import com.tastemap.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
    Optional<UserAccount> findByEmail(String email);
    Optional<UserAccount> findByLoginId(String loginId);
    Optional<UserAccount> findByNicknameAndEmail(String nickname, String email);
    Optional<UserAccount> findByLoginIdAndEmail(String loginId, String email);
}
