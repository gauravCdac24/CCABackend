package in.lms.cca.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Identifies calls made by our own services when there is no logged-in user
 * (public intent registration, schedulers, eSign callbacks). Such calls carry
 * the shared key in X-Internal-Key. A blank configured key never matches.
 */
public class InternalServiceFilter extends OncePerRequestFilter {

	public static final String HEADER = "X-Internal-Key";
	public static final String ROLE = "ROLE_INTERNAL_SERVICE";

	private final String internalKey;

	public InternalServiceFilter(String internalKey) {
		this.internalKey = internalKey == null ? "" : internalKey.trim();
		if (this.internalKey.isEmpty()) {
			logger.warn("internal.service.key is not set: intent registration and notification user lookup will be refused.");
		}
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {

		String key = request.getHeader(HEADER);

		if (key != null && !internalKey.isEmpty() && MessageDigest.isEqual(
				key.getBytes(StandardCharsets.UTF_8), internalKey.getBytes(StandardCharsets.UTF_8))) {
			SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
					"internal-service", null, AuthorityUtils.createAuthorityList(ROLE)));
		}

		chain.doFilter(request, response);
	}
}
