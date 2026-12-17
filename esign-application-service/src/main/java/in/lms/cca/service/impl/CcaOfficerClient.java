package in.lms.cca.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Asks auth-service whether the caller is a CCA officer. */
@Service
public class CcaOfficerClient {

	private final RestTemplate restTemplate;
	private final String apigatewayServiceUrl;

	public CcaOfficerClient(RestTemplate restTemplate, @Value("${apigateway.service.url}") String apigatewayServiceUrl) {
		this.restTemplate = restTemplate;
		this.apigatewayServiceUrl = apigatewayServiceUrl;
	}

	/** Returns the username of the officer. Refuses anyone else, and everyone while the role cannot be checked. */
	public String requireOfficer() {
		String officer;
		try {
			officer = restTemplate.getForObject(apigatewayServiceUrl + "/api/auth-service/check-cca-officer", String.class);
		} catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Only a CCA officer can decide on an ESP application.");
		} catch (RestClientException e) {
			throw unavailable();
		}
		if (officer == null || officer.isBlank()) {
			throw unavailable();
		}
		return officer;
	}

	private static ResponseStatusException unavailable() {
		return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"Your role could not be verified at this time. Please try again later.");
	}
}
