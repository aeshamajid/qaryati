
package com.qaryati.config;

import com.qaryati.user.CustomUserDetailsService;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.config.http.SessionCreationPolicy;
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        // Caches successful BCrypt checks for a short time (see the class comment)
        DaoAuthenticationProvider provider =
                new CachingDaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    // Disable automatic servlet registration because the filter
    // is registered inside the Spring Security filter chain.
    @Bean
    public FilterRegistrationBean<RequestIdFilter> requestIdFilterRegistration(
            RequestIdFilter requestIdFilter) {

        FilterRegistrationBean<RequestIdFilter> registration =
                new FilterRegistrationBean<>(requestIdFilter);

        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authenticationProvider,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            RequestIdFilter requestIdFilter)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .authenticationProvider(authenticationProvider)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Add RequestIdFilter before Basic Authentication
                .addFilterBefore(requestIdFilter, BasicAuthenticationFilter.class)

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/sources",
                                "/api/v1/sources/*"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/governorates",
                                "/api/v1/governorates/*"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/villages",
                                "/api/v1/villages/*"
                        ).permitAll()

                        // Village content is public to read
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/villages/*/**"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/village-names/village/*"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/nearby-places/village/*"
                        ).permitAll()

                        .anyRequest().authenticated()
                )

                .httpBasic(basic ->
                        basic.authenticationEntryPoint(authenticationEntryPoint))

                .exceptionHandling(exceptions ->
                        exceptions.authenticationEntryPoint(authenticationEntryPoint));

        return http.build();
    }
}
