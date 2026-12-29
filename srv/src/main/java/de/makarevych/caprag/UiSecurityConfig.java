package de.makarevych.caprag;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Serves the local UI5 assets without a login challenge. OData endpoints stay
 * on the CAP mock-user chain.
 */
@Configuration
public class UiSecurityConfig {

  @Bean
  @Order(1)
  SecurityFilterChain uiStaticResources(HttpSecurity http) throws Exception {
    http.securityMatcher("/", "/index.html", "/admin", "/admin/**", "/chat", "/chat/**")
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
        .csrf(csrf -> csrf.disable());
    return http.build();
  }
}
