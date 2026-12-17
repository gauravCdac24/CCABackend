package in.lms.cca.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.dto.RenewalWindowView;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.payload.NotificationsRequest;
import in.lms.cca.service.INotificationClientService;
import in.lms.cca.service.impl.CcaOfficerClient;
import in.lms.cca.service.impl.PaymentRejectionService;
import in.lms.cca.service.impl.RenewalWindowClient;
import in.lms.cca.util.api.IndividualApplicationFormAPIs;
import in.lms.cca.util.api.NewLicenseServiceAPIs;
import in.lms.cca.util.global.EncryptionUtil;

/** Rejection of a payment proof by the CCA officer, and its reason for the applicant. */
@RestController
@RequestMapping(NewLicenseServiceAPIs.NEW_LICENSE_SERVICE_BASE_URL)
@CrossOrigin
public class PaymentRejectionController {

	@Autowired
	private PaymentRejectionService paymentRejectionService;

	@Autowired
	private INotificationClientService notificationServ;

	@Autowired
	private RenewalWindowClient renewalWindowClient;

	@Autowired
	private CcaOfficerClient ccaOfficerClient;

	@PostMapping(IndividualApplicationFormAPIs.REJECT_PAYMENT_PROOF)
	public ResponseEntity<?> rejectPaymentProof(@RequestParam("id") String id, @RequestParam("reason") String reason) {
		try {
			String officer = ccaOfficerClient.requireOfficer();
			Long intentAppId = decryptId(id);
			if (intentAppId == null) {
				return new ResponseEntity<>("Invalid application.", HttpStatus.BAD_REQUEST);
			}
			IntentApplication application = paymentRejectionService.reject(intentAppId, reason, officer);
			notifyApplicant(application, reason.trim());
			return ResponseEntity.ok("Payment proof rejected. The applicant can now upload a corrected payment proof.");
		} catch (ResponseStatusException e) {
			return new ResponseEntity<>(e.getReason(), e.getStatusCode());
		}
	}

	/** Reason and date of the rejection the applicant still has to act on; empty when there is none. */
	@GetMapping(IndividualApplicationFormAPIs.GET_PAYMENT_REJECTION)
	public ResponseEntity<?> getPaymentRejection(@RequestParam("id") String id) {
		Long intentAppId = decryptId(id);
		if (intentAppId == null) {
			return new ResponseEntity<>("Invalid application.", HttpStatus.BAD_REQUEST);
		}
		Map<String, Object> rejection = new HashMap<>();
		paymentRejectionService.findOpenRejection(intentAppId).ifPresent(proof -> {
			rejection.put("reason", proof.getRejectionReason());
			rejection.put("rejectedOn", proof.getUpdated());
		});
		return ResponseEntity.ok(rejection);
	}

	private Long decryptId(String id) {
		try {
			return Long.valueOf(EncryptionUtil.decrypt(id));
		} catch (RuntimeException e) {
			return null;
		}
	}

	private void notifyApplicant(IntentApplication application, String reason) {
		try {
			String username = application.getUserName();
			String decrypted = EncryptionUtil.decrypt(username);
			if (decrypted != null) {
				username = decrypted;
			}
			NotificationsRequest notification = new NotificationsRequest();
			notification.setUsername(username);
			notification.setSubject("CCA: Payment Proof Rejected - Action Required");
			notification.setMessage("Dear Applicant, your payment proof has been rejected by the Office of CCA. Reason: "
					+ reason + " Please login and upload a corrected payment proof. CCA-MeitY");
			notification.setNotificationType("Email & Dashboard");
			notification.setRole(hasLicense(username) ? "ROLE_LICENSEE" : "ROLE_APPLICANT");
			notification.setNotificationDescription(
					"Payment proof rejected. Please check the reason and upload a corrected payment proof.");
			notificationServ.sendNotification(notification);
		} catch (RuntimeException e) {
			System.err.println("Payment rejection notification skipped: " + e.getMessage());
		}
	}

	/** Someone renewing a license works in the licensee portal, which shows only licensee notifications. */
	private boolean hasLicense(String username) {
		try {
			RenewalWindowView window = renewalWindowClient.window(username);
			return window != null && window.getIssueDate() != null;
		} catch (RuntimeException e) {
			return false;
		}
	}
}
