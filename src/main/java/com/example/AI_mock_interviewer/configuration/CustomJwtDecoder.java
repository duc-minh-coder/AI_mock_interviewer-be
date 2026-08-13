package com.example.AI_mock_interviewer.configuration;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.text.ParseException;
import java.time.Duration;
import java.util.Objects;

@Slf4j
@Component
public class CustomJwtDecoder implements JwtDecoder {
    @Value("${app.jwt.signerKey}")
    private String SIGNER_KEY;

//    @Value("${spring.security.oauth2.client.provider.google.jwk-set-uri}")
//    private String googleJwkSetUri;
    //
//    @Value("${spring.security.oauth2.client.provider.google.issuer-uri}")
//    private String googleIssuerUri;

    private NimbusJwtDecoder nimbusJwtDecoder = null;

    @PostConstruct
    public void init() {
        SecretKeySpec secretKeySpec =
                new SecretKeySpec(SIGNER_KEY.getBytes(), "HmacSHA512");

        nimbusJwtDecoder = NimbusJwtDecoder
                .withSecretKey(secretKeySpec)
                .macAlgorithm(MacAlgorithm.HS512)
                .build();
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        return nimbusJwtDecoder.decode(token);
    }
}
