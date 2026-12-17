package in.lms.cca.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.entity.IntentApplication;
import in.lms.cca.entity.PaymentProof;
import in.lms.cca.repository.ApplicationTimeLineRepository;
import in.lms.cca.repository.IntentApplicationRepository;
import in.lms.cca.repository.PaymentProofRepository;
import in.lms.cca.service.LicenseAcquisitionWorkflowService;
import in.lms.cca.util.global.ApplicationStatusUtil;

class PaymentRejectionServiceTest {

	private final IntentApplicationRepository applications = mock(IntentApplicationRepository.class);
	private final PaymentProofRepository proofs = mock(PaymentProofRepository.class);
	private final ApplicationTimeLineRepository timeline = mock(ApplicationTimeLineRepository.class);
	private final LicenseAcquisitionWorkflowService workflow = mock(LicenseAcquisitionWorkflowService.class);
	private final PaymentRejectionService service = new PaymentRejectionService(applications, proofs, timeline, workflow);
	private final IntentApplication app = new IntentApplication();
	private final PaymentProof old = proof(1L, "Inactive");
	private final PaymentProof current = proof(2L, "Active");

	private static PaymentProof proof(Long id, String status) {
		PaymentProof proof = new PaymentProof();
		proof.setPaymentProofId(id);
		proof.setStatus(status);
		return proof;
	}

	@BeforeEach
	void setUp() {
		app.setIntentAppId(1L);
		app.setApplicationStatus(ApplicationStatusUtil.PAYMENT_PROOF_RECEIVED);
		when(applications.findByIntentAppId(1L)).thenReturn(app);
		when(proofs.findAllByIntentAppId(1L)).thenReturn(List.of(old, current));
	}

	@Test
	void sendsTheApplicationBackForANewProof() {
		service.reject(1L, "  Wrong UTR number ", "officer");

		assertEquals(ApplicationStatusUtil.FEE_PAYMENT, app.getApplicationStatus());
		assertEquals("Rejected", current.getStatus());
		assertEquals("Wrong UTR number", current.getRejectionReason());
		assertEquals("Inactive", old.getStatus());
		verify(timeline).save(any());
		assertEquals("Wrong UTR number", service.findOpenRejection(1L).orElseThrow().getRejectionReason());
	}

	@Test
	void needsAReason() {
		assertThrows(ResponseStatusException.class, () -> service.reject(1L, "  ", "officer"));
		assertThrows(ResponseStatusException.class, () -> service.reject(1L, "x".repeat(501), "officer"));
		verify(applications, never()).save(any());
	}

	@Test
	void refusesAPaymentThatIsNotWaitingForVerification() {
		app.setApplicationStatus(ApplicationStatusUtil.UNDER_REVIEW);
		assertThrows(ResponseStatusException.class, () -> service.reject(1L, "Wrong", "officer"));

		app.setApplicationStatus(ApplicationStatusUtil.PAYMENT_PROOF_RECEIVED);
		when(workflow.isPaymentVerificationCompleted(1L)).thenReturn(true);
		assertThrows(ResponseStatusException.class, () -> service.reject(1L, "Wrong", "officer"));
		assertEquals("Active", current.getStatus());
	}

	@Test
	void aNewProofClosesTheRejection() {
		current.setStatus("Rejected");
		when(proofs.findAllByIntentAppId(1L)).thenReturn(List.of(current, proof(3L, "Active")));
		assertTrue(service.findOpenRejection(1L).isEmpty());
	}
}
