package com.petsalud.backendpetsalud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos
                        .requestMatchers("/api/usuarios/registro", "/api/login").permitAll()

                        // Expedientes médicos: solo VETERINARIO o ADMIN crean/eliminan; todos autenticados leen
                        .requestMatchers(HttpMethod.POST, "/api/expedientes/**").hasAnyAuthority("VETERINARIO", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/expedientes/**").hasAnyAuthority("VETERINARIO", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/expedientes/**").hasAnyAuthority("CLIENTE", "VETERINARIO", "ADMIN")

                        // Citas: todos agendan/consultan; solo VETERINARIO o ADMIN actualizan estado clínico
                        .requestMatchers(HttpMethod.PUT, "/api/citas/**").hasAnyAuthority("VETERINARIO", "ADMIN")
                        .requestMatchers("/api/citas/**").hasAnyAuthority("CLIENTE", "VETERINARIO", "ADMIN")

                        // Mascotas: solo ADMIN elimina; resto de operaciones permitidas a roles autenticados
                        .requestMatchers(HttpMethod.DELETE, "/api/mascotas/**").hasAuthority("ADMIN")
                        .requestMatchers("/api/mascotas/**").hasAnyAuthority("CLIENTE", "VETERINARIO", "ADMIN")

                        // Ventas: reporte global solo ADMIN; compras e historial individual CLIENTE o ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/ventas").hasAuthority("ADMIN")
                        .requestMatchers("/api/ventas/**").hasAnyAuthority("CLIENTE", "ADMIN")

                        // Rutas administrativas generales
                        .requestMatchers("/api/admin/**").hasAuthority("ADMIN")
                        .requestMatchers("/api/veterinario/**").hasAnyAuthority("VETERINARIO", "ADMIN")
                        .anyRequest().authenticated()
                )
                .userDetailsService(usuarioDetailsService)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .httpBasic(withDefaults());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}