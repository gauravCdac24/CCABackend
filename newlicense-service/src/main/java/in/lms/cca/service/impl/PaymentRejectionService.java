package in.lms.cca.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.entity.ApplicationTimeLine;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.entity.PaymentProof;
import in.lms.cca.repository.ApplicationTimeLineRepository;
import in.lms.cca.repository.IntentApplicationRepository;
import in.lms.cca.repository.PaymentProofRepository;
import in.lms.cca.service.LicenseAcquisitionWorkflowService;
import in.lms.cca.util.global.ApplicationStatusUtil;
import in.lms.cca.util.global.EncryptionUtil;

/** Rejects an uploaded payment proof and lets the applicant upload a corrected one. */
@Service
public class PaymentRejectionService {

	public static final String REJECTED = "Rejected";
	public static final int MAX_REASON_LENGTH = 500;

	private static final String ACTIVE = "Active";

	private final IntentApplicationRepository applications;
	private final PaymentProofRepository proofs;
	private final ApplicationTimeLineRepository timeline;
	private final LicenseAcquisitionWorkflowService workflow;

	public PaymentRejectionService(IntentApplicationRepository applications, PaymentProofRepository proofs,
			ApplicationTimeLineRepository timeline, LicenseAcquisitionWorkflowService workflow) {
		this.applications = applications;
		this.proofs = proofs;
		this.timeline = timeline;
		this.workflow = workflow;
	}

	@Transactional
	public IntentApplication reject(Long intentAppId, String reason, String officer) {
		String trimmedReason = reason == null ? "" : reason.trim();
		if (trimmedReason.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reason for rejection is required.");
		}
		if (trimmedReason.length() > MAX_REASON_LENGTH) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Reason for rejection must be " + MAX_REASON_LENGTH + " characters or less.");
		}
		if (officer == null || officer.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Officer username is required.");
		}
		IntentApplication application = applications.findByIntentAppId(intentAppId);
		if (application == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found.");
		}
		List<PaymentProof> activeProofs = proofs.findAllByIntentAppId(intentAppId).stream()
				.filter(proof -> ACTIVE.equalsIgnoreCase(proof.getStatus()))
				.toList();
		if (!ApplicationStatusUtil.isPaymentProofReceived(application.getApplicationStatus())
				|| workflow.isPaymentVerificationCompleted(intentAppId) || activeProofs.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"This payment is no longer waiting for verification.");
		}

		String rejectedBy = EncryptionUtil.encrypt(officer);
		for (PaymentProof proof : activeProofs) {
			proof.setStatus(REJECTED);
			proof.setRejectionReason(trimmedReason);
			proof.setUpdatedBy(rejectedBy);
		}
		proofs.saveAll(activeProofs);

		// "Fee Payment" is the step at which the applicant uploads the payment proof
		application.setApplicationStatus(ApplicationStatusUtil.FEE_PAYMENT);
		applications.save(application);

		ApplicationTimeLine entry = new ApplicationTimeLine();
		entry.setApplicationStatus(ApplicationStatusUtil.PAYMENT_PROOF_REJECTED);
		entry.setInitiatedBy(rejectedBy);
		entry.setIntentAppId(application);
		timeline.save(entry);
		return application;
	}

	/** The applicant's latest payment proof, if it was rejected and has not been replaced. */
	@Transactional(readOnly = true)
	public Optional<PaymentProof> findOpenRejection(Long intentAppId) {
		return proofs.findAllByIntentAppId(intentAppId).stream()
				.max(Comparator.comparing(PaymentProof::getPaymentProofId))
				.filter(proof -> REJECTED.equalsIgnoreCase(proof.getStatus()));
	}
}
