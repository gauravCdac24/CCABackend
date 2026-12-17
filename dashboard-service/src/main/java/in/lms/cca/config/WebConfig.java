package in.lms.cca.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import in.lms.cca.util.api.DashboardAPIs;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final AccessInterceptor accessInterceptor;

	public WebConfig(AccessInterceptor accessInterceptor) {
		this.accessInterceptor = accessInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(accessInterceptor)
				.addPathPatterns(DashboardAPIs.DASHBOARD_SERVICE_BASE_URL + "/**")
				.excludePathPatterns(DashboardAPIs.DASHBOARD_SERVICE_BASE_URL + "/api-docs/**",
						DashboardAPIs.DASHBOARD_SERVICE_BASE_URL + "/swagger-ui.html",
						DashboardAPIs.DASHBOARD_SERVICE_BASE_URL + "/swagger-ui/**");
	}
}
