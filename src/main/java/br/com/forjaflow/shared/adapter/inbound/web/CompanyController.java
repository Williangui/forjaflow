package br.com.forjaflow.shared.adapter.inbound.web;

import br.com.forjaflow.shared.adapter.inbound.web.dto.CompanyRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.SelectCompanyRequest;
import br.com.forjaflow.shared.application.CompanyAccessUseCase;
import br.com.forjaflow.shared.application.CompanyManagementUseCase;
import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.application.dto.CompanyView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
public class CompanyController {
    private final CompanyManagementUseCase management;
    private final CompanyAccessUseCase access;

    @GetMapping
    public List<CompanyView> list() {
        return management.list();
    }

    @GetMapping("/{id}")
    public CompanyView get(@PathVariable UUID id) {
        return management.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyView create(@Valid @RequestBody CompanyRequest request) {
        return management.create(request);
    }

    @PutMapping("/{id}")
    public CompanyView update(@PathVariable UUID id, @Valid @RequestBody CompanyRequest request) {
        return management.update(id, request);
    }

    @PutMapping(value = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CompanyView updateLogo(@PathVariable UUID id, @RequestPart("file") MultipartFile file)
            throws IOException {
        if (file.isEmpty() || file.getSize() > 5_000_000) {
            throw new IllegalArgumentException("A logo deve ter até 5 MB.");
        }
        return management.updateLogo(id, file.getBytes(), file.getContentType());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        management.delete(id);
    }

    @GetMapping("/available")
    public List<CompanyView> available(JwtAuthenticationToken authentication) {
        return access.availableTo(username(authentication), role(authentication));
    }

    @PostMapping("/select")
    public AuthenticatedUser select(@Valid @RequestBody SelectCompanyRequest request,
                                    JwtAuthenticationToken authentication) {
        return access.select(username(authentication), role(authentication), request.companyId());
    }

    @GetMapping("/current")
    public CompanyView current(JwtAuthenticationToken authentication) {
        String companyId = authentication.getToken().getClaimAsString("companyId");
        UUID id = companyId == null
                ? br.com.forjaflow.shared.config.CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID
                : UUID.fromString(companyId);
        return access.current(id);
    }

    private static String username(JwtAuthenticationToken authentication) {
        return authentication.getToken().getSubject();
    }

    private static String role(JwtAuthenticationToken authentication) {
        return authentication.getToken().getClaimAsString("role");
    }
}
