package com.fincore.security;

import com.fincore.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    public record RegisterRequest(@NotBlank @Email String email,
                                  @NotBlank @Size(min = 8) String password) {}

    public record LoginRequest(@NotBlank @Email String email,
                               @NotBlank String password) {}

    public record TokenResponse(String token) {}
    public record RegisterResponse(String userId) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest req) {
        String userId = authService.register(req.email(), req.password());
        return ApiResponse.ok(new RegisterResponse(userId));
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        String token = authService.login(req.email(), req.password());
        return ApiResponse.ok(new TokenResponse(token));
    }
}
