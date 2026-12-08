package com.itembay.shop.domain.member.repository;

import com.itembay.shop.domain.member.entity.RefreshToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByMemberId(Long memberId);

    Optional<RefreshToken> findByTokenValue(String tokenValue);

    void deleteByMemberId(Long memberId);
}
