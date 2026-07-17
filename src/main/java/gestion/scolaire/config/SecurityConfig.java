package gestion.scolaire.config;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import gestion.scolaire.util.CustomUserDetailService;
import gestion.scolaire.util.JwtUtil;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailService customUserDetailsService;
    private final JwtUtil jwtUtil;

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            HttpSecurity http,
            PasswordEncoder passwordEncoder) throws Exception {
        AuthenticationManagerBuilder authManagerBuilder = http
                .getSharedObject(AuthenticationManagerBuilder.class);
        authManagerBuilder.userDetailsService(customUserDetailsService)
                .passwordEncoder(passwordEncoder);
        return authManagerBuilder.build();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(cors -> {})
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth

                        // Public: login + Swagger
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(
                                "/api/v3/api-docs/**",
                                "/api/swagger-ui/**",
                                "/api/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/api/medias/*/fichier"
                        ).permitAll()

                        // ADMIN only: gestion des comptes admin (n'est plus public)
                        .requestMatchers("/api/admins/**").hasAuthority("ADMIN")

                        // ADMIN only: paramètres école et seuils d'appréciation
                        .requestMatchers("/api/parametres/**").hasAuthority("ADMIN")

                        // ADMIN + COMPTABLE: finance ; PARENT : lecture de l'etat des paiements
                        // de son/ses enfant(s) uniquement (ownership verifie dans le controleur)
                        .requestMatchers(HttpMethod.POST, "/api/paiements/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.PUT, "/api/paiements/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.DELETE, "/api/paiements/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.GET, "/api/paiements/etudiant/**").hasAnyAuthority("ADMIN", "COMPTABLE", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/paiements/resume/*").hasAnyAuthority("ADMIN", "COMPTABLE", "PARENT")
                        .requestMatchers("/api/paiements/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers("/api/depenses/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers("/api/categories/**").hasAnyAuthority("ADMIN", "COMPTABLE")

                        // Bulletins : mutations reservees a ADMIN/COMPTABLE, lecture ouverte
                        // a l'etudiant concerne / son parent (ownership verifie dans le controleur)
                        .requestMatchers(HttpMethod.POST, "/api/bulletins/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.PUT, "/api/bulletins/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.DELETE, "/api/bulletins/**").hasAnyAuthority("ADMIN", "COMPTABLE")
                        .requestMatchers(HttpMethod.GET, "/api/bulletins/etudiant/**").hasAnyAuthority("ADMIN", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/bulletins/*/pdf").hasAnyAuthority("ADMIN", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/bulletins/*/word").hasAnyAuthority("ADMIN", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/bulletins/*").hasAnyAuthority("ADMIN", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers("/api/bulletins/**").hasAnyAuthority("ADMIN", "COMPTABLE")

                        // ADMIN only: mutations sensibles sur les donnees de base
                        .requestMatchers(HttpMethod.POST, "/api/enseignants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/enseignants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/enseignants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/affectations").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/affectations/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/affectations/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/classes/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/classes/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/classes/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/matieres/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/matieres/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/matieres/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/inscriptions/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/inscriptions/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/inscriptions/**").hasAuthority("ADMIN")
                        // ETUDIANT/PARENT : lecture de leurs propres données (ownership vérifié dans les contrôleurs via AccessGuard)
                        .requestMatchers(HttpMethod.GET, "/api/inscriptions/etudiant/**").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/inscriptions/**").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE")
                        .requestMatchers(HttpMethod.GET, "/api/notes/etudiant/**").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/appels/etudiant/**").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/emplois-du-temps/classe/*").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/seances").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/utilisateurs/parent/*/enfants").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "PARENT")
                        .requestMatchers(HttpMethod.GET, "/api/enseignants").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")
                        .requestMatchers("/api/messages/**").hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE", "ETUDIANT", "PARENT")

                        .requestMatchers(HttpMethod.POST, "/api/etudiants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/etudiants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/etudiants/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/etudiants/*").hasAnyAuthority("ADMIN", "ETUDIANT", "PARENT")
                        .requestMatchers("/api/etudiants/**").hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/parents/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/parents/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/parents/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/parents/*").hasAnyAuthority("ADMIN", "PARENT")
                        .requestMatchers("/api/parents/**").hasAuthority("ADMIN")

                        .requestMatchers("/api/annee-scolaire/**").hasAuthority("ADMIN")
                        .requestMatchers("/api/filieres/**").hasAuthority("ADMIN")
                        .requestMatchers("/api/niveaux/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/emplois-du-temps/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/emplois-du-temps/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/emplois-du-temps/**").hasAuthority("ADMIN")

                        // ADMIN + ENSEIGNANT: tout le reste authentifie
                        // (inclut GET affectations, GET classes, GET emplois, seances, appels, notes)
                        .anyRequest().hasAnyAuthority("ADMIN", "ENSEIGNANT", "COMPTABLE")
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(customUserDetailsService, jwtUtil),
                        UsernamePasswordAuthenticationFilter.class
                )
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(
                Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin")
        );
        configuration.setAllowCredentials(true);
        configuration.setExposedHeaders(Arrays.asList("Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
