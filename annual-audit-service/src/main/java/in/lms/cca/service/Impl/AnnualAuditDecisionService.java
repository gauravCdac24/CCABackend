package in.lms.cca.service.Impl;

import java.util.Date;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.entity.AnnualAuditScheduleEntity;
import in.lms.cca.entity.AuditShortComingsEntity;
import in.lms.cca.entity.LicenseeAuditEntity;
import in.lms.cca.repository.AuditShortComingsRepository;
import in.lms.cca.repository.LicenseeAuditRepository;
import in.lms.cca.service.ApplicationAuditService;
import in.lms.cca.util.global.Constant;

/**
 * Decisions of the review committee and of CCA on an annual audit. They only change the audit's own
 * schedule: the licensee's original license application is finished and must keep its status.
 */
@Service
public class AnnualAuditDecisionService {

	static final String COMMITTEE_REJECTION = "COMMITTEE_REJECTION";
	static final String COMMITTEE_APPROVAL = "COMMITTEE_APPROVAL";
	static final String CCA_RESET = "CCA_RESET";

	private final ApplicationAuditService applicationAuditService;
	private final LicenseeAuditRepository scheduleRepository;
	private final AuditShortComingsRepository shortComingsRepository;

	public AnnualAuditDecisionService(ApplicationAuditService applicationAuditService,
			LicenseeAuditRepository scheduleRepository, AuditShortComingsRepository shortComingsRepository) {
		this.applicationAuditService = applicationAuditService;
		this.scheduleRepository = scheduleRepository;
		this.shortComingsRepository = shortComingsRepository;
	}

	@Transactional
	public void approveByCommittee(String userName, String remarks) {
		LicenseeAuditEntity audit = requireAudit(userName);
		AnnualAuditScheduleEntity schedule = requireSchedule(audit, Constant.STATUS_REVIEW_NC_REPORT);
		saveCommitteeRemarks(audit, remarks, COMMITTEE_APPROVAL);
		changeStatus(schedule, Constant.STATUS_PENDING_CCA_APPROVAL);
	}

	/** CCA's final approval after the Review Committee: the annual audit is granted. */
	@Transactional
	public void approveByCca(String userName) {
		AnnualAuditScheduleEntity schedule = requireSchedule(requireAudit(userName), Constant.STATUS_PENDING_CCA_APPROVAL);
		schedule.setDateOfCompletion(new Date());
		changeStatus(schedule, Constant.STATUS_COMPLETED);
	}

	/** Back to the licensee, or on to CCA when the committee recommends rejection. */
	@Transactional
	public void rejectByCommittee(String userName, String remarks, boolean recommendRejection) {
		if (remarks == null || remarks.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter the remarks.");
		}
		LicenseeAuditEntity audit = requireAudit(userName);
		AnnualAuditScheduleEntity schedule = requireSchedule(audit, Constant.STATUS_REVIEW_NC_REPORT);
		saveCommitteeRemarks(audit, remarks, COMMITTEE_REJECTION);
		changeStatus(schedule, recommendRejection ? Constant.STATUS_SEND_TO_REJECTION : Constant.STATUS_NC_ISSUED);
	}

	@Transactional
	public void approveRejectionByCca(String userName) {
		changeStatus(requireSchedule(requireAudit(userName), Constant.STATUS_SEND_TO_REJECTION),
				Constant.STATUS_REJECTED);
	}

	/** Back to the licensee; the committee's earlier rejections no longer count. */
	@Transactional
	public void sendBackByCca(String userName) {
		LicenseeAuditEntity audit = requireAudit(userName);
		AnnualAuditScheduleEntity schedule = audit.getAuditScheduleId() != null
				&& Constant.STATUS_PENDING_CCA_APPROVAL.equalsIgnoreCase(audit.getAuditScheduleId().getStatus())
						? requireSchedule(audit, Constant.STATUS_PENDING_CCA_APPROVAL)
						: requireSchedule(audit, Constant.STATUS_SEND_TO_REJECTION);
		for (AuditShortComingsEntity record : shortComingsRepository.findByAuditsId(audit.getLicenseeAuditId())) {
			if (!COMMITTEE_APPROVAL.equals(record.getShortcomings())) {
				record.setShortcomings(CCA_RESET);
				record.setStatus("Inactive");
				record.setUpdated(new Date());
				shortComingsRepository.save(record);
			}
		}
		changeStatus(schedule, Constant.STATUS_NC_ISSUED);
	}

	private LicenseeAuditEntity requireAudit(String userName) {
		LicenseeAuditEntity audit = applicationAuditService.getByApplicantUserName(userName);
		if (audit == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The annual audit was not found.");
		}
		return audit;
	}

	private AnnualAuditScheduleEntity requireSchedule(LicenseeAuditEntity audit, String expectedStatus) {
		AnnualAuditScheduleEntity schedule = audit.getAuditScheduleId();
		if (schedule == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The annual audit schedule was not found.");
		}
		if (!expectedStatus.equalsIgnoreCase(schedule.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"This annual audit is not waiting for this decision. Its current status is \"" + schedule.getStatus() + "\".");
		}
		return schedule;
	}

	private void saveCommitteeRemarks(LicenseeAuditEntity audit, String remarks, String decision) {
		AuditShortComingsEntity previous = shortComingsRepository.getByAuditId(audit);
		if (previous != null) {
			previous.setStatus("Inactive");
			previous.setUpdated(new Date());
			shortComingsRepository.save(previous);
		}
		AuditShortComingsEntity record = new AuditShortComingsEntity();
		record.setLicenseeAuditId(audit);
		record.setRemarks(remarks);
		record.setShortcomings(decision);
		record.setStatus("Active");
		shortComingsRepository.save(record);
	}

	private void changeStatus(AnnualAuditScheduleEntity schedule, String status) {
		schedule.setStatus(status);
		schedule.setUpdated(new Date());
		scheduleRepository.save(schedule);
	}
}
