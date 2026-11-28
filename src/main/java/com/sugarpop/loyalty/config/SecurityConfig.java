package com.sugarpop.loyalty.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            @Value("${spring.security.user.name:sugarpop}") String username,
            @Value("${spring.security.user.password:}") String password,
            PasswordEncoder passwordEncoder) {
        String cleanUser = (username == null || username.trim().isEmpty()) ? "sugarpop" : username.trim();
        String cleanPass = (password == null) ? "" : password.trim();

        return new InMemoryUserDetailsManager(
            User.withUsername(cleanUser)
                .password(passwordEncoder.encode(cleanPass))
                .roles("ADMIN", "USER")
                .build()
        );
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/clientes", "/api/clientes/login-cliente", "/api/push/subscribe")
            )
            .authorizeHttpRequests(auth -> auth
                // Permitir preflight CORS (OPTIONS) desde la PWA en Netlify
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Páginas y recursos públicos (incluyendo la PWA de clientes en /)
                .requestMatchers(
                    "/",
                    "/index.html",
                    "/manifest.json",
                    "/sw.js",
                    "/apple-touch-icon.png",
                    "/icon-192.png",
                    "/icon-512.png",
                    "/sugar-icon.svg",
                    "/LogoBlanco.PNG",
                    "/FondoRegistro.jpg",
                    "/assets/**",
                    "/registro",
                    "/images/**",
                    "/css/**",
                    "/js/**",
                    "/favicon.ico"
                ).permitAll()

                // El registro, el login de cliente, la suscripción Push y el QR son públicos para la PWA
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/clientes",
                    "/api/clientes/login-cliente",
                    "/api/push/subscribe"
                ).permitAll()
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/clientes/*/qr",
                    "/api/clientes/*/qr/descargar",
                    "/api/push/public-key"
                ).permitAll()

                // POS y las APIs que utiliza: requieren autenticación del cajero
                .requestMatchers(
                    "/pos",
                    "/api/transacciones/**",
                    "/api/recompensas/**",
                    "/api/clientes/**"
                ).authenticated()

                // Protege también las futuras rutas API por defecto
                .requestMatchers("/api/**").authenticated()

                // Las rutas que no son API y no fueron especificadas quedan públicas
                .anyRequest().permitAll()
            )
            .formLogin(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of(
            "https://*.netlify.app",
            "https://*.vercel.app",
            "http://localhost:*",
            "http://192.168.*:*"
        ));
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
