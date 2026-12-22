package br.com.triagem.portal;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SegurancaConfig {

    @Bean
    SecurityFilterChain filtroDeSeguranca(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers("/estilo.css", "/actuator/health/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/login")
                        .defaultSuccessUrl("/chamados", true)
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?saiu"))
                .build();
    }

    @Bean
    PasswordEncoder codificadorDeSenha() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(PortalProperties propriedades, PasswordEncoder codificador) {
        return new InMemoryUserDetailsManager(User
                .withUsername(propriedades.usuario())
                .password(codificador.encode(propriedades.senha()))
                .roles("OPERADOR")
                .build());
    }
}
