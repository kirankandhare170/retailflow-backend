package com.retailflow;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class Security {
 public record Auth(Long userId, Long tenantId) {}
 private final SecretKey key;
 public Security(@Value("${app.jwt.secret}") String s) { key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8)); }

 public String token(User u) {
  return Jwts.builder().subject(u.id.toString()).claim("tid", u.tenantId).claim("role", u.role)
   .expiration(new Date(System.currentTimeMillis() + 8 * 3600_000L)).signWith(key).compact();
 }
 @Bean BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {

        var jwt = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest q,
                    HttpServletResponse r,
                    FilterChain c
            ) throws ServletException, IOException {

                String h = q.getHeader("Authorization");

                if (h != null && h.startsWith("Bearer ")) {
                    try {
                        Claims cl = Jwts.parser()
                                .verifyWith(key)
                                .build()
                                .parseSignedClaims(h.substring(7))
                                .getPayload();

                        var p = new Auth(
                                Long.valueOf(cl.getSubject()),
                                cl.get("tid", Number.class).longValue()
                        );

                        SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                        p,
                                        null,
                                        List.of(new SimpleGrantedAuthority(
                                                "ROLE_" + cl.get("role")
                                        ))
                                )
                        );

                    } catch (JwtException e) {
                        SecurityContextHolder.clearContext();
                    }
                }

                c.doFilter(q, r);
            }
        };

        return http
                .cors(cors -> cors.configurationSource(request -> {

                    var config = new org.springframework.web.cors.CorsConfiguration();

                    config.setAllowedOrigins(List.of(
                            "https://retailflow-frontend-amber.vercel.app",
                            "http://localhost:5173",
                            "http://127.0.0.1:5173"
                    ));

                    config.setAllowedMethods(List.of(
                            "GET", "POST", "PUT", "PATCH",
                            "DELETE", "OPTIONS"
                    ));

                    config.setAllowedHeaders(List.of("*"));
                    config.setAllowCredentials(true);

                    return config;
                }))

                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(a -> a

                        .requestMatchers("/api/auth/**", "/error").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/products")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.PUT, "/api/products/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.DELETE, "/api/products/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.POST,
                                "/api/customers/**", "/api/suppliers/**",
                                "/api/purchases/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/customers/**", "/api/suppliers/**",
                                "/api/purchases/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/customers/**", "/api/suppliers/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.POST,
                                "/api/inventory/adjustments/**",
                                "/api/inventory/transfers")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.POST,
                                "/api/stores/**", "/api/settings/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/stores/**", "/api/settings/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/stores/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/employees/**")
                        .hasAnyRole("OWNER", "ADMIN", "MANAGER")

                        .requestMatchers(HttpMethod.POST, "/api/employees/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/employees/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/employees/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/employees/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        .anyRequest().authenticated()
                )

                .exceptionHandling(e -> e.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                ))

                .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

}
