package in.lms.cca.service.Impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import in.lms.cca.dto.AnnualAuditWorkflowDTO;
import in.lms.cca.entity.*;
import in.lms.cca.repository.*;
import in.lms.cca.service.*;

/** Decisions on an annual audit, checked together with the workflow the list pages show afterwards. */
class AnnualAuditDecisionTest {

	private static final String USER = "UCCA1";

	private final AnnualAuditScheduleEntity schedule = new AnnualAuditScheduleEntity();
	private final List<AuditShortComingsEntity> records = new ArrayList<>();
	private final AuditShortComingsRepository shortComings = mock(AuditShortComingsRepository.class);
	private AnnualAuditDecisionService decisions;
	private AnnualAuditWorkflowServiceImpl workflow;

	@BeforeEach
	void setUp() {
		schedule.setAuditScheduleId(5L);
		schedule.setUserName(USER);
		schedule.setScheduleStartDate(new Date(0));
		schedule.setStatus("Review NC Report");
		LicenseeAuditEntity audit = new LicenseeAuditEntity();
		audit.setLicenseeAuditId(7L);
		audit.setApplicantUserName(USER);
		audit.setAuditScheduleId(schedule);

		ApplicationAuditService audits = mock(ApplicationAuditService.class);
		when(audits.getByApplicantUserName(USER)).thenReturn(audit);
		when(audits.findActiveByAuditScheduleId(5L)).thenReturn(audit);
		when(shortComings.findByAuditsId(7L)).thenReturn(records);
		when(shortComings.save(any())).thenAnswer(call -> {
			if (!records.contains(call.getArgument(0))) {
				records.add(call.getArgument(0));
			}
			return call.getArgument(0);
		});
		decisions = new AnnualAuditDecisionService(audits, mock(LicenseeAuditRepository.class), shortComings);

		AuditAgencySelectionEntity selection = new AuditAgencySelectionEntity();
		selection.setStatus("Active");
		AuditAgencySelectionService selections = mock(AuditAgencySelectionService.class);
		when(selections.findbyAuditId(audit)).thenReturn(selection);
		ApplicationAuditorsEntity auditor = new ApplicationAuditorsEntity();
		auditor.setRemarks("ok");
		ApplicationAuditorsRepository auditors = mock(ApplicationAuditorsRepository.class);
		when(auditors.getAllDataByAuditId(7L)).thenReturn(List.of(auditor));
		when(auditors.findAllByLicenseeAuditId(7L)).thenReturn(List.of(auditor));
		AuditScheduleRepository scopes = mock(AuditScheduleRepository.class);
		when(scopes.getAllDataByAuditId(7L)).thenReturn(List.of(new AuditScheduleEntity()));
		LicenseeAuditservice schedules = mock(LicenseeAuditservice.class);
		when(schedules.getAnnualAuditScheduleById(5L)).thenReturn(Optional.of(schedule));
		when(schedules.getStartedAnnualAuditDetailsByUsername(USER)).thenAnswer(call -> new ArrayList<>(List.of(schedule)));
		// Responses of the first round stay saved
		ApplicationActionTakenService actions = mock(ApplicationActionTakenService.class);
		when(actions.getAllApplicationTakenAnyStatus(USER)).thenReturn(List.of(new ApplicantActionTakenEntity()));

		workflow = new AnnualAuditWorkflowServiceImpl();
		ReflectionTestUtils.setField(workflow, "licenseeAuditservice", schedules);
		ReflectionTestUtils.setField(workflow, "applicationAuditService", audits);
		ReflectionTestUtils.setField(workflow, "auditAgencySelectionService", selections);
		ReflectionTestUtils.setField(workflow, "applicationAuditorsRepository", auditors);
		ReflectionTestUtils.setField(workflow, "auditScheduleRepository", scopes);
		ReflectionTestUtils.setField(workflow, "auditReportDocumentRepository", mock(AuditReportDocumentRepository.class));
		ReflectionTestUtils.setField(workflow, "auditNCSRepository", mock(AuditNCSRepository.class));
		ReflectionTestUtils.setField(workflow, "actionTakenService", actions);
		ReflectionTestUtils.setField(workflow, "auditReportCriteriaService", mock(AuditReportCriteriaService.class));
	}

	private AnnualAuditWorkflowDTO as(String role) {
		return workflow.buildWorkflow(schedule, role);
	}

	@Test
	void approvalCompletesTheAudit() {
		decisions.approveByCommittee(USER, "");
		assertEquals("Completed", schedule.getStatus());
		assertNotNull(schedule.getDateOfCompletion());
		assertEquals("COMPLETED", as("REVIEW_COMMITTEE").getScheduleState());
	}

	@Test
	void sentBackAuditWaitsForTheLicenseeDespiteEarlierResponses() {
		decisions.rejectByCommittee(USER, "fix", false);
		assertEquals("NC_ACTION", as("LICENSEE").getCurrentStep());
		assertEquals(List.of("VIEW"), as("AUDIT_AGENCY").getAllowedActions());
		assertEquals(List.of("VIEW"), as("REVIEW_COMMITTEE").getAllowedActions());
		assertEquals("NC Issued By Auditor", schedule.getStatus());

		schedule.setStatus("NC Action taken By Applicant");
		assertEquals(List.of("VERIFY_NC"), as("AUDIT_AGENCY").getAllowedActions());
	}

	@Test
	void recommendedRejectionGoesToCca() {
		decisions.rejectByCommittee(USER, "no", true);
		assertEquals("Send To Rejection", schedule.getStatus());
		assertEquals(List.of("REVIEW_REJECTION", "VIEW"), as("CCA").getAllowedActions());
		assertFalse(as("CCA").isReadOnly());
		assertEquals(List.of("VIEW"), as("REVIEW_COMMITTEE").getAllowedActions());
		assertEquals("Send To Rejection", schedule.getStatus());
	}

	@Test
	void ccaApprovesTheRejection() {
		decisions.rejectByCommittee(USER, "no", true);
		decisions.approveRejectionByCca(USER);
		assertEquals("Rejected", schedule.getStatus());
		assertEquals("REJECTED", as("CCA").getScheduleState());
		assertEquals(List.of("VIEW"), as("CCA").getAllowedActions());
		assertNull(workflow.resolveActiveScheduleId(USER));
		assertEquals("Rejected", schedule.getStatus());
	}

	@Test
	void ccaSendsBackAndResetsTheAttempts() {
		decisions.rejectByCommittee(USER, "no", true);
		decisions.sendBackByCca(USER);
		assertEquals("NC_ACTION", as("LICENSEE").getCurrentStep());
		assertEquals("CCA_RESET", records.get(0).getShortcomings());
	}

	@Test
	void decisionsOutOfTurnAreRefused() {
		assertEquals(409, refusal(() -> decisions.approveRejectionByCca(USER)));
		assertEquals(409, refusal(() -> decisions.sendBackByCca(USER)));
		assertEquals(400, refusal(() -> decisions.rejectByCommittee(USER, " ", false)));
		decisions.rejectByCommittee(USER, "no", true);
		assertEquals(409, refusal(() -> decisions.approveByCommittee(USER, "ok")));
		assertEquals(404, refusal(() -> decisions.approveByCommittee("OTHER", "ok")));
	}

	private static int refusal(Runnable decision) {
		return assertThrows(ResponseStatusException.class, decision::run).getStatusCode().value();
	}
}
