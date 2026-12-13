package com.fixforward.identity.config;

import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.http.SessionCreationPolicy;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "fixforward.oauth2", name = "enabled", havingValue = "true")
public class OAuth2AuthorizationServerConfig {

    @Bean
    @Order(1)
    SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfigurer authorizationServer =
                new OAuth2AuthorizationServerConfigurer();

        http.securityMatcher(authorizationServer.getEndpointsMatcher())
                .with(authorizationServer, Customizer.withDefaults())
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable());

        return http.build();
    }

    @Bean
    RegisteredClientRepository registeredClientRepository(
            PasswordEncoder passwordEncoder,
            @Value("${fixforward.oauth2.matching.client-id}") String clientId,
            @Value("${fixforward.oauth2.matching.client-secret}") String clientSecret,
            @Value("${fixforward.oauth2.quotation.client-id:}") String quotationClientId,
            @Value("${fixforward.oauth2.quotation.client-secret:}") String quotationClientSecret,
            @Value("${fixforward.oauth2.booking.client-id:}") String bookingClientId,
            @Value("${fixforward.oauth2.booking.client-secret:}") String bookingClientSecret) {

        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("Matching OAuth2 client ID and secret must be configured");
        }

        RegisteredClient matchingClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(clientId)
                .clientSecret(passwordEncoder.encode(clientSecret))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .scope("matching.read")
                .clientSettings(ClientSettings.builder().requireAuthorizationConsent(false).build())
                .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(5)).build())
                .build();

        if ((quotationClientId == null || quotationClientId.isBlank())
                != (quotationClientSecret == null || quotationClientSecret.isBlank())) {
            throw new IllegalStateException("Quotation OAuth2 client ID and secret must be configured together");
        }
        if ((bookingClientId == null || bookingClientId.isBlank())
                != (bookingClientSecret == null || bookingClientSecret.isBlank())) {
            throw new IllegalStateException("Booking OAuth2 client ID and secret must be configured together");
        }

        java.util.List<RegisteredClient> clients = new java.util.ArrayList<>();
        clients.add(matchingClient);

        if (quotationClientId != null && !quotationClientId.isBlank()) {
            clients.add(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId(quotationClientId)
                    .clientSecret(passwordEncoder.encode(quotationClientSecret))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .scope("matching.read")
                    .clientSettings(ClientSettings.builder().requireAuthorizationConsent(false).build())
                    .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(5)).build())
                    .build());
        }

        if (bookingClientId != null && !bookingClientId.isBlank()) {
            clients.add(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId(bookingClientId)
                    .clientSecret(passwordEncoder.encode(bookingClientSecret))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .scope("quotation.accepted.read")
                    .clientSettings(ClientSettings.builder().requireAuthorizationConsent(false).build())
                    .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(5)).build())
                    .build());
        }

        return new InMemoryRegisteredClientRepository(clients);
    }

    @Bean
    AuthorizationServerSettings authorizationServerSettings(
            @Value("${fixforward.oauth2.issuer}") String issuer) {
        return AuthorizationServerSettings.builder().issuer(issuer).build();
    }

    @Bean
    JWKSource<SecurityContext> jwkSource(
            @Value("${fixforward.oauth2.signing.public-key-base64}") String publicKeyBase64,
            @Value("${fixforward.oauth2.signing.private-key-base64}") String privateKeyBase64,
            @Value("${fixforward.oauth2.signing.key-id:fixforward-2026-01}") String keyId,
            RSAKey customerRsaKey) throws Exception {

        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(
                new X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)));
        RSAPrivateKey privateKey = (RSAPrivateKey) keyFactory.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateKeyBase64)));

        if (publicKey.getModulus().bitLength() < 2048
                || privateKey.getModulus().bitLength() < 2048) {
            throw new IllegalArgumentException("OAuth2 RSA signing key must be at least 2048 bits");
        }

        RSAKey rsaKey = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(keyId).build();
        JWKSet jwkSet = new JWKSet(java.util.List.of(rsaKey, customerRsaKey));
        return (selector, context) -> selector.select(jwkSet);
    }

    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> jwtTokenCustomizer(
            @Value("${fixforward.oauth2.audience}") String audience) {
        return context -> {
            if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())
                    && AuthorizationGrantType.CLIENT_CREDENTIALS.equals(context.getAuthorizationGrantType())) {
                context.getClaims().audience(List.of(audience));
                context.getClaims().claim("client_id", context.getRegisteredClient().getClientId());
            }
        };
    }
}