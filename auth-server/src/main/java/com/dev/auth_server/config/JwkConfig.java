package com.dev.auth_server.config;

import java.io.InputStream;
import java.security.KeyStore;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

@Configuration
public class JwkConfig {

    private static final String KEY_ALIAS = "auth-signing";   // same as -alias in the keytool command

    @Bean
    public JWKSource<SecurityContext> jwkSource(@Value("${SIGNING_KEYSTORE_PATH}") Resource keystoreFile,
                                                @Value("${SIGNING_KEYSTORE_PASSWORD}") String password) throws Exception {
        // 1. open the .p12 file with its password
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (InputStream in = keystoreFile.getInputStream()) {
            keyStore.load(in, password.toCharArray());
        }

        // 2. take out both halves of the key pair
        RSAPrivateKey privateKey = (RSAPrivateKey) keyStore.getKey(KEY_ALIAS, password.toCharArray());
        RSAPublicKey publicKey = (RSAPublicKey) keyStore.getCertificate(KEY_ALIAS).getPublicKey();

        // 3. wrap them in the format Spring Authorization Server uses, with a fixed key id
        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID("auth-signing-key-1")   // written into every token's header as "kid"
                .build();

        // 4. hand it to Spring: signs with the private part, publishes only the public part at /oauth2/jwks
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }
}