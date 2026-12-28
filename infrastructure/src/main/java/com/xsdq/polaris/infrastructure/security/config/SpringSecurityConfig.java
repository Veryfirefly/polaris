package com.xsdq.polaris.infrastructure.security.config;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.identity.port.PasswordEncryptor;
import com.xsdq.polaris.application.identity.service.AuthAppService;
import com.xsdq.polaris.application.identity.service.AuthorizationAppService;
import com.xsdq.polaris.infrastructure.security.DatabaseDecisionAuthorizationManager;
import com.xsdq.polaris.infrastructure.security.DefaultAccessDeniedHandler;
import com.xsdq.polaris.infrastructure.security.DefaultAuthenticationEntryPoint;
import com.xsdq.polaris.infrastructure.security.DefaultLogoutSuccessHandler;
import com.xsdq.polaris.infrastructure.security.JwtTokenAuthenticationFilter;
import com.xsdq.polaris.infrastructure.security.LoginDeniedException;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetailsService;
import com.xsdq.polaris.infrastructure.security.TokenManager;
import com.xsdq.polaris.infrastructure.security.autoconfigure.PolarisSecurityProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SpringSecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public PasswordEncryptor passwordEncryptor(PasswordEncoder passwordEncoder) {
    return passwordEncoder::encode;
  }

  @Bean
  public UserDetailsService userDetailsService(AuthAppService authAppService) {
    return new PolarisUserDetailsService(authAppService);
  }

  @Bean
  public JwtTokenAuthenticationFilter authenticationFilter(TokenManager tokenManager) {
    return new JwtTokenAuthenticationFilter(tokenManager);
  }

  @Bean
  public LogoutSuccessHandler logoutSuccessHandler(TokenManager tokenManager, ObjectMapper objectMapper) {
    return new DefaultLogoutSuccessHandler(tokenManager, objectMapper);
  }

  @Bean
  public AuthenticationEntryPoint authenticationEntryPoint(ObjectMapper objectMapper) {
    return new DefaultAuthenticationEntryPoint(objectMapper);
  }

  @Bean
  public AccessDeniedHandler accessDeniedHandler(ObjectMapper objectMapper) {
    return new DefaultAccessDeniedHandler(objectMapper);
  }

  @Bean
  public DaoAuthenticationProvider loginProvider(UserDetailsService users, PasswordEncoder encoder) {
    var provider = new DaoAuthenticationProvider(users);
    provider.setPasswordEncoder(encoder);
    // 将账号状态检查一并移到密码校验后，避免错误密码暴露冻结或授权状态。
    var statusChecks = new AccountStatusUserDetailsChecker();
    provider.setPreAuthenticationChecks(user -> {});
    provider.setPostAuthenticationChecks(user -> {
      if (user instanceof PolarisUserDetails details && details.getLoginRestriction() != null) {
        throw new LoginDeniedException(details.getLoginRestriction());
      }
      statusChecks.check(user);
    });
    return provider;
  }

  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
      throws Exception {
    return config.getAuthenticationManager();
  }

  @Bean
  public AuthorizationManager<RequestAuthorizationContext> dynamicDecisionAuthorizationManager(
      AuthorizationAppService authorizationAppService) {
    return new DatabaseDecisionAuthorizationManager(authorizationAppService);
  }

  @Bean
  public SecurityFilterChain securityWebFilterChain(
      HttpSecurity http,
      JwtTokenAuthenticationFilter authenticationFilter,
      LogoutSuccessHandler logoutSuccessHandler,
      AuthenticationEntryPoint authenticationEntryPoint,
      AccessDeniedHandler accessDeniedHandler,
      AuthorizationManager<RequestAuthorizationContext> authorizationManager,
      PolarisSecurityProperties securityProps)
      throws Exception {
    return http.csrf(AbstractHttpConfigurer::disable)
        .cors(configurer -> configurer.configurationSource(corsConfigurationSource()))
        .sessionManagement(
            configurer -> configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            registry ->
                registry
                    .requestMatchers(securityProps.whitelistUrls())
                    .permitAll()
                    .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/user", "/api/auth/menus")
                    .authenticated()
                    .anyRequest()
                    .access(authorizationManager))
        .exceptionHandling(
            configurer ->
                configurer
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler))
        .logout(
            configurer ->
                configurer
                    .logoutRequestMatcher(securityProps.logoutRequestMatcher())
                    .logoutSuccessHandler(logoutSuccessHandler)
                    .clearAuthentication(false))
        .addFilterBefore(authenticationFilter, LogoutFilter.class)
        .build();
  }

  protected CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowCredentials(false);
    configuration.setAllowedOriginPatterns(List.of("*"));
    configuration.addAllowedOrigin("*");
    configuration.addAllowedHeader("*");
    configuration.addAllowedMethod("*");

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);

    return source;
  }
}
