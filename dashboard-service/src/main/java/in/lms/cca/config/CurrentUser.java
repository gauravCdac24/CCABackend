package in.lms.cca.config;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

/** The logged-in user, as confirmed by auth-service. */
public record CurrentUser(String username, List<String> roles) {

	private static final String ATTRIBUTE = CurrentUser.class.getName();
	private static final List<String> OFFICIALS = List.of("ROLE_ADMIN", "ROLE_CCA", "ROLE_CCA_OFFICER");
	private static final List<String> OVERVIEW_ROLES = List.of("ROLE_APPLICATION_REVIEW_COMMITTEE", "ROLE_AUDIT_AGENCY");

	/** Officials see the data of every licensee; anyone else only their own. */
	public boolean isOfficial() {
		return roles != null && roles.stream().anyMatch(OFFICIALS::contains);
	}

	/** The home page of these roles is the dashboard with the totals of all CAs. */
	public boolean seesOverview() {
		return isOfficial() || (roles != null && roles.stream().anyMatch(OVERVIEW_ROLES::contains));
	}

	/** Their license is no longer active, but they may still see what they issued under it. */
	public boolean isFormerLicensee() {
		return roles != null && roles.contains("ROLE_EXLICENSEE");
	}

	public boolean mayAccess(String owner) {
		return isOfficial() || (owner != null && owner.trim().equals(username));
	}

	void attachTo(HttpServletRequest request) {
		request.setAttribute(ATTRIBUTE, this);
	}

	public static CurrentUser of(HttpServletRequest request) {
		CurrentUser user = (CurrentUser) request.getAttribute(ATTRIBUTE);
		if (user == null) {
			throw new IllegalStateException("The request did not pass AccessInterceptor");
		}
		return user;
	}
}
