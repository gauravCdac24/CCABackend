package in.lms.cca.service.impl;

import java.util.Date;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.dto.ReviewApplicationDTO;
import in.lms.cca.entity.ApplicationTimeLine;
import in.lms.cca.entity.EsignLicenseeApplication;
import in.lms.cca.entity.ReviewESPApplication;
import in.lms.cca.repository.ApplicationTimeLineRepository;
import in.lms.cca.repository.ESPPurposeRepository;
import in.lms.cca.repository.EkycModeRepository;
import in.lms.cca.repository.EsignAPIVersionRepository;
import in.lms.cca.repository.EsignDocumentRepository;
import in.lms.cca.repository.EsignLicenseeApplicationRepository;
import in.lms.cca.repository.ReviewESPApplicationRepository;
import in.lms.cca.util.golbal.EncryptionUtil;

/** Sends an ESP application that was recommended for eSign Go-Live back to the licensee. */
@Service
public class EspGoLiveRejectionService {

	public static final String RECOMMENDED = "Recommend for eSign Go-Live";
	public static final String NOT_WAITING = "This application is not waiting for the approval of CCA.";
	/** The licensee can edit and submit again; the application then returns to the office of CCA. */
	private static final String WITH_LICENSEE = "Under Review";

	private final EsignLicenseeApplicationRepository applications;
	private final ReviewESPApplicationRepository reviews;
	private final ApplicationTimeLineRepository timeLine;
	private final EkycModeRepository ekycModes;
	private final EsignDocumentRepository documents;
	private final EsignAPIVersionRepository apiVersions;
	private final ESPPurposeRepository purposes;

	public EspGoLiveRejectionService(EsignLicenseeApplicationRepository applications, ReviewESPApplicationRepository reviews,
			ApplicationTimeLineRepository timeLine, EkycModeRepository ekycModes, EsignDocumentRepository documents,
			EsignAPIVersionRepository apiVersions, ESPPurposeRepository purposes) {
		this.applications = applications;
		this.reviews = reviews;
		this.timeLine = timeLine;
		this.ekycModes = ekycModes;
		this.documents = documents;
		this.apiVersions = apiVersions;
		this.purposes = purposes;
	}

	@Transactional
	public EsignLicenseeApplication sendBackToLicensee(ReviewApplicationDTO decision, String officer) {
		String remarks = checkedRemarks(decision.getRemarks());
		// The licensee can only edit marked items, so without one they could not correct anything
		if (!marked(decision.getPurpose()) && !marked(decision.getEkycMode()) && !marked(decision.getCoverLetter())
				&& !marked(decision.getEsignAPIVersion()) && !marked(decision.getAuditReport()) && !marked(decision.getCpsDocument())) {
			throw badRequest("Please select at least one item for correction.");
		}

		Long id = applicationId(decision.getEsignLicenseeAppId());
		EsignLicenseeApplication application = applications.findApplicationById(id);
		if (application == null) {
			throw badRequest("Invalid application details.");
		}
		List<ReviewESPApplication> recommendations = reviews.findReviewESPApplicationByStatusAndId(id, "Inactive");
		if (!RECOMMENDED.equals(application.getApplicationStatus()) || recommendations.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, NOT_WAITING);
		}

		// An active review opens the marked items in the licensee's form
		ReviewESPApplication review = recommendations.get(0);
		review.setPurpose(marked(decision.getPurpose()));
		review.setEkycMode(marked(decision.getEkycMode()));
		review.setCoverLetter(marked(decision.getCoverLetter()));
		review.setEsignAPIVersion(marked(decision.getEsignAPIVersion()));
		review.setAuditReport(marked(decision.getAuditReport()));
		review.setCpsDocument(marked(decision.getCpsDocument()));
		review.setCcaRemarks(remarks);
		review.setStatus("Active");
		review.setUpdated(new Date());
		reviews.save(review);

		application.setApplicationStatus(WITH_LICENSEE);
		application.setUpdated(new Date());
		application.setUpdatedBy(EncryptionUtil.encrypt(officer));
		applications.save(application);

		ApplicationTimeLine entry = new ApplicationTimeLine();
		entry.setApplicationStatus(WITH_LICENSEE);
		entry.setEsignLicenseeAppId(application);
		entry.setInitiatedBy(officer);
		timeLine.save(entry);

		// Keep what was reviewed as history, so the corrections are saved next to it and not over it
		ekycModes.changeStatusOfAllEKYCModeByAppIdAndStatus(id, "Review");
		documents.inactiveAllDocumentByAppId(id);
		apiVersions.inactiveAllEsignApiVerByAppId(id);
		purposes.inactiveAllPurposeByAppId(id);
		return application;
	}

	private static boolean marked(Boolean item) {
		return Boolean.TRUE.equals(item);
	}

	private static String checkedRemarks(String value) {
		String remarks = value == null ? "" : value.trim();
		if (remarks.isEmpty()) {
			throw badRequest("Kindly provide your remarks.");
		}
		if (!remarks.matches("[A-Za-z0-9,./ ]+")) {
			throw badRequest("Only alphabets, numbers and the characters ,./ are allowed.");
		}
		if (remarks.length() < 3 || remarks.length() > 500) {
			throw badRequest("The length must be between 3 and 500 characters.");
		}
		return remarks;
	}

	private static Long applicationId(String encrypted) {
		try {
			return Long.valueOf(EncryptionUtil.decrypt(encrypted));
		} catch (RuntimeException e) {
			throw badRequest("Invalid application details.");
		}
	}

	private static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
