package in.lms.cca.service.impl;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import in.lms.cca.payload.UserResponse;
import in.lms.cca.service.IUserServiceClient;

@Service
public class UserServiceClientImpl implements IUserServiceClient{

	@Autowired
	private RestTemplate restTemplate;
	
	@Value("${apigateway.service.url}")
	private String apigatewayServiceUrl;

	@Value("${internal.service.key:}")
	private String internalServiceKey;
	
	
	@Override
	public UserResponse getUserDetailsByUsername(String username) {
		
		String uriTemplate = apigatewayServiceUrl+"/api/auth-service/get-by-username/{username}";
		
		Map<String, String> uriVariables = new HashMap<>();
		uriVariables.put("username", username);
		
		UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(uriTemplate);
		URI uri = builder.buildAndExpand(uriVariables).toUri();
		
		// Reminders run without a logged-in user, so identify this service instead
		HttpHeaders headers = new HttpHeaders();
		headers.set("X-Internal-Key", internalServiceKey);

		return restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), UserResponse.class).getBody();
	}
	
	

}
