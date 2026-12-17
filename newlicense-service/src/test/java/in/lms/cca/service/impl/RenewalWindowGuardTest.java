package in.lms.cca.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import in.lms.cca.dto.RenewalWindowView;
import in.lms.cca.entity.ApplicationDocument;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.service.ApplicationDocumentService;

class RenewalWindowGuardTest {

	private final RenewalWindowClient client = mock(RenewalWindowClient.class);
	private final ApplicationDocumentService documents = mock(ApplicationDocumentService.class);
	private final RenewalWindowGuard guard = new RenewalWindowGuard(client, documents);
	private final IntentApplication app = new IntentApplication();

	@BeforeEach
	void setUp() {
		app.setIntentAppId(1L);
		app.setUserName("CA1");
	}

	private void window(boolean canApply, boolean delayRequired) {
		RenewalWindowView window = new RenewalWindowView();
		window.setCanApply(canApply);
		window.setDelayDocumentRequired(delayRequired);
		window.setIssueDate(LocalDate.of(2022, 1, 1));
		window.setMessage("closed");
		when(client.window("CA1")).thenReturn(window);
	}

	private void document(String status, LocalDate created) {
		ApplicationDocument document = new ApplicationDocument();
		document.setDocumentTitle(RenewalWindowGuard.DELAY_DOCUMENT_TITLE);
		document.setStatus(status);
		document.setCreated(new java.util.Date(Date.valueOf(created).getTime()));
		when(documents.findIntentWithoutStatusAppById(1L)).thenReturn(List.of(document));
	}

	@Test
	void earlyRenewalNeedsNoDocument() {
		window(true, false);
		assertNull(guard.blockIfCannotSubmit(app));
		assertNotNull(guard.blockIfCannotUpload(app));
	}

	@Test
	void lateRenewalNeedsTheDocument() {
		window(true, true);
		assertNull(guard.blockIfCannotUpload(app));
		assertNotNull(guard.blockIfCannotSubmit(app));
		document("Active", LocalDate.of(2026, 12, 1));
		assertNull(guard.blockIfCannotSubmit(app));
	}

	@Test
	void replacedOrEarlierRenewalDocumentDoesNotCount() {
		window(true, true);
		document("Inactive", LocalDate.of(2026, 12, 1));
		assertNotNull(guard.blockIfCannotSubmit(app));
		document("Active", LocalDate.of(2021, 12, 1));
		assertNotNull(guard.blockIfCannotSubmit(app));
	}

	@Test
	void closedOrUnreadableWindowBlocks() {
		window(false, false);
		assertEquals("closed", guard.blockIfCannotSubmit(app).getBody());
		when(client.window("CA1")).thenThrow(new RuntimeException("down"));
		assertNotNull(guard.blockIfCannotSubmit(app));
	}
}
