package com.fixforward.identity.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.JWKSelector;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

class OAuth2AuthorizationServerConfigTest {

    private final OAuth2AuthorizationServerConfig configuration = new OAuth2AuthorizationServerConfig();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void registersMatchingClientWithOnlyMatchingReadScopeAndShortLivedTokens() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "a-long-test-secret", "", "", "", "");
        RegisteredClient client = repository.findByClientId("matching-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertTrue(client.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.CLIENT_SECRET_BASIC));
        assertEquals(java.util.Set.of("matching.read"), client.getScopes());
        assertEquals(Duration.ofMinutes(5), client.getTokenSettings().getAccessTokenTimeToLive());
        assertTrue(passwordEncoder.matches("a-long-test-secret", client.getClientSecret()));
    }

    @Test
    void registersDedicatedQuotationClientWithOnlyMatchingReadScope() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "matching-secret", "quotation-service", "quotation-secret", "", "");
        RegisteredClient client = repository.findByClientId("quotation-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertEquals(java.util.Set.of("matching.read"), client.getScopes());
        assertTrue(passwordEncoder.matches("quotation-secret", client.getClientSecret()));
    }

    @Test
    void registersBookingClientWithOnlyAcceptedQuotationReadScope() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "matching-secret", "", "", "booking-service", "booking-secret");
        RegisteredClient client = repository.findByClientId("booking-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertTrue(client.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.CLIENT_SECRET_BASIC));
        assertEquals(java.util.Set.of("quotation.accepted.read"), client.getScopes());
        assertEquals(Duration.ofMinutes(5), client.getTokenSettings().getAccessTokenTimeToLive());
        assertTrue(passwordEncoder.matches("booking-secret", client.getClientSecret()));
    }

    @Test
    void rejectsPartiallyConfiguredQuotationCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", "matching-secret", "quotation-service", "", "", ""));
    }

    @Test
    void rejectsPartiallyConfiguredBookingCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", "matching-secret", "", "", "booking-service", ""));
    }

    @Test
    void rejectsMissingMatchingClientCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", " ", "", "", "", ""));
    }

    @Test
    void publishesCustomerAndAuthorizationServerSigningKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair authorizationKeyPair = generator.generateKeyPair();
        KeyPair customerKeyPair = generator.generateKeyPair();

        RSAKey customerKey = new RSAKey.Builder((RSAPublicKey) customerKeyPair.getPublic())
                .privateKey((RSAPrivateKey) customerKeyPair.getPrivate())
                .keyID("customer-key")
                .build();
        String publicKey = Base64.getEncoder().encodeToString(
                authorizationKeyPair.getPublic().getEncoded());
        String privateKey = Base64.getEncoder().encodeToString(
                authorizationKeyPair.getPrivate().getEncoded());

        JWKSelector selector = mock(JWKSelector.class);
        configuration.jwkSource(publicKey, privateKey, "authorization-key", customerKey)
                .get(selector, null);

        org.mockito.ArgumentCaptor<JWKSet> captor =
                org.mockito.ArgumentCaptor.forClass(JWKSet.class);
        verify(selector).select(captor.capture());
        assertEquals(List.of("authorization-key", "customer-key"),
                captor.getValue().getKeys().stream().map(key -> key.getKeyID()).toList());
    }
}