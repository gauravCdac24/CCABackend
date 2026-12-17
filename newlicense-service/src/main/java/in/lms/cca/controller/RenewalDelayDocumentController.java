package in.lms.cca.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import in.lms.cca.entity.ApplicationDocument;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.service.ApplicationDocumentService;
import in.lms.cca.service.IIntentApplicationService;
import in.lms.cca.service.impl.RenewalWindowGuard;
import in.lms.cca.util.api.IndividualApplicationFormAPIs;
import in.lms.cca.util.api.NewLicenseServiceAPIs;
import in.lms.cca.util.global.ApplicationStatusUtil;
import in.lms.cca.util.global.DocumentFileUtil;
import in.lms.cca.util.global.EncryptionUtil;

/** Delay of Renewal document, needed for a renewal in the last 45 days of a license or during an extension. */
@RestController
@RequestMapping(NewLicenseServiceAPIs.NEW_LICENSE_SERVICE_BASE_URL)
@CrossOrigin
public class RenewalDelayDocumentController {

	private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

	@Autowired
	private IIntentApplicationService intentAppServ;

	@Autowired
	private ApplicationDocumentService applicationDocumentService;

	@Autowired
	private RenewalWindowGuard renewalWindowGuard;

	@PostMapping(value = IndividualApplicationFormAPIs.UPLOAD_DELAY_OF_RENEWAL_DOCUMENT, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> uploadDelayDocument(@RequestParam("userName") String userName,
			@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return new ResponseEntity<>("Upload the Delay of Renewal document.", HttpStatus.BAD_REQUEST);
		}
		if (file.getSize() > MAX_FILE_BYTES) {
			return new ResponseEntity<>("The document must be 5 MB or smaller.", HttpStatus.BAD_REQUEST);
		}
		String originalName = file.getOriginalFilename();
		if (originalName == null || !originalName.toLowerCase().endsWith(".pdf")) {
			return new ResponseEntity<>("Upload the document as a PDF file.", HttpStatus.BAD_REQUEST);
		}

		IntentApplication intentApp = intentAppServ.findIntentAppById(userName);
		if (intentApp == null) {
			return new ResponseEntity<>("Application not found.", HttpStatus.NOT_FOUND);
		}
		if (!ApplicationStatusUtil.isLicenseIssued(intentApp.getApplicationStatus())) {
			return new ResponseEntity<>("This renewal application has already been submitted.", HttpStatus.CONFLICT);
		}
		ResponseEntity<String> blocked = renewalWindowGuard.blockIfCannotUpload(intentApp);
		if (blocked != null) {
			return blocked;
		}

		try {
			String savedName = DocumentFileUtil.saveFile(file, "DelayOfRenewal", intentApp.getIntentAppId().toString(),
					"AdditionalDocument/Document");
			if (savedName == null) {
				return uploadFailed();
			}

			List<ApplicationDocument> existing = applicationDocumentService
					.findIntentWithoutStatusAppById(intentApp.getIntentAppId());

			String uploadedBy = EncryptionUtil.encrypt(userName);
			ApplicationDocument document = new ApplicationDocument();
			document.setDocumentTitle(RenewalWindowGuard.DELAY_DOCUMENT_TITLE);
			document.setFileName(savedName);
			document.setIntentAppId(intentApp);
			document.setStatus("Active");
			document.setCreatedBy(uploadedBy);
			document.setUpdatedBy(uploadedBy);
			if (applicationDocumentService.addApplicationDocument(document).isEmpty()) {
				return uploadFailed();
			}

			// The new file replaces the one uploaded before it
			for (ApplicationDocument previous : existing) {
				if (RenewalWindowGuard.isActiveDelayDocument(previous)) {
					previous.setStatus("Inactive");
					previous.setUpdatedBy(uploadedBy);
					applicationDocumentService.updateApplicationDocument(previous);
				}
			}
			return new ResponseEntity<>("Delay of Renewal document uploaded.", HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return uploadFailed();
		}
	}

	private ResponseEntity<String> uploadFailed() {
		return new ResponseEntity<>("Unable to upload the Delay of Renewal document. Please try again later.",
				HttpStatus.INTERNAL_SERVER_ERROR);
	}
}
