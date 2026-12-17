package in.lms.cca.config;

import java.io.IOException;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import in.lms.cca.util.api.DashboardAPIs;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Confirms who is calling. Only officials may call an endpoint that is not listed here. */
@Component
public class AccessInterceptor implements HandlerInterceptor {

	/** These answer with the data of the caller only; the controller checks the owner. */
	private static final Set<String> LICENSEE_ENDPOINTS = Set.of(
			DashboardAPIs.ADD_DSC_ESIGN_ISSUED,
			DashboardAPIs.UPDATE_DSC_ESIGN_ISSUED,
			DashboardAPIs.GET_LICENSEE_DSC_ESIGN_ISSUED,
			DashboardAPIs.GET_DSC_ESIGN_ISSUED_BY_ID,
			DashboardAPIs.GET_ALL_DSC_ESIGN_ISSUED_BY_YEAR_MONTH_AND_USERNAME,
			DashboardAPIs.VIEW_ALL_DSC_ESIGN_ISSUED,
			DashboardAPIs.ADD_ASP_DETAILS,
			DashboardAPIs.GET_ALL_ASP,
			DashboardAPIs.GET_ASP_BY_ID,
			DashboardAPIs.DOWNLOAD_ASP_AUDIT_REPORTS,
			DashboardAPIs.GET_LICENSEE_DASHBOARD_DETAILS,
			DashboardAPIs.GET_GRAPH_DATA_ESIGN_DSC);

	/** What the dashboard with the totals of all CAs loads. */
	private static final Set<String> OVERVIEW_ENDPOINTS = Set.of(
			DashboardAPIs.GET_CCA_DASHBOARD_DETAILS,
			DashboardAPIs.GET_ALL_ACTIVE_CA,
			DashboardAPIs.GET_ALL_ACTIVE_ESP,
			DashboardAPIs.GET_ALL_DSC_ESIGN_ISSUED);

	private final RestTemplate restTemplate;
	private final String apigatewayServiceUrl;

	public AccessInterceptor(RestTemplate restTemplate, @Value("${apigateway.service.url}") String apigatewayServiceUrl) {
		this.restTemplate = restTemplate;
		this.apigatewayServiceUrl = apigatewayServiceUrl;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
		if (HttpMethod.OPTIONS.matches(request.getMethod())) {
			return true;
		}
		CurrentUser user;
		try {
			user = restTemplate.getForObject(apigatewayServiceUrl + "/api/auth-service/current-user", CurrentUser.class);
		} catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
			return refuse(response, HttpServletResponse.SC_UNAUTHORIZED, "Please login to continue.");
		} catch (RestClientException e) {
			user = null;
		}
		if (user == null || user.username() == null || user.username().isBlank()) {
			return refuse(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
					"Your login could not be verified at this time. Please try again later.");
		}

		String endpoint = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
		boolean allowed = user.isOfficial() || isOneOf(LICENSEE_ENDPOINTS, endpoint)
				|| (user.seesOverview() && isOneOf(OVERVIEW_ENDPOINTS, endpoint));
		if (!allowed) {
			return refuse(response, HttpServletResponse.SC_FORBIDDEN, "You are not allowed to see this data.");
		}
		user.attachTo(request);
		return true;
	}

	private static boolean isOneOf(Set<String> paths, String endpoint) {
		return paths.stream().anyMatch(path -> endpoint.equals(DashboardAPIs.DASHBOARD_SERVICE_BASE_URL + path));
	}

	private static boolean refuse(HttpServletResponse response, int status, String message) throws IOException {
		response.setStatus(status);
		response.setContentType("text/plain;charset=UTF-8");
		response.getWriter().write(message);
		return false;
	}
}
