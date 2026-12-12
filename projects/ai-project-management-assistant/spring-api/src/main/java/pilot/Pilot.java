package pilot;

import java.time.Instant;
import java.util.Map;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;

@SpringBootApplication
@RestController
public class Pilot {
    public static void main(String[] args) {
        SpringApplication.run(Pilot.class, args);
    }

    private final SecretKey key;

    public Pilot() throws Exception {
        var generator = KeyGenerator.getInstance("HmacSHA256");
        generator.init(256);
        key = generator.generateKey();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/api/auth/login").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/work-items")
                .hasAuthority("SCOPE_plan").anyRequest().authenticated())
            .oauth2ResourceServer(r -> r.jwt(j -> j.decoder(NimbusJwtDecoder.withSecretKey(key).build())))
            .build();
    }

    // Public sandbox identities only. Signing keys expire when the container restarts.
    @PostMapping("/api/auth/login")
    Map<String,String> login(@RequestBody Map<String,String> body) throws Exception {
        boolean admin = "admin@example.com".equals(body.get("email")) && "Admin123!".equals(body.get("password"));
        boolean member = "member@example.com".equals(body.get("email")) && "Member123!".equals(body.get("password"));
        if (!admin && !member) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String name = admin ? "Avery Chen" : "Eli Park";
        var claims = new JWTClaimsSet.Builder().subject(name).claim("scope", admin ? "plan update" : "update")
            .expirationTime(java.util.Date.from(Instant.now().plusSeconds(3600))).build();
        var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        token.sign(new MACSigner(key.getEncoded()));
        return Map.of("name",name,"role",admin ? "Admin" : "Member","token",token.serialize());
    }
}
