package it.acquario.api.sicurezza;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("acquario.keycloak")
@Validated
public record ProprietaKeycloak(
        @NotBlank String issuer, @NotBlank String jwksUri, @NotBlank String clientId) {}
