package fr.uco.billetterie.config;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import fr.uco.billetterie.repository.UtilisateurRepository;

@Configuration
public class SecuriteConfig {

    private static final String[] GESTIONNAIRES = {"ORGANISATEUR", "ADMIN"};

    /** API REST : HTTP Basic, sans session. */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/utilisateurs").permitAll()
                        .requestMatchers("/api/evenements/geres", "/api/evenements/*/reservations",
                                "/api/evenements/*/ventes").hasAnyRole(GESTIONNAIRES)
                        .requestMatchers(HttpMethod.GET, "/api/evenements/**", "/api/lieux").permitAll()
                        .requestMatchers("/api/evenements/**", "/api/lieux", "/api/exports/**")
                        .hasAnyRole(GESTIONNAIRES)
                        .anyRequest().authenticated());
        return http.build();
    }

    /** Interface web : formulaire de connexion et session. */
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/", "/evenements/**").permitAll()
                        .requestMatchers("/connexion", "/inscription", "/css/**", "/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/organisateur/**").hasAnyRole(GESTIONNAIRES)
                        .anyRequest().authenticated())
                .formLogin(f -> f.loginPage("/connexion").defaultSuccessUrl("/").permitAll())
                .logout(l -> l.logoutUrl("/deconnexion").logoutSuccessUrl("/"));
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(UtilisateurRepository utilisateurRepository) {
        return saisie -> utilisateurRepository.findByEmail(saisie.trim().toLowerCase(Locale.ROOT))
                .map(u -> User.withUsername(u.getEmail())
                        .password(u.getMotDePasse())
                        .roles(u.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
