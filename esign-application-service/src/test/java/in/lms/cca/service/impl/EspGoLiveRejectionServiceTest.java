package in.lms.cca.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.dto.ReviewApplicationDTO;
import in.lms.cca.entity.EsignLicenseeApplication;
import in.lms.cca.entity.ReviewESPApplication;
import in.lms.cca.repository.*;
import in.lms.cca.util.golbal.EncryptionUtil;

class EspGoLiveRejectionServiceTest {

	private final EsignLicenseeApplicationRepository applications = mock(EsignLicenseeApplicationRepository.class);
	private final ReviewESPApplicationRepository reviews = mock(ReviewESPApplicationRepository.class);
	private final EkycModeRepository ekycModes = mock(EkycModeRepository.class);
	private final EsignDocumentRepository documents = mock(EsignDocumentRepository.class);
	private final EspGoLiveRejectionService service = new EspGoLiveRejectionService(applications, reviews,
			mock(ApplicationTimeLineRepository.class), ekycModes, documents, mock(EsignAPIVersionRepository.class),
			mock(ESPPurposeRepository.class));
	private final EsignLicenseeApplication application = new EsignLicenseeApplication();
	private final ReviewESPApplication review = new ReviewESPApplication();
	private final ReviewApplicationDTO decision = new ReviewApplicationDTO();

	@BeforeEach
	void setUp() {
		application.setEsignLicenseeAppId(6L);
		application.setApplicationStatus("Recommend for eSign Go-Live");
		review.setStatus("Inactive");
		review.setRemarks("Approved");
		when(applications.findApplicationById(6L)).thenReturn(application);
		when(reviews.findReviewESPApplicationByStatusAndId(6L, "Inactive")).thenReturn(List.of(review));
		decision.setEsignLicenseeAppId(EncryptionUtil.encrypt("6"));
		decision.setRemarks(" Upload the signed report. ");
		decision.setAuditReport(true);
	}

	@Test
	void opensOnlyTheMarkedItemsForTheLicensee() {
		service.sendBackToLicensee(decision, "CCA1");

		assertEquals("Under Review", application.getApplicationStatus());
		assertEquals("Active", review.getStatus());
		assertEquals("Upload the signed report.", review.getCcaRemarks());
		assertEquals("Approved", review.getRemarks());
		assertTrue(review.getAuditReport());
		assertFalse(review.getCpsDocument());
		verify(documents).inactiveAllDocumentByAppId(6L);
		verify(ekycModes).changeStatusOfAllEKYCModeByAppIdAndStatus(6L, "Review");
	}

	@Test
	void refusesWhenNothingIsMarked() {
		decision.setAuditReport(null);
		refused(400);
	}

	@Test
	void refusesInvalidRemarks() {
		decision.setRemarks("<b>no</b>");
		refused(400);
	}

	@Test
	void refusesAnApplicationThatIsNoLongerWaiting() {
		application.setApplicationStatus("Approved for eSign Go-Live");
		refused(409);
	}

	private void refused(int status) {
		ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.sendBackToLicensee(decision, "CCA1"));
		assertEquals(status, e.getStatusCode().value());
		verify(reviews, never()).save(any());
		verify(applications, never()).save(any());
	}
}
