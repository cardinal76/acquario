package it.acquario.api.sicurezza;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Tutto chiede il login, tranne lo stato di salute. Ogni utente vede solo i
 * suoi acquari e i suoi pesci: il proprietario e' il {@code sub} del token.
 */
@Configuration
@EnableConfigurationProperties(ProprietaKeycloak.class)
public class ConfigurazioneSicurezza {

    @Bean
    SecurityFilterChain catenaDiSicurezza(HttpSecurity http) throws Exception {
        return http
                // API con token e senza cookie: il CSRF non ha niente da proteggere.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        r ->
                                r.requestMatchers("/actuator/health")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .oauth2ResourceServer(r -> r.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    JwtDecoder decodificatoreJwt(ProprietaKeycloak keycloak) {
        NimbusJwtDecoder decodificatore =
                NimbusJwtDecoder.withJwkSetUri(keycloak.jwksUri()).build();
        decodificatore.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(keycloak.issuer()),
                        clientAutorizzato(keycloak.clientId())));
        return decodificatore;
    }

    /** Un token emesso per un'altra app dello stesso realm qui non vale. */
    static OAuth2TokenValidator<Jwt> clientAutorizzato(String clientId) {
        OAuth2Error errore =
                new OAuth2Error("invalid_token", "Token emesso per un altro client", null);
        return jwt ->
                clientId.equals(jwt.getClaimAsString("azp"))
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(errore);
    }
}
