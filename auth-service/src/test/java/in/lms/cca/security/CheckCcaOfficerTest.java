package in.lms.cca.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import in.lms.cca.controller.UserLoginController;
import in.lms.cca.service.IOTPService;
import in.lms.cca.service.IRefreshTokenService;
import in.lms.cca.service.IUserLoginService;
import in.lms.cca.service.IUserRolesService;
import in.lms.cca.service.security.CustomUserDetailsService;

@WebMvcTest(UserLoginController.class)
@Import({ WebSecurityConfig.class, JwtAuthenticationEntryPoint.class })
class CheckCcaOfficerTest {

	private static final String URL = "/auth-service/check-cca-officer";

	@Autowired
	private MockMvc mvc;

	@MockBean
	private IUserLoginService userLoginService;
	@MockBean
	private IUserRolesService userRolesService;
	@MockBean
	private IRefreshTokenService refreshTokenService;
	@MockBean
	private IOTPService otpService;
	@MockBean
	private CustomUserDetailsService userDetailsService;
	@MockBean
	private JwtTokenUtil jwtTokenUtil;

	@Test
	void answersAnOfficerWithTheirUsername() throws Exception {
		mvc.perform(get(URL).with(user("officer1").roles("CCA_OFFICER")))
				.andExpect(status().isOk()).andExpect(content().string("officer1"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "ADMIN", "CCA", "APPLICANT", "LICENSEE", "AUDIT_AGENCY", "APPLICATION_REVIEW_COMMITTEE" })
	void refusesOtherRoles(String role) throws Exception {
		mvc.perform(get(URL).with(user("someone").roles(role))).andExpect(status().isForbidden());
	}

	@Test
	void refusesWithoutLogin() throws Exception {
		mvc.perform(get(URL)).andExpect(status().isUnauthorized());
	}
}
