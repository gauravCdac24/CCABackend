package in.lms.cca.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import in.lms.cca.dto.RenewalWindowView;

@Component
public class RenewalWindowClient {

	@Value("${apigateway.service.url}")
	private String apigatewayServiceUrl;

	@Autowired
	private RestTemplate restTemplate;

	public RenewalWindowView window(String username) {
		return restTemplate.getForObject(
				apigatewayServiceUrl + "/api/license-issuance-service/renewal-window-by-username?id={id}",
				RenewalWindowView.class, username);
	}
}
