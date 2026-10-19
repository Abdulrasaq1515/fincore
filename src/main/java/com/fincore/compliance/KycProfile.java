package com.fincore.compliance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "kyc_profiles")
@Getter
@NoArgsConstructor
public class KycProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private KycTier tier = KycTier.TIER_1;

    public KycProfile(String userId) {
        this.userId = userId;
    }

    public void upgradeTier(KycTier newTier) {
        if (newTier.ordinal() <= this.tier.ordinal())
            throw new IllegalArgumentException("Can only upgrade to a higher tier");
        this.tier = newTier;
    }
}
