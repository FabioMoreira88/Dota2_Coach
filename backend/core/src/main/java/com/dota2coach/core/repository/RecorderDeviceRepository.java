package com.dota2coach.core.repository;

import com.dota2coach.core.model.RecorderDevice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecorderDeviceRepository extends JpaRepository<RecorderDevice, Long> {

    Optional<RecorderDevice> findByTokenHashAndRevokedAtIsNull(String tokenHash);

    List<RecorderDevice> findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(long accountId);

    Optional<RecorderDevice> findByIdAndAccountId(long id, long accountId);
}
