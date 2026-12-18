package in.lms.cca.service.Impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import in.lms.cca.util.global.EncryptionUtil;

/**
 * The licensee's verified Annexure A-2 for one annual audit, as a PDF. The annexure is kept by
 * audit-service, which picks the annual audit from the schedule header.
 */
@Service
public class AnnexureA2ReportClient {

	private static final String ANNUAL_AUDIT_SCHEDULE_HEADER = "X-Annual-Audit-Schedule-Id";

	private final RestTemplate restTemplate;
	private final String apigatewayServiceUrl;

	public AnnexureA2ReportClient(RestTemplate restTemplate,
			@Value("${apigateway.service.url}") String apigatewayServiceUrl) {
		this.restTemplate = restTemplate;
		this.apigatewayServiceUrl = apigatewayServiceUrl;
	}

	/** Null when the licensee has no auditor-verified Annexure A-2 or audit-service cannot be reached. */
	public byte[] fetchVerifiedAnnexureA2(String userName, Long auditScheduleId) {
		String url = UriComponentsBuilder.fromHttpUrl(apigatewayServiceUrl + "/api/audit-service/annexure-a2-report")
				.queryParam("userName", userName).toUriString();
		HttpHeaders headers = new HttpHeaders();
		if (auditScheduleId != null) {
			headers.set(ANNUAL_AUDIT_SCHEDULE_HEADER, EncryptionUtil.encrypt(String.valueOf(auditScheduleId)));
		}
		try {
			ResponseEntity<byte[]> response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers),
					byte[].class);
			byte[] body = response.getBody();
			return body != null && body.length > 4 && body[0] == '%' && body[1] == 'P' ? body : null;
		} catch (RestClientException e) {
			System.out.println("Annexure A-2 not added to the annual audit report: " + e.getMessage());
			return null;
		}
	}
}
