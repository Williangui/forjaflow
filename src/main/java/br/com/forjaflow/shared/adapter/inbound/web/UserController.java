package br.com.forjaflow.shared.adapter.inbound.web;

import br.com.forjaflow.shared.adapter.inbound.web.dto.CreateUserRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateProfileRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateUserCompaniesRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateUserRoleRequest;
import br.com.forjaflow.shared.application.UserManagementUseCase;
import br.com.forjaflow.shared.application.dto.UserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserManagementUseCase users;

    @GetMapping
    public List<UserView> list() {
        return users.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody CreateUserRequest request) {
        return users.create(request);
    }

    @PutMapping("/{id}/companies")
    public UserView updateCompanies(@PathVariable java.util.UUID id,
                                    @Valid @RequestBody UpdateUserCompaniesRequest request) {
        return users.updateCompanies(id, request);
    }

    @PutMapping("/{id}/role")
    public UserView updateRole(@PathVariable java.util.UUID id,
                               @Valid @RequestBody UpdateUserRoleRequest request) {
        return users.updateRole(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable java.util.UUID id) {
        users.delete(id);
    }

    @GetMapping("/me")
    public UserView getProfile(@AuthenticationPrincipal Jwt jwt) {
        return users.getProfile(jwt.getSubject());
    }

    @PatchMapping("/me")
    public UserView updateProfile(@AuthenticationPrincipal Jwt jwt,
                                  @Valid @RequestBody UpdateProfileRequest request) {
        return users.updateProfile(jwt.getSubject(), request);
    }
}
