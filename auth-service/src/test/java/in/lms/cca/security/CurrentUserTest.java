package in.lms.cca.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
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
class CurrentUserTest {

	private static final String URL = "/auth-service/current-user";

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
	void answersWithTheCallersUsernameAndRoles() throws Exception {
		mvc.perform(get(URL).with(user("UCCA1").roles("LICENSEE"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("UCCA1")).andExpect(jsonPath("$.roles[0]").value("ROLE_LICENSEE"));
	}

	@Test
	void refusesWithoutLogin() throws Exception {
		mvc.perform(get(URL)).andExpect(status().isUnauthorized());
	}
}
