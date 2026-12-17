package in.lms.cca.dashboard;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import in.lms.cca.config.CurrentUser;
import in.lms.cca.entity.DSCeSignIssued;
import in.lms.cca.service.*;
import in.lms.cca.util.global.EncryptionUtil;

@WebMvcTest(DashoboardController.class)
class DashboardAccessTest {

	private static final String BASE = "/dashboard-service";

	@Autowired
	private MockMvc mvc;
	@MockBean
	private RestTemplate restTemplate;
	@MockBean
	private IASPDetailsService aspServ;
	@MockBean
	private IDSCeSignIssuedService dscServ;
	@MockBean
	private IClientDashboardService clientServ;
	@MockBean
	private ILdifDocumentService ldifServ;

	private void loginAs(String username, String role) {
		when(restTemplate.getForObject(anyString(), eq(CurrentUser.class))).thenReturn(new CurrentUser(username, List.of(role)));
	}

	@Test
	void licenseeGetsTheirOwnDataWhateverUsernameIsSent() throws Exception {
		loginAs("UCCA1", "ROLE_LICENSEE");
		for (String path : List.of("/get-licensee-dsc-esign-issued", "/get-all-asp")) {
			mvc.perform(get(BASE + path).param("id", EncryptionUtil.encrypt("UCCA2"))).andExpect(status().isOk());
		}
		verify(dscServ).getDSCeSignIssuedByUsername("UCCA1");
		verify(aspServ).getASPDetailsByUsername("UCCA1");
		verify(dscServ, never()).getDSCeSignIssuedByUsername("UCCA2");
	}

	@Test
	void licenseeCannotCallTheListsOfAllLicensees() throws Exception {
		loginAs("UCCA1", "ROLE_LICENSEE");
		mvc.perform(get(BASE + "/get-all-dsc-esign-issued")).andExpect(status().isForbidden());
		mvc.perform(get(BASE + "/get-cca-dshboard-details")).andExpect(status().isForbidden());
		mvc.perform(get(BASE + "/get-ca-details/")).andExpect(status().is4xxClientError());
		verifyNoInteractions(dscServ, clientServ);
	}

	@Test
	void officialsStillGetEverything() throws Exception {
		for (String role : List.of("ROLE_ADMIN", "ROLE_CCA", "ROLE_CCA_OFFICER")) {
			loginAs("staff", role);
			mvc.perform(get(BASE + "/get-all-dsc-esign-issued")).andExpect(status().isOk());
		}
	}

	@Test
	void rolesWithTheOverviewDashboardGetItsDataButNoReports() throws Exception {
		for (String role : List.of("ROLE_AUDIT_AGENCY", "ROLE_APPLICATION_REVIEW_COMMITTEE")) {
			loginAs("user", role);
			mvc.perform(get(BASE + "/get-all-dsc-esign-issued")).andExpect(status().isOk());
			mvc.perform(get(BASE + "/get-all-active-ca")).andExpect(status().isOk());
			mvc.perform(get(BASE + "/get-ca-details")).andExpect(status().isForbidden());
		}
	}

	@Test
	void formerLicenseeSeesOnlyTheirOwnPastFigures() throws Exception {
		loginAs("UCCA1", "ROLE_EXLICENSEE");
		mvc.perform(get(BASE + "/get-all-dsc-esign-issued")).andExpect(status().isForbidden());
		mvc.perform(get(BASE + "/get-cca-dshboard-details")).andExpect(status().isForbidden());

		DSCeSignIssued entry = new DSCeSignIssued();
		entry.setDscIssued("7");
		entry.seteSignIssued("3");
		when(dscServ.getDSCeSignIssuedByUsername("UCCA1")).thenReturn(List.of(entry));
		mvc.perform(get(BASE + "/get-licensee-dashboard-details").param("id", EncryptionUtil.encrypt("UCCA2")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalDSCIssued").value(7))
				.andExpect(jsonPath("$.totaleSignIssued").value(3));
	}

	@Test
	void licenseeCannotReadOrUpdateAnothersEntry() throws Exception {
		loginAs("UCCA1", "ROLE_LICENSEE");
		DSCeSignIssued entry = new DSCeSignIssued();
		entry.setCaUsername("UCCA2");
		when(dscServ.getDSCeSignIssuedById(9L)).thenReturn(entry);
		String id = EncryptionUtil.encrypt("9");
		mvc.perform(get(BASE + "/get-dsc-esign-issued-by-id").param("id", id)).andExpect(status().isBadRequest());

		String body = """
				{"caUsername":"x","month":"January","year":"2026","dscesignList":[
				{"dscesignIssuedId":"%s","countryId":"%s","stateId":"%s","dscIssued":"1","eSignIssued":"1","esignIssued":"1"}]}"""
				.formatted(id, id, id);
		mvc.perform(post(BASE + "/update-dsc-esign-issued").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		verify(dscServ, never()).addDSCeSignIssued(any());

		entry.setCaUsername("UCCA1");
		mvc.perform(post(BASE + "/update-dsc-esign-issued").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
		verify(dscServ).addDSCeSignIssued(entry);
	}

	@Test
	void licenseeGraphIsLimitedToThem() throws Exception {
		loginAs("UCCA1", "ROLE_LICENSEE");
		String other = Base64.getEncoder().encodeToString("UCCA2".getBytes());
		mvc.perform(post(BASE + "/get-graph-data-esign-dsc").contentType(MediaType.APPLICATION_JSON).content(
				"{\"selectedCA\":\"%1$s\",\"selectedMonth\":\"%1$s\",\"selectedState\":\"%1$s\",\"selectedYear\":\"%1$s\"}".formatted(other)));
		verify(dscServ).getAllEsignDSCByCAMonthStateAndYear(eq(List.of("UCCA1")), any(), any(), any());
	}

	@Test
	void refusesWithoutLoginOrWhenItCannotBeVerified() throws Exception {
		when(restTemplate.getForObject(anyString(), eq(CurrentUser.class)))
				.thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "", null, null, null))
				.thenThrow(new ResourceAccessException("down"));
		mvc.perform(get(BASE + "/get-all-asp").param("id", "x")).andExpect(status().isUnauthorized());
		mvc.perform(get(BASE + "/get-all-asp").param("id", "x")).andExpect(status().isServiceUnavailable());
	}
}
