package in.lms.cca.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import in.lms.cca.service.security.CustomUserDetailsService;
import jakarta.servlet.DispatcherType;



@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

	@Autowired
	private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

	@Autowired
	private CustomUserDetailsService jwtUserDetailsService;

	@Autowired
	private JwtRequestFilter jwtRequestFilter;

	@Value("${internal.service.key:}")
	private String internalServiceKey;

    @Bean
    PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
		return authenticationConfiguration.getAuthenticationManager();
	}

	@Bean
	protected SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception {
		httpSecurity
			.cors(Customizer.withDefaults())
			.csrf((csrf)->csrf.disable())
			.userDetailsService(jwtUserDetailsService)
		
			.authorizeHttpRequests(authz->authz
					// Let error responses keep their real status (otherwise 403/500 turn into 401)
					.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

					// Gateway StripPrefix=1 forwards /api/auth-service/** as /auth-service/**
					// Used before login
					.requestMatchers(
							"/auth-service/authenticate",
							"/auth-service/verify-otp",
							"/auth-service/refreshtoken",
							"/auth-service/logout",
							"/auth-service/get-new-login-otp",
							"/auth-service/validate-forgot-password-email",
							"/auth-service/validate-forgot-otp",
							"/auth-service/get-new-forgot-otp",
							"/auth-service/api-docs/**",
							"/auth-service/swagger-ui.html",
							"/auth-service/swagger-ui/**"
					).permitAll()

					// Any logged-in user
					.requestMatchers(
							"/auth-service/change-password",
							"/auth-service/current-user",
							"/auth-service/get-userlogin-by-username",
							"/auth-service/getrolebyusername/**",
							"/auth-service/get-all-detail-by-userId/**",
							"/auth-service/get-all-detail-by-username/**",
							"/auth-service/get-by-username/**"
					).authenticated()

					// Public intent registration reaches this through admin-service
					.requestMatchers("/auth-service/add-new-user-login-intent")
							.hasAnyRole("ADMIN", "INTERNAL_SERVICE")

					// License issuance and cessation approval
					.requestMatchers(
							"/auth-service/change-applicant-role-to-licensee",
							"/auth-service/change-licensee-role-to-exlicensee"
					).hasAnyRole("ADMIN", "CCA", "CCA_OFFICER")

					// Approval and rejection of payment proofs
					.requestMatchers("/auth-service/check-cca-officer").hasRole("CCA_OFFICER")

					// Everything else (accounts, role assignment, user lists) is for the admin.
					// New endpoints stay closed until they are listed above.
					.anyRequest().hasRole("ADMIN")
					)
			.exceptionHandling((exceptionHandling)->exceptionHandling
					.accessDeniedHandler(jwtAuthenticationEntryPoint)
					.authenticationEntryPoint(jwtAuthenticationEntryPoint)
					)
			.sessionManagement((sessionManagement) ->
            sessionManagement
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
			);
		

		httpSecurity.addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);
		httpSecurity.addFilterBefore(new InternalServiceFilter(internalServiceKey), JwtRequestFilter.class);
		return httpSecurity.build();
	}
}
