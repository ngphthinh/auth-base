package org.ngphthinh.authbase.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private static final String[] DOCS_ENDPOINTS = {
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/v3/api-docs",
    };
    private static final String[] PUBLIC_ENDPOINTS_POST = {
            "/v1/auth/login",
            "/v1/auth/register",
            "/v1/auth/register/**",
            "/v1/auth/refresh-token",
            "/v1/auth/logout",
    };

    private static final String[] PUBLIC_ENDPOINTS_POST_ADDITIONAL = {
            "/v1/auth/reset-password",
            "/v1/auth/forgot-password",

    };

    /**
     *  CÁC ENDPOINT CỦA <b>GUEST</b> BỎ Ở ĐÂY
     */
    private static final String[] PUBLIC_ENDPOINTS_GET = {
            "/v1/movies/**",
            "/v1/schedules/**",
            "/v1/rooms/*/seats",
            "/.well-known/jwks.json",
    };

    private static final String[] PUBLIC_ENDPOINTS_HANDSHAKE = {
            "/api/ws/**", "/api/ws", "/ws/**", "/ws"
    };




    private final CustomJwtDecoder customJwtDecoder;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // allow api to use jwt verification
        http.csrf(AbstractHttpConfigurer::disable);

        http.authorizeHttpRequests(authorize ->
                authorize.requestMatchers(DOCS_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.POST, PUBLIC_ENDPOINTS_POST).permitAll()
                        .requestMatchers(HttpMethod.POST, PUBLIC_ENDPOINTS_POST_ADDITIONAL).permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_ENDPOINTS_GET).permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/bookings/**").hasAuthority("BOOKING_HOLD")
                        .requestMatchers(HttpMethod.POST, "/v1/payments/**").hasAuthority("PAYMENT_CREATE")
                        .requestMatchers(HttpMethod.GET, "/v1/tickets/me").hasAuthority("TICKET_READ_OWN")
                        .requestMatchers(HttpMethod.POST, "/v1/tickets/verify").hasAuthority("TICKET_VERIFY")
                        .requestMatchers("/v1/admin/movies/**").hasAuthority("MOVIE_MANAGE")
                        .requestMatchers("/v1/admin/rooms/**").hasAuthority("ROOM_MANAGE")
                        .requestMatchers("/v1/admin/schedules/**").hasAuthority("SCHEDULE_MANAGE")
                        .requestMatchers(PUBLIC_ENDPOINTS_HANDSHAKE).permitAll()
                        .anyRequest().authenticated()
        );

        http.csrf(csrf -> csrf.ignoringRequestMatchers("/ws/**", "/api/ws/**").disable());


        http.sessionManagement(session ->
                session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                )
        );

        http.oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwtConfigurer -> jwtConfigurer
                                .decoder(customJwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(new JwtAuthenticationEntryPoint())
        );

        http.exceptionHandling(exception -> exception
                .accessDeniedHandler(new CustomAccessDeniedHandler())
        );
        http.cors(withDefaults());

        return http.build();
    }

    // Spring Security by default adds "SCOPE_" prefix to authorities extracted from JWT. This method removes that prefix.
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);
        return converter;
    }

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration corsConfiguration = new CorsConfiguration();

        // Sử dụng setAllowedOrigins để truyền danh sách domain linh hoạt từ cấu hình env
//        corsConfiguration.setAllowedOrigins(allowedOrigins);
        corsConfiguration.setAllowedOriginPatterns(allowedOrigins);
        corsConfiguration.addAllowedMethod("*");
        corsConfiguration.addAllowedHeader("*");

        // Nếu ở Production bạn cần dùng Cookie hoặc JWT Header ẩn (Credentials), hãy bật dòng dưới:
        // corsConfiguration.setAllowCredentials(true);
        // ⚠️ Lưu ý: Nếu setAllowCredentials(true) thì allowedOrigins KHÔNG ĐƯỢC chứa "*"
        corsConfiguration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource urlBasedCorsConfigurationSource = new UrlBasedCorsConfigurationSource();
        urlBasedCorsConfigurationSource.registerCorsConfiguration("/**", corsConfiguration);

        return new CorsFilter(urlBasedCorsConfigurationSource);
    }
}
