package br.com.forjaflow.shared.adapter.inbound.web;

import br.com.forjaflow.shared.adapter.inbound.web.dto.CreateUserRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateUserCompaniesRequest;
import br.com.forjaflow.shared.application.UserManagementUseCase;
import br.com.forjaflow.shared.application.dto.UserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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
}
