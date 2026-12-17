package in.lms.cca.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

class CcaOfficerClientTest {

	private static CcaOfficerClient clientAnswering(ResponseCreator answer) {
		RestTemplate restTemplate = new RestTemplate();
		MockRestServiceServer.createServer(restTemplate)
				.expect(requestTo("http://gateway/api/auth-service/check-cca-officer")).andRespond(answer);
		return new CcaOfficerClient(restTemplate, "http://gateway");
	}

	private static void assertRefused(HttpStatus expected, ResponseCreator answer) {
		CcaOfficerClient client = clientAnswering(answer);
		assertEquals(expected,
				assertThrows(ResponseStatusException.class, client::requireOfficer).getStatusCode());
	}

	@Test
	void returnsTheOfficersUsername() {
		assertEquals("officer1", clientAnswering(withSuccess("officer1", MediaType.TEXT_PLAIN)).requireOfficer());
	}

	@Test
	void refusesAnyoneElse() {
		assertRefused(HttpStatus.FORBIDDEN, withStatus(HttpStatus.FORBIDDEN));
		assertRefused(HttpStatus.FORBIDDEN, withStatus(HttpStatus.UNAUTHORIZED));
	}

	@Test
	void refusesWhenTheRoleCannotBeChecked() {
		assertRefused(HttpStatus.SERVICE_UNAVAILABLE, withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
		assertRefused(HttpStatus.SERVICE_UNAVAILABLE, withSuccess());
	}
}
