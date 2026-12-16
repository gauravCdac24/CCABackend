package in.lms.cca.service.impl;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import in.lms.cca.dto.UserLoginDTO;
import in.lms.cca.service.IUserLoginService;

@Service
public class UserLoginServiceImpl implements IUserLoginService {
	
	 @Autowired
	 private RestTemplate restTemplate;
	 
	 @Value("${apigateway.service.url}")
		private String apigatewayServiceUrl;

	 @Value("${internal.service.key:}")
	 private String internalServiceKey;


	 @Override
		public void addUser(UserLoginDTO newUser) throws Exception {
		 
		
	    	String uriTemplate = apigatewayServiceUrl + "/api/auth-service/add-new-user-login-intent";
	        // Intent registration is public, so there is no user token to forward
	        HttpHeaders headers = new HttpHeaders();
	        headers.set("X-Internal-Key", internalServiceKey);
	        restTemplate.postForObject(uriTemplate, new HttpEntity<>(newUser, headers), String.class);
		
		 
	    }



	 	@Override
	    public UserLoginDTO changeLoginStatusById(String userId) {
	    	String uriTemplate = apigatewayServiceUrl + "/api/auth-service/change-intent-login-status/{userId}";
	    	  
		    	 Map<String, String> uriVariables = new HashMap<>();
		 		 uriVariables.put("userId", userId);
		 		
		 		UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(uriTemplate);
		 		URI uri = builder.buildAndExpand(uriVariables).toUri();
		 		 
		 		return restTemplate.getForObject(uri, UserLoginDTO.class);
	    }



	@Override
	public void setAuditAgencyLoginStatus(String userId, String status) {
		UserLoginDTO login = new UserLoginDTO();
		login.setUserId(userId);
		login.setStatus(status);
		restTemplate.postForObject(apigatewayServiceUrl + "/api/auth-service/set-audit-agency-login-status", login, String.class);
	}


	@Override
	public void checkAuditAgencyLogin(String email, String mobile, String userId) {
		UserLoginDTO login = new UserLoginDTO();
		login.setEmailId(email);
		login.setMobile(mobile);
		login.setUserId(userId);
		restTemplate.postForObject(apigatewayServiceUrl + "/api/auth-service/check-audit-agency-login", login, String.class);
	}


	@Override
	public String addUserAuditAgency(UserLoginDTO newUser) throws Exception {
		String uriTemplate = apigatewayServiceUrl + "/api/auth-service/add-new-user-login-audit-agency";
        return restTemplate.postForObject(uriTemplate, newUser, String.class);
		
	}



	@Override
	public UserLoginDTO changeAuditAgencyRoleStatusById(String userId) {
		
		String uriTemplate = apigatewayServiceUrl + "/api/auth-service/statusauditagency/{userId}";
  	  
	    	 Map<String, String> uriVariables = new HashMap<>();
	 		uriVariables.put("userId", userId);
	 		
	 		UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(uriTemplate);
	 		URI uri = builder.buildAndExpand(uriVariables).toUri();
	 		 
	 		return restTemplate.getForObject(uri, UserLoginDTO.class);
	}



	@Override
	public List<UserLoginDTO> getAllUserLogins() {
		String uriTemplate = apigatewayServiceUrl + "/api/auth-service/alls";
		try {
			
		
        ResponseEntity<UserLoginDTO[]> responseEntity = restTemplate.getForEntity(uriTemplate, UserLoginDTO[].class);
        return Arrays.asList(responseEntity.getBody());
        
	}
catch (RestClientException e) {
	        
	        // Return an empty list instead of crashing
	        return Collections.emptyList();
	    }
	}
	/*----*/
	//
	@Override
	public List<UserLoginDTO> getAllIntentUserLogins() {
		String uriTemplate = apigatewayServiceUrl + "/api/auth-service/get-all-intent-logins";
        ResponseEntity<UserLoginDTO[]> responseEntity = restTemplate.getForEntity(uriTemplate, UserLoginDTO[].class);
        return Arrays.asList(responseEntity.getBody());
	}

	@Override
	public void changeIntentLoginStatusByUserId(String userId, String updatedBy) {

	
	    String uriTemplate = apigatewayServiceUrl + "/api/auth-service/change-intent-account-status";
	    
	    // Encrypted ids can contain '+', which must be sent as %2B or it is read as a space
	    URI uri = UriComponentsBuilder.fromUriString(uriTemplate)
	                                    .queryParam("userId", "{userId}")
	                                    .queryParam("updatedBy", "{updatedBy}")
	                                    .encode()
	                                    .buildAndExpand(userId, updatedBy)
	                                    .toUri();

	    
	    restTemplate.getForObject(uri, String.class);
	}

	@Override
	public List<UserLoginDTO> getAllUserLoginsAccount() {
		String uriTemplate = apigatewayServiceUrl + "/api/auth-service/get-all-user-logins";
        ResponseEntity<UserLoginDTO[]> responseEntity = restTemplate.getForEntity(uriTemplate, UserLoginDTO[].class);
        return Arrays.asList(responseEntity.getBody());
	}
	
	
}
