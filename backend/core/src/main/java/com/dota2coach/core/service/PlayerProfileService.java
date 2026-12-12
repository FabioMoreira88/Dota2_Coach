package com.dota2coach.core.service;

import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.PlayerProfile;
import com.dota2coach.core.repository.PlayerProfileRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Posição principal que o jogador informou no app. */
@Service
public class PlayerProfileService {

    private final PlayerProfileRepository profiles;
    private final Clock clock;

    public PlayerProfileService(PlayerProfileRepository profiles, Clock clock) {
        this.profiles = profiles;
        this.clock = clock;
    }

    /** Posição informada, ou vazio se o jogador ainda não escolheu. */
    @Transactional(readOnly = true)
    public Optional<Position> position(long accountId) {
        return profiles.findById(accountId).map(PlayerProfile::getPosition);
    }

    @Transactional
    public Position changePosition(long accountId, Position position) {
        PlayerProfile profile = profiles.findById(accountId)
                .orElseGet(() -> new PlayerProfile(accountId, position, clock.instant()));
        profile.changePosition(position, clock.instant());
        profiles.save(profile);
        return position;
    }
}
