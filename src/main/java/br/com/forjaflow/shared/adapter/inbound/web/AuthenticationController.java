package br.com.forjaflow.shared.adapter.inbound.web;

import br.com.forjaflow.shared.application.AuthenticationUseCase;
import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.adapter.inbound.web.dto.LoginRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.LoginResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    private final AuthenticationUseCase authentication;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AuthenticatedUser user = authentication.authenticate(
                request.username(), request.password());
        return new LoginResponse(user.accessToken(), "Bearer", user.expiresAt(),
                user.username(), user.displayName(), user.role(), user.companyId());
    }
}
