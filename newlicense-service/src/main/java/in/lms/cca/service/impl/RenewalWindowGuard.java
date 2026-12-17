package in.lms.cca.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import in.lms.cca.dto.RenewalWindowView;
import in.lms.cca.entity.ApplicationDocument;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.service.ApplicationDocumentService;

/** Decides whether a licensee may submit a renewal now, and whether the delay document is in place. */
@Component
public class RenewalWindowGuard {

	/** Same title as in renewal-service, which lists these documents by it. */
	public static final String DELAY_DOCUMENT_TITLE = "Delay of Renewal Application";

	private final RenewalWindowClient renewalWindowClient;
	private final ApplicationDocumentService applicationDocumentService;

	public RenewalWindowGuard(RenewalWindowClient renewalWindowClient,
			ApplicationDocumentService applicationDocumentService) {
		this.renewalWindowClient = renewalWindowClient;
		this.applicationDocumentService = applicationDocumentService;
	}

	/** Null when the renewal may be submitted, otherwise the response to send back. */
	public ResponseEntity<String> blockIfCannotSubmit(IntentApplication intentApp) {
		RenewalWindowView window = readWindow(intentApp.getUserName());
		ResponseEntity<String> blocked = blockIfClosed(window);
		if (blocked != null) {
			return blocked;
		}
		if (window.isDelayDocumentRequired() && !hasDelayDocument(intentApp.getIntentAppId(), window.getIssueDate())) {
			return badRequest("Upload the Delay of Renewal document before submitting the renewal application.");
		}
		return null;
	}

	/** Null when a delay document may be uploaded, otherwise the response to send back. */
	public ResponseEntity<String> blockIfCannotUpload(IntentApplication intentApp) {
		RenewalWindowView window = readWindow(intentApp.getUserName());
		ResponseEntity<String> blocked = blockIfClosed(window);
		if (blocked != null) {
			return blocked;
		}
		return window.isDelayDocumentRequired() ? null
				: badRequest("A Delay of Renewal document is not required for this application.");
	}

	public static boolean isActiveDelayDocument(ApplicationDocument document) {
		return document != null
				&& document.getDocumentTitle() != null
				&& DELAY_DOCUMENT_TITLE.equalsIgnoreCase(document.getDocumentTitle().trim())
				&& "Active".equalsIgnoreCase(document.getStatus());
	}

	/** A document older than the current license belongs to an earlier renewal and does not count. */
	private boolean hasDelayDocument(Long intentAppId, LocalDate licenseIssuedOn) {
		List<ApplicationDocument> documents = applicationDocumentService.findIntentWithoutStatusAppById(intentAppId);
		return documents != null && documents.stream()
				.filter(RenewalWindowGuard::isActiveDelayDocument)
				.anyMatch(document -> licenseIssuedOn == null || document.getCreated() == null
						|| !document.getCreated().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
								.isBefore(licenseIssuedOn));
	}

	private RenewalWindowView readWindow(String username) {
		try {
			return renewalWindowClient.window(username);
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	private ResponseEntity<String> blockIfClosed(RenewalWindowView window) {
		if (window == null) {
			return badRequest("Unable to verify the renewal window. Please try again.");
		}
		if (!window.isCanApply()) {
			String message = window.getMessage();
			return badRequest(message == null || message.isBlank() ? "You cannot apply for renewal now." : message);
		}
		return null;
	}

	private ResponseEntity<String> badRequest(String message) {
		return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
	}
}
