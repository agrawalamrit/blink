package com.blink.backend.repository;

import com.blink.backend.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long>
{
    List<Transfer> findAllByExpiresAtBefore(Instant currentTime);
    Optional<Transfer> findByTokenAndExpiresAtAfter(
        String token,
        Instant currentTime
    );

    boolean existsByToken(String token);

    int deleteByExpiresAtBefore(Instant currentTime);
}