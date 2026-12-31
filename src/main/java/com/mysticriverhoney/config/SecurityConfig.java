package com.mysticriverhoney.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * SECURITY CONFIGURATION
 * =====================================================
 *
 * Responsavel pela autenticacao do sistema.
 *
 * REGRAS:
 *
 * - Todas as paginas internas exigem login.
 * - A pagina Login e publica.
 * - CSS e logotipo podem carregar sem login.
 * - Logout encerra a sessao.
 * - Credenciais configuradas externamente.
 *
 * Nesta versao existe apenas um usuario.
 */
@Configuration
public class SecurityConfig {

    /*
     * =====================================================
     * PASSWORD ENCODER
     * =====================================================
     */
    @Bean
    public PasswordEncoder passwordEncoder() {

        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    /*
     * =====================================================
     * USER DETAILS
     * =====================================================
     *
     * Credenciais recebidas por configuracao.
     *
     * Nao armazenamos senhas no codigo.
     */
    @Bean
    public UserDetailsService userDetailsService(
            @Value("${mystic.security.username}") String username,
            @Value("${mystic.security.password}") String password,
            PasswordEncoder passwordEncoder) {

        UserDetails george = User
                .withUsername(username)
                .password(passwordEncoder.encode(password))
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(george);
    }

    /*
     * =====================================================
     * SECURITY FILTER CHAIN
     * =====================================================
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(authorize -> authorize

                /*
                 * Recursos publicos.
                 *
                 * style.css e Logo.png ficam diretamente
                 * dentro de src/main/resources/static.
                 *
                 * Por isso suas URLs nao incluem /static.
                 */
                .requestMatchers(
                        "/login",
                        "/style.css",
                        "/Logo.png",
                        "/css/**",
                        "/images/**",
                        "/favicon.ico"
                ).permitAll()

                /*
                 * Todas as demais rotas exigem login.
                 */
                .anyRequest().authenticated()
            )

            /*
             * Pagina de login personalizada.
             */
            .formLogin(form -> form
                    .loginPage("/login")
                    .loginProcessingUrl("/login")
                    .defaultSuccessUrl("/", true)
                    .failureUrl("/login?error")
                    .permitAll()
            )

            /*
             * Logout.
             */
            .logout(logout -> logout
                    .logoutUrl("/logout")
                    .logoutSuccessUrl("/login?logout")
                    .invalidateHttpSession(true)
                    .deleteCookies("JSESSIONID")
                    .permitAll()
            );

        return http.build();
    }
}