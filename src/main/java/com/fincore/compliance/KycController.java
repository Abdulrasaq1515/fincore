package com.fincore.compliance;

import com.fincore.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/kyc")
@RequiredArgsConstructor
public class KycController {

    private final KycService kycService;

    @GetMapping("/me")
    public ApiResponse<KycTier> myTier(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(kycService.getTier(userId));
    }

    @PostMapping("/{userId}/upgrade")
    @Secured("ROLE_ADMIN")
    public ApiResponse<String> upgrade(@PathVariable String userId, @RequestParam KycTier tier) {
        kycService.upgradeTier(userId, tier);
        return ApiResponse.ok("Tier upgraded to " + tier);
    }
}
