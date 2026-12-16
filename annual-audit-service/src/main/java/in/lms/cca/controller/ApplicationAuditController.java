package in.lms.cca.controller;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.itextpdf.html2pdf.ConverterProperties;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.utils.PdfMerger;

import in.lms.cca.dto.AnnualAuditAgencySelectionListDTO;
import in.lms.cca.dto.AnnualAuditScheduleDTO;
import in.lms.cca.dto.AnnualAuditWorkflowDTO;
import in.lms.cca.entity.AnnualAuditScheduleEntity;
import in.lms.cca.entity.ApplicantActionTakenEntity;
import in.lms.cca.entity.ApplicantShortcomingsReportEntity;
import in.lms.cca.entity.ApplicationAuditorsEntity;
import in.lms.cca.entity.AuditAgencySelectionEntity;
import in.lms.cca.entity.AuditNCSEntity;
import in.lms.cca.entity.AuditReportCriteriaEntity;
import in.lms.cca.entity.AuditReportDocumentEntity;
import in.lms.cca.entity.AuditScheduleEntity;
import in.lms.cca.entity.AuditShortComingsEntity;
import in.lms.cca.entity.LicenseeAuditEntity;
import in.lms.cca.payload.AuditAgencyFormDto;
import in.lms.cca.payload.AuditControlPayload;
import in.lms.cca.payload.AuditCriteriaPayload;
import in.lms.cca.payload.AuditParameterPayload;
import in.lms.cca.payload.AuditReportDocumentPayload;
import in.lms.cca.payload.AuditSubCriteriaPayload;
import in.lms.cca.payload.AuditorControlsNC;
import in.lms.cca.payload.NotificationsRequest;
import in.lms.cca.payload.UserLoginDTO;
import in.lms.cca.service.AnnualAuditScheduleListService;
import in.lms.cca.service.AnnualAuditWorkflowService;
import in.lms.cca.service.ApplicantShortcomingsReportService;
import in.lms.cca.service.ApplicationActionTakenService;
import in.lms.cca.service.Impl.AnnualAuditWorkflowServiceImpl;
import in.lms.cca.service.ApplicationAuditService;
import in.lms.cca.service.ApplicationAuditorsService;
import in.lms.cca.service.AuditAgencySelectionService;
import in.lms.cca.service.AuditNCSService;
import in.lms.cca.service.AuditReportCriteriaService;
import in.lms.cca.service.AuditReportDocumentService;
import in.lms.cca.service.AuditScheduleService;
import in.lms.cca.service.AuditShortComingsService;
import in.lms.cca.service.LicenseeAuditservice;
import in.lms.cca.service.Impl.NotificationClientServiceImpl;
import in.lms.cca.util.api.AuditServiceAPIs;
import in.lms.cca.util.global.Constant;
import in.lms.cca.util.global.AnnualAuditContext;
import in.lms.cca.util.global.EncryptionUtil;
import in.lms.cca.util.global.SmsTemplateKey;
import in.lms.cca.util.golbal.DocumentFileUtil;
import jakarta.ws.rs.core.HttpHeaders;

@RestController
@CrossOrigin
@RequestMapping(AuditServiceAPIs.AUDIT_SERVICE_BASE_URL)
public class ApplicationAuditController {

	@Autowired
	private ApplicationAuditService applicationAuditServ;

	@Autowired
	private ApplicationAuditorsService applicationAuditorsService;

	@Autowired
	private AuditScheduleService auditScheduleService;

	@Autowired
	private AuditReportCriteriaService auditReportCriteriaService;

	@Autowired
	private NotificationClientServiceImpl notificationServ;

	@Autowired
	private AuditNCSService auditNCSService;
	
	@Autowired
	private AuditReportDocumentService auditReportDocumentService;

	@Autowired
	private AuditAgencySelectionService selectionServ;
	
	@Autowired
	private AuditShortComingsService auditShortComingsService;
	
	@Autowired
	private ApplicantShortcomingsReportService applicantShortcomingsReportService;
	
	
	@Autowired
	private LicenseeAuditservice licenseeAuditservice;

	@Autowired
	private ApplicationActionTakenService actionTakenService;

	@Autowired
	private AnnualAuditWorkflowService annualAuditWorkflowService;

	@Autowired
	private AnnualAuditScheduleListService annualAuditScheduleListService;
	
	
	
	@PostMapping(value = "/licensee-audit")
	public ResponseEntity<?> submitLicenseeAuditForm(@RequestBody AnnualAuditScheduleDTO annualAuditScheduleDTO ) {

		try {
			
			System.out.println("annualAuditScheduleDTO=-=---0=->"+annualAuditScheduleDTO);
			
			AnnualAuditScheduleEntity newAnnualAuditScheduleEntity = new AnnualAuditScheduleEntity();
			
			String startDateString = annualAuditScheduleDTO.getStartDate(); // e.g. "2024-12-28"

			if (startDateString != null && !startDateString.isBlank() && !"-".equals(startDateString.trim())) {
			    Date startDate = parseAnnualAuditStartDate(startDateString.trim());
			    if (startDate == null) {
			    	return new ResponseEntity<>(
			    			"Invalid annual audit start date. Please select the date again.",
			    			HttpStatus.BAD_REQUEST);
			    }
			    System.out.println("Parsed startDate ---> " + startDate);
			    newAnnualAuditScheduleEntity.setScheduleStartDate(startDate);
			} else {
				return new ResponseEntity<>(
						"Please select the annual audit start date.",
						HttpStatus.BAD_REQUEST);
			}
		            newAnnualAuditScheduleEntity.setLicenseId(annualAuditScheduleDTO.getLicenseId());
		            newAnnualAuditScheduleEntity.setUserName(annualAuditScheduleDTO.getUserName());
			       newAnnualAuditScheduleEntity.setStatus("Initiated");
			       
			    // Construct the notification
					String title = "Annual Audit Date";
					String message = "Dear Licensee,  Please verify your Date to schedule your audit agency : "+annualAuditScheduleDTO.getStartDate();

					NotificationsRequest notification = new NotificationsRequest();
					notification.setUsername(annualAuditScheduleDTO.getUserName());
					notification.setMessage(message);
					notification.setSubject(title);
					notification.setNotificationType("Email & Dashboard");
					notification.setNotificationDescription("Annual Audit Date");
					notification.setRole("ROLE_LICENSEE");
			       
					  notificationServ.sendNotification(notification);
			
			Optional<AnnualAuditScheduleEntity> c = licenseeAuditservice.addAnnualAudit(newAnnualAuditScheduleEntity);
			System.out.println(c.toString());
			if(c.isEmpty())
				return new ResponseEntity<>("An error occurred while saving the Audit Schedule. Please Try again to save.", HttpStatus.OK);
			return new ResponseEntity<>("Audit Schedule successfully added.", HttpStatus.OK);
		}catch(Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>("An error occurred while saving the Audit Schedule. Please Try again.", HttpStatus.BAD_REQUEST);
		}
		
		
	}
	
	
	@GetMapping(value="/get-annual-audit-started")
	public ResponseEntity<?> getAnnualAuditStartDateByUsername(@RequestParam("id")String username)
	{
		
		System.out.println(username);
		
		try {
		
		String id = username;
		if(EncryptionUtil.decrypt(id) != null)
			id = EncryptionUtil.decrypt(id);
		System.out.println(id);
		List<AnnualAuditScheduleEntity> li = licenseeAuditservice.getAnnualAuditDetailsByUsername(id);
		
		System.out.println(li.size());
		
		String isStarted = "No";
		Date currentDate = new Date();
		
		for (AnnualAuditScheduleEntity schedule : li) {
			if (schedule.getScheduleStartDate() != null
					&& currentDate.compareTo(schedule.getScheduleStartDate()) >= 0) {
				isStarted = "Yes";
				break;
			}
		}
		
		
		
		return new ResponseEntity<>(EncryptionUtil.encrypt(isStarted), HttpStatus.OK);
		
		}catch(Exception e) {
			return new ResponseEntity<>(null, HttpStatus.OK);
		}
				

	}

	@GetMapping(value = "/get-annual-audit-schedule-list")
	public ResponseEntity<?> getAnnualAuditScheduleList(
			@RequestParam(value = "id", required = false) String id,
			@RequestParam(value = "role", defaultValue = "LICENSEE") String role) {
		try {
			String decryptedId = id;
			if (id != null && EncryptionUtil.decrypt(id) != null) {
				decryptedId = EncryptionUtil.decrypt(id);
			}
			return new ResponseEntity<>(
					annualAuditScheduleListService.getScheduleList(decryptedId, role),
					HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(new ArrayList<>(), HttpStatus.OK);
		}
	}

	@GetMapping(value = "/get-annual-audit-schedules-for-agency-selection")
	public ResponseEntity<?> getAnnualAuditSchedulesForAgencySelection(@RequestParam("id") String username) {
		try {
			String id = username;
			if (EncryptionUtil.decrypt(id) != null) {
				id = EncryptionUtil.decrypt(id);
			}

			List<AnnualAuditScheduleEntity> schedules =
					licenseeAuditservice.getStartedAnnualAuditDetailsByUsername(id);
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
			List<AnnualAuditAgencySelectionListDTO> response = new ArrayList<>();

			for (AnnualAuditScheduleEntity schedule : schedules) {
				AnnualAuditAgencySelectionListDTO dto = new AnnualAuditAgencySelectionListDTO();
				dto.setAuditScheduleId(String.valueOf(schedule.getAuditScheduleId()));
				dto.setLicenseId(schedule.getLicenseId());
				dto.setUserName(schedule.getUserName());
				dto.setStatus(schedule.getStatus());
				if (schedule.getScheduleStartDate() != null) {
					dto.setScheduleStartDate(dateFormat.format(schedule.getScheduleStartDate()));
				}

				boolean agencySelected = false;
				LicenseeAuditEntity activeAudit =
						applicationAuditServ.findActiveByAuditScheduleId(schedule.getAuditScheduleId());
				if (activeAudit != null) {
					AuditAgencySelectionEntity selectionEntity = selectionServ.findbyAuditId(activeAudit);
					agencySelected = selectionEntity != null
							&& "Active".equalsIgnoreCase(selectionEntity.getStatus());
				}
				dto.setAgencySelected(agencySelected);

				AnnualAuditWorkflowDTO workflow =
						annualAuditWorkflowService.buildWorkflow(schedule, "LICENSEE");
				dto.setScheduleState(workflow.getScheduleState());
				dto.setCurrentStep(workflow.getCurrentStep());
				dto.setReadOnly(workflow.isReadOnly());
				dto.setAllowedActions(workflow.getAllowedActions());
				response.add(dto);
			}

			return new ResponseEntity<>(response, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(new ArrayList<>(), HttpStatus.OK);
		}
	}

	@GetMapping(value = "/get-annual-audit-workflow-actions")
	public ResponseEntity<?> getAnnualAuditWorkflowActions(
			@RequestParam("id") String username,
			@RequestParam(value = "role", defaultValue = "LICENSEE") String role) {
		try {
			String id = username;
			if (EncryptionUtil.decrypt(id) != null) {
				id = EncryptionUtil.decrypt(id);
			}

			List<AnnualAuditScheduleEntity> schedules =
					licenseeAuditservice.getStartedAnnualAuditDetailsByUsername(id);
			List<AnnualAuditWorkflowDTO> response = new ArrayList<>();
			for (AnnualAuditScheduleEntity schedule : schedules) {
				response.add(annualAuditWorkflowService.buildWorkflow(schedule, role));
			}
			return new ResponseEntity<>(response, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(new ArrayList<>(), HttpStatus.OK);
		}
	}
	
	
	
	
	
	

	@PostMapping(value = "/submit")
	public ResponseEntity<?> submitAuditForm(@ModelAttribute AuditAgencyFormDto auditAgencyFormDto) {
	    try {
	        if (auditAgencyFormDto == null || auditAgencyFormDto.getApplicantUserName() == null
	                || auditAgencyFormDto.getApplicantUserName().isBlank()) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Applicant username is required.");
	        }
	        if (auditAgencyFormDto.getUndertakingFile() == null
	                || auditAgencyFormDto.getUndertakingFile().isEmpty()) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Undertaking file is required.");
	        }
	        List<AuditAgencyFormDto.AuditorDescription> auditorDescriptions =
	                auditAgencyFormDto.getAuditorDesscription();
	        if (auditorDescriptions == null || auditorDescriptions.size() < 2) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                    .body("Minimum 2 Auditor Details are Required");
	        }
	        List<AuditAgencyFormDto.AuditScope> auditScopes = auditAgencyFormDto.getAuditScope();
	        if (auditScopes == null || auditScopes.isEmpty()) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                    .body("Please add at least one audit schedule.");
	        }

	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(auditAgencyFormDto.getApplicantUserName());
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application not found for username: " + auditAgencyFormDto.getApplicantUserName());
	        }

	        List<ApplicationAuditorsEntity> applicationAuditorsEntities = applicationAuditorsService
	                .getAllDataByAuditId(applicationAuditEntity.getLicenseeAuditId());
	        for (ApplicationAuditorsEntity auditorsEntity : applicationAuditorsEntities) {
	            auditorsEntity.setStatus("Inactive");
	            auditorsEntity.setUpdated(new Date());
	            applicationAuditorsService.updateData(auditorsEntity);
	        }

	        // Deactivate existing schedules once (not once per prior auditor row).
	        List<AuditScheduleEntity> existingSchedules = auditScheduleService
	                .getAllDataByAuditId(applicationAuditEntity.getLicenseeAuditId());
	        for (AuditScheduleEntity scheduleEntity : existingSchedules) {
	            scheduleEntity.setStatus("Inactive");
	            scheduleEntity.setUpdated(new Date());
	            auditScheduleService.updateData(scheduleEntity);
	        }

	        String undertakingFilename = DocumentFileUtil.saveFile(auditAgencyFormDto.getUndertakingFile(),
	                "AuditorUndertaking", rnum.toString(), "AuditorUndertaking");
	        if (undertakingFilename == null) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unable to save undertaking file.");
	        }

	        SimpleDateFormat auditorDateFormat = new SimpleDateFormat("yyyy-MM-dd");
	        for (AuditAgencyFormDto.AuditorDescription auditorDescription : auditorDescriptions) {
	            if (auditorDescription.getFile() == null || auditorDescription.getFile().isEmpty()) {
	                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Certificate file is required for each auditor.");
	            }
	            String filename = DocumentFileUtil.saveFile(auditorDescription.getFile(), "AuditorDecription",
	                    rnum.toString(), "AuditorDecription");
	            if (filename == null) {
	                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Unable to save certificate file for auditor "
	                                + auditorDescription.getAuditorName());
	            }

	            ApplicationAuditorsEntity auditorEntity = new ApplicationAuditorsEntity();
	            auditorEntity.setFullName(auditorDescription.getAuditorName());
	            auditorEntity.setCertificationType(auditorDescription.getCertificateType());
	            auditorEntity.setCertificateDocument(filename);
	            auditorEntity.setLicenseeAuditId(applicationAuditEntity);
	            auditorEntity.setUndertakingDocument(undertakingFilename);
	            auditorEntity.setStatus("Active");

	            String expiryRaw = auditorDescription.getCertificateExpiry();
	            if (expiryRaw != null && !expiryRaw.trim().isEmpty()) {
	                try {
	                    auditorEntity.setCertificateExpiry(auditorDateFormat.parse(expiryRaw.trim()));
	                } catch (Exception parseEx) {
	                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
	                            "Invalid certificate expiry date for auditor "
	                                    + auditorDescription.getAuditorName()
	                                    + ". Use yyyy-MM-dd.");
	                }
	            }

	            applicationAuditorsService.processAuditForm(auditorEntity);
	        }

	        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
	        for (AuditAgencyFormDto.AuditScope auditScope : auditScopes) {
	            AuditScheduleEntity auditScheduleEntity = new AuditScheduleEntity();
	            auditScheduleEntity.setAuditType(auditScope.getAuditTitle());
	            auditScheduleEntity.setDescription(auditScope.getDescription());
	            auditScheduleEntity.setLicenseeAuditId(applicationAuditEntity);
	            auditScheduleEntity.setStatus("Active");
	            if (auditScope.getStartDate() != null && !auditScope.getStartDate().isBlank()) {
	                auditScheduleEntity.setStartDate(dateFormat.parse(auditScope.getStartDate().trim()));
	            }
	            if (auditScope.getEndDate() != null && !auditScope.getEndDate().isBlank()) {
	                auditScheduleEntity.setEndDate(dateFormat.parse(auditScope.getEndDate().trim()));
	            }
	            auditScheduleService.saveData(auditScheduleEntity);
	        }

	        // Fresh parity: undertaking submitted → awaiting CCA approval.
	        updateAnnualScheduleStatus(
	        		applicationAuditEntity,
	        		auditAgencyFormDto.getApplicantUserName(),
	        		Constant.STATUS_RECOMMENDED_FOR_AUDIT_AGENCY);

	        return ResponseEntity.ok("Form submitted successfully");

	    } catch (Exception e) {
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error processing form: " + e.getMessage());
	    }
	}

	@GetMapping("/getAuditForm")
	public ResponseEntity<AuditAgencyFormDto> getAuditForm(@RequestParam("userName") String applicantUserName) {
	
		LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
				.getByApplicantUserName(applicantUserName);

		AuditAgencyFormDto auditAgencyFormDto = new AuditAgencyFormDto();

		if (applicationAuditEntity == null) {
			auditAgencyFormDto.setApplicantUserName(applicantUserName);
			auditAgencyFormDto.setAuditorDesscription(new ArrayList<>());
			auditAgencyFormDto.setAuditScope(new ArrayList<>());
			return ResponseEntity.ok(auditAgencyFormDto);
		}
	
		auditAgencyFormDto.setApplicantUserName(applicationAuditEntity.getApplicantUserName());
	

		
		List<ApplicationAuditorsEntity> applicationAuditorsEntities = applicationAuditorsService
				.getAllDataByAuditId(applicationAuditEntity.getLicenseeAuditId());
		List<AuditAgencyFormDto.AuditorDescription> auditorDescriptions = applicationAuditorsEntities.stream()
				.map(entity -> {
					AuditAgencyFormDto.AuditorDescription description = new AuditAgencyFormDto.AuditorDescription();
					description.setAuditorDescriptionId(String.valueOf(entity.getAppAuditorId()));
					description.setAuditorName(entity.getFullName());
					description.setCertificateType(entity.getCertificationType());
					description.setCertificateName(entity.getCertificateDocument());
					auditAgencyFormDto.setUndertakingFileName(entity.getUndertakingDocument());
					Date certificateExpiryDate = entity.getCertificateExpiry(); // Get the Date from entity

					if (certificateExpiryDate != null) {
						SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd"); // Adjust format as needed
						String formattedDate = dateFormat.format(certificateExpiryDate);
						description.setCertificateExpiry(formattedDate);
					} else {

						description.setCertificateExpiry(null);
					}

					return description;
				}).toList();
		auditAgencyFormDto.setAuditorDesscription(auditorDescriptions);

		// Retrieve AuditScheduleEntity and map to DTO
		List<AuditScheduleEntity> auditScheduleEntities = auditScheduleService
				.getAllDataByAuditId(applicationAuditEntity.getLicenseeAuditId());
		List<AuditAgencyFormDto.AuditScope> auditScopes = auditScheduleEntities.stream().map(entity -> {
			AuditAgencyFormDto.AuditScope scope = new AuditAgencyFormDto.AuditScope();
			scope.setAuditScopeId(String.valueOf(entity.getAuditScheduleId()));
			scope.setAuditTitle(entity.getAuditType());
			scope.setDescription(entity.getDescription());
			scope.setStartDate(entity.getStartDate().toString()); // Convert to String if needed
			scope.setEndDate(entity.getEndDate().toString()); // Convert to String if needed
			return scope;
		}).toList();
		auditAgencyFormDto.setAuditScope(auditScopes);

		Long auditScheduleId = resolveAuditScheduleId(applicationAuditEntity);
		String ccaReviewStatus = annualAuditWorkflowService.resolveCcaUndertakingReviewStatus(auditScheduleId);
		auditAgencyFormDto.setCcaUndertakingReviewStatus(ccaReviewStatus);
		boolean reviewCompleted = AnnualAuditWorkflowServiceImpl.CCA_REVIEW_APPROVED.equals(ccaReviewStatus)
				|| AnnualAuditWorkflowServiceImpl.CCA_REVIEW_REJECTED.equals(ccaReviewStatus);
		auditAgencyFormDto.setReadOnly(reviewCompleted);
		if (!applicationAuditorsEntities.isEmpty()) {
			applicationAuditorsEntities.stream()
					.filter(auditor -> auditor.getRemarks() != null && !auditor.getRemarks().isBlank())
					.findFirst()
					.ifPresent(auditor -> auditAgencyFormDto.setRemark(auditor.getRemarks()));
		}

		return ResponseEntity.ok(auditAgencyFormDto);
	}

	private Long resolveAuditScheduleId(LicenseeAuditEntity applicationAuditEntity) {
		if (applicationAuditEntity != null && applicationAuditEntity.getAuditScheduleId() != null) {
			return applicationAuditEntity.getAuditScheduleId().getAuditScheduleId();
		}
		return AnnualAuditContext.getAuditScheduleId();
	}

	private ResponseEntity<?> validateCcaUndertakingReviewPending(String applicantUserName) {
		LicenseeAuditEntity applicationAuditEntity =
				applicationAuditServ.getByApplicantUserName(applicantUserName);
		if (applicationAuditEntity == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application audit not found.");
		}
		String reviewStatus = annualAuditWorkflowService
				.resolveCcaUndertakingReviewStatus(resolveAuditScheduleId(applicationAuditEntity));
		if (!AnnualAuditWorkflowServiceImpl.CCA_REVIEW_PENDING.equals(reviewStatus)) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body("CCA undertaking review is already completed for this annual audit.");
		}
		return null;
	}

	@GetMapping("/downloadFile")
	public ResponseEntity<Resource> viewFile(@RequestParam("id") String cpsDocuId) {
		System.out.println(cpsDocuId);
		String id = EncryptionUtil.decrypt(cpsDocuId);

		System.out.println(id);
		try {
			Optional<ApplicationAuditorsEntity> cpsDocumentOpt = applicationAuditorsService
					.downloadfile(Long.parseLong(id));

			if (cpsDocumentOpt.isPresent()) {
				ApplicationAuditorsEntity c = cpsDocumentOpt.get();
				System.out.println(c.getCertificateDocument());
				Path filePath = Paths.get(Constant.REAL_PATH + "//AuditorDecription")
						.resolve(c.getCertificateDocument()).normalize();
				System.out.println(filePath);
				Resource resource = new UrlResource(filePath.toUri());
				System.out.println(resource);
				if (resource.exists()) {
					String contentType = Files.probeContentType(filePath);
					System.out.println(contentType);
					return ResponseEntity.ok()
							.contentType(MediaType
									.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
							.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
							.body(resource);
				} else {
					return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
				}
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@GetMapping("/downloadFiles")
	public ResponseEntity<Resource> viewFiles(@RequestParam("id") String cpsDocuId) {
		String id = EncryptionUtil.decrypt(cpsDocuId);
		try {
			Optional<ApplicationAuditorsEntity> cpsDocumentOpt = applicationAuditorsService.downloadfiles(id);
			if (cpsDocumentOpt.isEmpty()) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}

			ApplicationAuditorsEntity auditor = cpsDocumentOpt.get();
			String undertakingName = auditor.getUndertakingDocument();
			if (undertakingName == null || undertakingName.isBlank()) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}

			Path filePath = Paths.get(Constant.REAL_PATH, "AuditorUndertaking")
					.resolve(undertakingName).normalize();
			Resource resource = new UrlResource(filePath.toUri());
			if (!resource.exists()) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}

			String contentType = Files.probeContentType(filePath);
			return ResponseEntity.ok()
					.contentType(MediaType
							.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
					.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
					.body(resource);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@PostMapping(value = "/approveSubmit")
	public ResponseEntity<?> approveAuditForm(@ModelAttribute AuditAgencyFormDto auditAgencyFormDto) {
		try {
			ResponseEntity<?> validationResponse =
					validateCcaUndertakingReviewPending(auditAgencyFormDto.getApplicantUserName());
			if (validationResponse != null) {
				return validationResponse;
			}

			for (AuditAgencyFormDto.AuditorDescription auditorDescriptions : auditAgencyFormDto
					.getAuditorDesscription()) {

				System.out.println(auditAgencyFormDto.getRemark());

				Optional<ApplicationAuditorsEntity> auditorsOptional = applicationAuditorsService
						.downloadfile(Long.valueOf(auditorDescriptions.getAuditorDescriptionId()));
				ApplicationAuditorsEntity auditorDescriptiones = auditorsOptional.get();
				auditorDescriptiones.setRemarks(auditAgencyFormDto.getRemark());

				applicationAuditorsService.aprovedAuditForm(auditorDescriptiones);
			}

			LicenseeAuditEntity approvedAudit = applicationAuditServ
					.getByApplicantUserName(auditAgencyFormDto.getApplicantUserName());
			updateAnnualScheduleStatus(
					approvedAudit,
					auditAgencyFormDto.getApplicantUserName(),
					Constant.STATUS_APPROVE_FROM_CCA);

			sendAuditAgencySelectionSms(auditAgencyFormDto.getApplicantUserName());

			return ResponseEntity.ok("Form Aproved successfully");

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error processing form: " + e.getMessage());
		}
	}

	@PostMapping(value = "/rejectSubmit")
	public ResponseEntity<?> rejectAuditForm(@ModelAttribute AuditAgencyFormDto auditAgencyFormDto) {
		try {
			ResponseEntity<?> validationResponse =
					validateCcaUndertakingReviewPending(auditAgencyFormDto.getApplicantUserName());
			if (validationResponse != null) {
				return validationResponse;
			}

			for (AuditAgencyFormDto.AuditorDescription auditorDescriptions : auditAgencyFormDto
					.getAuditorDesscription()) {
				Optional<ApplicationAuditorsEntity> auditorsOptional = applicationAuditorsService
						.downloadfile(Long.valueOf(auditorDescriptions.getAuditorDescriptionId()));
				ApplicationAuditorsEntity auditorDescriptiones = auditorsOptional.get();
				auditorDescriptiones.setRemarks(auditAgencyFormDto.getRemark());
				auditorDescriptiones.setStatus("Inactive");

				applicationAuditorsService.aprovedAuditForm(auditorDescriptiones);
			}

			// Iterate through audit scopes and save them individually
			for (AuditAgencyFormDto.AuditScope auditScope : auditAgencyFormDto.getAuditScope()) {
				Optional<AuditScheduleEntity> auditScheduleOptional = auditScheduleService
						.getAllData(Long.valueOf(auditScope.getAuditScopeId()));
				AuditScheduleEntity auditScheduleEntity = auditScheduleOptional.get();
				auditScheduleEntity.setStatus("Inactive");
				auditScheduleService.aprovedData(auditScheduleEntity);
			}

			LicenseeAuditEntity rejectedAudit = applicationAuditServ
					.getByApplicantUserName(auditAgencyFormDto.getApplicantUserName());
			updateAnnualScheduleStatus(
					rejectedAudit,
					auditAgencyFormDto.getApplicantUserName(),
					Constant.STATUS_AGENCY_SELECTION);

			sendAuditAgencySelectionSms(auditAgencyFormDto.getApplicantUserName());

			return ResponseEntity.ok("Form Rejected successfully");

		} catch (Exception e) {
			// Handle any errors
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error processing form: " + e.getMessage());
		}
	}

	/** SMS: Audit Agency Selection — CCA remarks / approve or reject of auditor details. */
	private void sendAuditAgencySelectionSms(String applicantUserName) {
		if (applicantUserName == null || applicantUserName.isBlank()) {
			return;
		}
		try {
			NotificationsRequest notification = new NotificationsRequest();
			notification.setUsername(applicantUserName);
			notification.setSubject("CCA: Audit Agency Selection");
			notification.setMessage(
					"Dear Applicant, CCA has observations in your selection of Audit Agency/ Auditors for the audit, please login and clarify the same at the earliest. CCA-MeitY");
			notification.setNotificationType("Email & SMS");
			notification.setNotificationDescription("CCA reviewed Audit Agency / Auditor selection.");
			notification.setRole("ROLE_APPLICANT");
			notification.setSmsTemplateKey(SmsTemplateKey.AUDIT_AGENCY_SELECTION);
			notification.setSmsVars(List.of("Applicant"));
			notificationServ.sendNotification(notification);
		} catch (Exception e) {
			System.err.println("Audit Agency Selection SMS skipped: " + e.getMessage());
		}
	}

	@PostMapping(value = "/auditor-nc-form")
	public ResponseEntity<?> submitAuditNCForm(@ModelAttribute AuditorControlsNC auditorControlsNC) {
	    Random rand = new Random();
	    Integer rnum = rand.nextInt(1000);

	    try {
	        // Validate mandatory fields
	        if (auditorControlsNC.getApplicantUserName() == null || auditorControlsNC.getFile() == null) {
	            return ResponseEntity.badRequest().body("Applicant User Name and File are required.");
	        }

	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(auditorControlsNC.getApplicantUserName());

	        if (applicationAuditEntity == null) {
	            return ResponseEntity.badRequest().body("Applicant not found.");
	        }
	        String controlId = auditorControlsNC.getControlId();
	        AuditReportCriteriaEntity auditReportCriteriaEntity = auditReportCriteriaService
	                .getAllDataByControlId(controlId, applicationAuditEntity.getLicenseeAuditId());

	        if (auditReportCriteriaEntity == null) {
	            // Save new audit report criteria if not found
	            return saveNewAuditReportCriteria(auditorControlsNC, applicationAuditEntity, rnum);
	        } else{
	          
	            return updateAuditReportCriteria(auditorControlsNC, auditReportCriteriaEntity, rnum);
	        }
	    } catch (IOException e) {
	        // Log the error
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to save file or data.");
	    } catch (Exception e) {
	        // Catch other exceptions and log them
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error occurred.");
	    }
	}

	private ResponseEntity<?> saveNewAuditReportCriteria(AuditorControlsNC auditorControlsNC,
	                                                     LicenseeAuditEntity applicationAuditEntity, Integer rnum) throws IOException {
	    String filename = DocumentFileUtil.saveFile(auditorControlsNC.getFile(), "AuditorNCFile",
	            rnum.toString(), "AuditorNCFile");

	    AuditReportCriteriaEntity newEntity = new AuditReportCriteriaEntity();
	    newEntity.setDocument(filename);
	    newEntity.setLicenseeAuditId(applicationAuditEntity);
	    newEntity.setAuditControlId(auditorControlsNC.getControlId());
	    newEntity.setCompliance(auditorControlsNC.getCompliance());
	    newEntity.setRemarks(auditorControlsNC.getRemarks());
	    newEntity.setStatus("Active");

	    Optional<AuditReportCriteriaEntity> savedEntity = auditReportCriteriaService.saveData(newEntity);

	    if (!savedEntity.isPresent()) {
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("Failed to save audit report criteria.");
	    }

	    return ResponseEntity.ok("Data submitted successfully.");
	}

	private ResponseEntity<?> updateAuditReportCriteria(AuditorControlsNC auditorControlsNC,
	                                                    AuditReportCriteriaEntity existingEntity, Integer rnum) throws IOException {
	    // Delete the old file
	    DocumentFileUtil.deleteFile(auditorControlsNC.getSelectedMultipartFile(), "AuditorNCFile");

	    String newFilename = DocumentFileUtil.saveFile(auditorControlsNC.getFile(), "AuditorNCFile",
	            rnum.toString(), "AuditorNCFile");

	    existingEntity.setDocument(newFilename);
	    existingEntity.setAuditControlId(auditorControlsNC.getControlId());
	    existingEntity.setCompliance(auditorControlsNC.getCompliance());
	    existingEntity.setRemarks(auditorControlsNC.getRemarks());
	    existingEntity.setStatus("Active");
	    existingEntity.setUpdated(new Date());

	    Optional<AuditReportCriteriaEntity> updatedEntity = auditReportCriteriaService.updateData(existingEntity);

	    if (!updatedEntity.isPresent()) {
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("Failed to update audit report criteria.");
	    }

	    return ResponseEntity.ok("Data updated successfully.");
	}

	@GetMapping("/criteriaId")
	public ResponseEntity<?> getByCriteriaId(@RequestParam("id") Long criteriaId) {
		try {
			// Fetch the entity based on the criteriaId
			Optional<AuditReportCriteriaEntity> entity = auditReportCriteriaService.findById(criteriaId);

			// Check if the entity exists
			if (entity.isPresent()) {
				return ResponseEntity.ok(entity.get());
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Criteria not found with ID: " + criteriaId);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while retrieving the data.");
		}
	}

	@GetMapping("/get-all-criteria")
	public ResponseEntity<?> getAllCriteria() {
		try {
			// Fetch all criteria
			List<AuditReportCriteriaEntity> entities = auditReportCriteriaService.getAllData();

			// Check if the list is empty
			if (entities.isEmpty()) {
				return ResponseEntity.status(HttpStatus.NO_CONTENT).body("No criteria found.");
			} else {
				return ResponseEntity.ok(entities);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while retrieving the data.");
		}
	}

	@GetMapping("/get-All-Audit-Report-Criteria-Details")
	public ResponseEntity<?> getByApplicantUserNames(
			@RequestParam("applicantUserName") String applicantUserName) {
		try {
			List<LicenseeAuditEntity> audits = applicationAuditServ.getByApplicantUserNames(applicantUserName);
			if (audits == null || audits.isEmpty()) {
				LicenseeAuditEntity active = applicationAuditServ.getByApplicantUserName(applicantUserName);
				if (active == null) {
					return ResponseEntity.status(HttpStatus.NOT_FOUND)
							.body("Application audit entity not found for username: " + applicantUserName);
				}
				audits = List.of(active);
			}
			// A new active annual audit can be opened after NC controls were saved on the
			// previous row for the same CA. The closure review must still see those controls.
			List<AuditReportCriteriaEntity> combined = new ArrayList<>();
			for (LicenseeAuditEntity audit : audits) {
				if (audit == null || audit.getLicenseeAuditId() == null) {
					continue;
				}
				List<AuditReportCriteriaEntity> rows =
						auditReportCriteriaService.findByAuditId(audit.getLicenseeAuditId());
				if (rows == null || rows.isEmpty()) {
					continue;
				}
				applyOverallAuditorRemarksFallback(rows, audit.getApplicantRemarks());
				combined.addAll(rows);
			}
			return ResponseEntity.ok(combined);
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while retrieving audit report criteria.");
		}
	}

	@GetMapping("/document-name")
	public ResponseEntity<?> getByDocumentName(@RequestParam("documentName") String documentName) {
		try {
			Optional<AuditReportCriteriaEntity> cpsDocumentOpt = auditReportCriteriaService
					.downloadfileBydDocumentName(EncryptionUtil.decrypt(documentName));

			if (cpsDocumentOpt.isPresent()) {
				AuditReportCriteriaEntity c = cpsDocumentOpt.get();
				System.out.println(c.getDocument());
				Path filePath = Paths.get(Constant.REAL_PATH + "//AuditorNCFile").resolve(c.getDocument()).normalize();
				System.out.println(filePath);
				Resource resource = new UrlResource(filePath.toUri());
				System.out.println(resource);
				if (resource.exists()) {
					String contentType = Files.probeContentType(filePath);
					System.out.println(contentType);
					return ResponseEntity.ok()
							.contentType(MediaType
									.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
							.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
							.body(resource);
				} else {
					return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
				}
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@PostMapping("/remarks-applicant-UserName")
	public ResponseEntity<?> getByApplicantUserName(@RequestParam("applicantUserName") String applicantUserName,
			@RequestParam("remarks") String remarks) {

		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Update remarks and timestamp
			applicationAuditEntity.setApplicantRemarks(remarks);
			applicationAuditEntity.setUpdated(new Date());
			applicationAuditServ.updateAuditor(applicationAuditEntity);

			// Retrieve audit report criteria and copy overall auditor remarks onto NC rows
			// so licensee table "Remarks" column is populated (same as fresh audit per-control remarks).
			List<AuditReportCriteriaEntity> auditReportCriteriaEntities = auditReportCriteriaService
					.findByAuditId(applicationAuditEntity.getLicenseeAuditId());
			persistOverallAuditorRemarksOntoCriteria(auditReportCriteriaEntities, remarks);

			updateAnnualScheduleStatus(
					applicationAuditEntity,
					applicantUserName,
					Constant.STATUS_NC_ISSUED);

			// Construct the notification
			String title = "NC Raised By Auditor";
			String message = "Dear Applicant, Some NC Generated Regarding Your Application. Please Check and Take Action: "
					+ remarks;

			NotificationsRequest notification = new NotificationsRequest();
			notification.setUsername(applicantUserName);
			notification.setMessage(message);
			notification.setSubject(title);
			notification.setNotificationType("Email & Dashboard");
			notification.setNotificationDescription("NC Generated By Auditor");
			notification.setRole("ROLE_APPLICANT");

			notificationServ.sendNotification(notification);

			return ResponseEntity.ok("Remarks Updated.");

		} catch (Exception ex) {
			// Log and handle the error
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while processing the request: " + ex.getMessage());
		}
	}

	@GetMapping("/get-all-remarks")
	public ResponseEntity<?> getAllByApplicantUserName(@RequestParam("applicantUserName") String applicantUserName) {

		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Return the remarks list
			return ResponseEntity.ok(applicationAuditEntity);

		} catch (Exception ex) {
			// Log and return an error response
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}

	@PostMapping("/applicant-remarks-by-applicant-UserName")
	public ResponseEntity<?> getApplicantRemarksByApplicantUserName(
			@RequestParam("applicantUserName") String applicantUserName, @RequestParam("remarks") String remarks,
			@RequestParam("file") MultipartFile file, @RequestParam("controlId") String auditControlId) {
		try {
			if (applicantUserName == null || applicantUserName.isEmpty() || auditControlId == null
					|| auditControlId.isEmpty()) {
				return ResponseEntity.badRequest().body("Invalid input parameters");
			}

			int randomNum = new Random().nextInt(1000);
			String filename = DocumentFileUtil.saveFile(file, "ApplicantActionTakenFile", String.valueOf(randomNum),
					"ApplicantActionTakenFile");

			AuditReportCriteriaEntity reportCriteriaEntity = resolveReportCriteriaForApplicant(applicantUserName,
					auditControlId);
			if (reportCriteriaEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("No matching audit report found for control ID: " + auditControlId);
			}

			ApplicantActionTakenEntity existingActionEntity = actionTakenService
					.getAllByReportCriteria(reportCriteriaEntity);
			ApplicantActionTakenEntity actionTakenEntity = new ApplicantActionTakenEntity();

			if (existingActionEntity != null) {
				actionTakenEntity.setActionTakenId(existingActionEntity.getActionTakenId());
				actionTakenEntity.setCreated(existingActionEntity.getCreated());
				actionTakenEntity.setUpdated(new Date());
			} else {
				actionTakenEntity.setCreated(new Date());
			}

			actionTakenEntity.setActionReport(filename);
			actionTakenEntity.setRemarks(remarks);
			actionTakenEntity.setStatus("Active");
			actionTakenEntity.setUserName(applicantUserName);
			actionTakenEntity.setAuditReportCriteriaEntity(reportCriteriaEntity);

			if (existingActionEntity != null) {
				actionTakenService.updateData(actionTakenEntity);
			} else {
				actionTakenService.saveData(actionTakenEntity);
			}

			return ResponseEntity.ok("Remarks Updated.");
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while processing the request: " + ex.getMessage());
		}
	}

	/** Tells the audit agency, once per final submit, that NC responses are ready. Never fails the submit. */
	private void notifyAgencyOfNcSubmission(LicenseeAuditEntity applicationAuditEntity, String applicantUserName) {
		try {
			AuditAgencySelectionEntity agencySelectionEntity = applicationAuditEntity != null
					? selectionServ.findbyAuditId(applicationAuditEntity)
					: null;
			UserLoginDTO agencyLogin = agencySelectionEntity != null && agencySelectionEntity.getAuditAgencyId() != null
					? auditReportCriteriaService.findbyAgencyId(agencySelectionEntity.getAuditAgencyId())
					: null;
			if (agencyLogin == null || agencyLogin.getUserName() == null) {
				System.err.println("NC submission notification skipped: audit agency not found for " + applicantUserName);
				return;
			}

			NotificationsRequest notification = new NotificationsRequest();
			notification.setUsername(agencyLogin.getUserName());
			notification.setSubject("NC Action Taken By Applicant");
			notification.setMessage("Dear Sir/Madam, the applicant (" + applicantUserName
					+ ") has submitted responses to the NCs raised. Please login to the portal and review them.");
			notification.setNotificationType("Email & Dashboard");
			notification.setNotificationDescription("NC Action Taken By Applicant");
			notification.setRole("ROLE_AUDIT_AGENCY");
			notificationServ.sendNotification(notification);
		} catch (Exception ex) {
			System.err.println("NC submission notification failed for " + applicantUserName + ": " + ex.getMessage());
		}
	}

	@PostMapping("/change-the-status-by-applicant-UserName")
	public ResponseEntity<?> changeTheStatusByApplicantUserName(
			@RequestParam("applicantUserName") String applicantUserName) {
		try {
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}
			updateAnnualScheduleStatus(
					applicationAuditEntity,
					applicantUserName,
					Constant.STATUS_NC_ACTION_TAKEN);
			notifyAgencyOfNcSubmission(applicationAuditEntity, applicantUserName);
			return ResponseEntity.ok("Remarks Updated.");
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while processing the request: " + ex.getMessage());
		}
	}

	@GetMapping("/get-All-Applicant-Action-Taken-details")
	public ResponseEntity<?> getByApplicationActionTaken(
			@RequestParam("applicantUserName") String applicantUserName) {
		try {
			List<ApplicantActionTakenEntity> actionTakenEntity = actionTakenService
					.getAllApplicationTaken(applicantUserName);
			if (actionTakenEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}
			return ResponseEntity.ok(actionTakenEntity);
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}

	@GetMapping("/get-All-Applicant-Action-Taken-any-status")
	public ResponseEntity<?> getByApplicationActionTakenAnyStatus(
			@RequestParam("applicantUserName") String applicantUserName) {
		try {
			List<ApplicantActionTakenEntity> actionTakenEntity = actionTakenService
					.getAllApplicationTakenAnyStatus(applicantUserName);
			if (actionTakenEntity == null) {
				return ResponseEntity.ok(List.of());
			}
			return ResponseEntity.ok(actionTakenEntity);
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}

	@PostMapping("/auditor-accept-nc")
	public ResponseEntity<?> getAuditorApprovedData(@RequestParam("applicantUserName") String applicantUserName,
			@RequestParam("remarks") String remarks, @RequestParam("controlId") String auditControlId,
			@RequestParam("compliance") String compliance,
			@RequestParam(value = "file", required = false) MultipartFile file) {
		return reviewApplicantNc(applicantUserName, remarks, auditControlId, compliance, file, false);
	}

	@PostMapping("/auditor-reject-nc")
	public ResponseEntity<?> getAuditorRejectedData(@RequestParam("applicantUserName") String applicantUserName,
			@RequestParam("remarks") String remarks, @RequestParam("controlId") String auditControlId,
			@RequestParam(value = "file", required = false) MultipartFile file) {
		return reviewApplicantNc(applicantUserName, remarks, auditControlId, null, file, true);
	}

	private ResponseEntity<?> reviewApplicantNc(String applicantUserName, String remarks, String auditControlId,
			String compliance, MultipartFile file, boolean reject) {
		try {
			if (applicantUserName == null || applicantUserName.isEmpty() || auditControlId == null
					|| auditControlId.isEmpty()) {
				return ResponseEntity.badRequest().body("Invalid input parameters");
			}

			AuditReportCriteriaEntity reportCriteriaEntity = resolveReportCriteriaForApplicant(applicantUserName,
					auditControlId);
			if (reportCriteriaEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("No matching audit report found for control ID: " + auditControlId);
			}

			if (!reject) {
				reportCriteriaEntity.setCompliance(compliance);
				auditReportCriteriaService.updateData(reportCriteriaEntity);
			}

			ApplicantActionTakenEntity existingActionEntity = actionTakenService
					.getAllByReportCriteria(reportCriteriaEntity);
			if (existingActionEntity == null) {
				existingActionEntity = createActionFromOverallNc(applicantUserName, reportCriteriaEntity);
			}
			if (existingActionEntity == null) {
				return ResponseEntity.status(HttpStatus.BAD_REQUEST)
						.body("Applicant has not submitted action taken for this control.");
			}

			existingActionEntity.setAuditorRemarks(remarks);
			existingActionEntity.setUpdated(new Date());
			if (reject) {
				existingActionEntity.setStatus("Inactive");
			}
			if (file != null && !file.isEmpty()) {
				String filename = DocumentFileUtil.saveFile(file, "AuditorNCClosure",
						String.valueOf(new Random().nextInt(1000)), "AuditorNCClosure");
				existingActionEntity.setAuditorClosureDocument(filename);
			}
			actionTakenService.updateData(existingActionEntity);

			return ResponseEntity.ok("Remarks Updated.");
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while processing the request: " + ex.getMessage());
		}
	}

	@GetMapping("/auditor-closure-document-name")
	public ResponseEntity<?> viewAuditorClosureDocument(@RequestParam("documentName") String documentName) {
		try {
			Optional<ApplicantActionTakenEntity> optional = actionTakenService
					.downloadClosureDocument(EncryptionUtil.decrypt(documentName));
			if (optional.isPresent()) {
				ApplicantActionTakenEntity c = optional.get();
				Path filePath = Paths.get(Constant.REAL_PATH + "//AuditorNCClosure")
						.resolve(c.getAuditorClosureDocument()).normalize();
				Resource resource = new UrlResource(filePath.toUri());
				if (resource.exists()) {
					String contentType = Files.probeContentType(filePath);
					return ResponseEntity.ok()
							.contentType(MediaType
									.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
							.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
							.body(resource);
				}
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@GetMapping("/applicant-action-taken-document-name")
	public ResponseEntity<?> viewApplicantActionTaken(@RequestParam("documentName") String documentName) {
		try {
			Optional<ApplicantActionTakenEntity> optional = actionTakenService
					.downloadfileBydDocumentName(EncryptionUtil.decrypt(documentName));
			if (optional.isPresent()) {
				ApplicantActionTakenEntity c = optional.get();
				Path filePath = Paths.get(Constant.REAL_PATH + "//ApplicantActionTakenFile")
						.resolve(c.getActionReport()).normalize();
				Resource resource = new UrlResource(filePath.toUri());
				if (resource.exists()) {
					String contentType = Files.probeContentType(filePath);
					return ResponseEntity.ok()
							.contentType(MediaType
									.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
							.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
							.body(resource);
				}
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@GetMapping("/get-All-AuditNC-details")
	public ResponseEntity<?> getByApplicantUserName(@RequestParam("applicantUserName") String applicantUserName) {

		
		System.out.println("applicantUserName====>"+applicantUserName);
		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);

			AuditNCSEntity auditNCSEntity = auditNCSService.findByAuditId(applicationAuditEntity.getLicenseeAuditId());
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Return the remarks list
			return ResponseEntity.ok(auditNCSEntity);

		} catch (Exception ex) {
			// Log and return an error response
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}

	@GetMapping("/applicant-document-name")
	public ResponseEntity<?> getByApplicantDocumentName(@RequestParam("documentName") String documentName) {
		try {

			System.out.println("=-=-=-=-=-=->" + EncryptionUtil.decrypt(documentName));

			Optional<AuditNCSEntity> cpsDocumentOpt = auditNCSService
					.downloadfileBydDocumentName(EncryptionUtil.decrypt(documentName));

			if (cpsDocumentOpt.isPresent()) {
				AuditNCSEntity c = cpsDocumentOpt.get();
				System.out.println(c.getNcs());
				Path filePath = Paths.get(Constant.REAL_PATH + "//ApplicantNCActionFile").resolve(c.getNcs())
						.normalize();
				System.out.println(filePath);
				Resource resource = new UrlResource(filePath.toUri());
				System.out.println(resource);
				if (resource.exists()) {
					String contentType = Files.probeContentType(filePath);
					System.out.println(contentType);
					return ResponseEntity.ok()
							.contentType(MediaType
									.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
							.header("Content-Disposition", "attachment; filename=\"" + resource.getFilename() + "\"")
							.body(resource);
				} else {
					return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
				}
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@PostMapping("/auditor-remarks-by-applicant-UserName")
	public ResponseEntity<?> getAuditorRemarksByApplicantUserName(
	        @RequestParam("applicantUserName") String applicantUserName, 
	        @RequestParam("userName") String userName, 
	        @RequestParam("remarks") String remarks,
	        @RequestParam(value = "file", required = false) MultipartFile file) {

	    try {
	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        // Fetch the application audit entity
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(applicantUserName);
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application audit entity not found for username: " + applicantUserName);
	        }

	        // Check if document entity exists
	        AuditReportDocumentEntity documentEntity = auditReportDocumentService.getByAuditId(applicationAuditEntity);

	        if (file != null && !file.isEmpty()) {
	            if (documentEntity != null) {
	                documentEntity.setStatus("Inactive");
	                documentEntity.setUpdated(new Date());
	                auditReportDocumentService.updateData(documentEntity);
	            }

	            AuditReportDocumentEntity auditReportDocumentEntity = new AuditReportDocumentEntity();
	            String filename = DocumentFileUtil.saveFile(file, "AuditorNCReport", rnum.toString(), "AuditorNCReport");
	            auditReportDocumentEntity.setDocument(filename);
	            auditReportDocumentEntity.setRemarks(remarks);
	            auditReportDocumentEntity.setStatus("Active");
	            auditReportDocumentEntity.setLicenseeAuditId(applicationAuditEntity);
	            auditReportDocumentService.saveData(auditReportDocumentEntity);
	        }

	        updateAnnualScheduleStatus(
	                applicationAuditEntity, applicantUserName, Constant.STATUS_PENDING_LICENSEE_ESIGN);

	        String title = "eSign Acceptance Letter";
	        String message = "The audit agency has verified the action-taken report. Please login, upload the acceptance letter and digitally sign it.";

	        NotificationsRequest notification = new NotificationsRequest();
	        notification.setUsername(applicantUserName);
	        notification.setMessage(message);
	        notification.setSubject(title);
	        notification.setNotificationType("Email & Dashboard");
	        notification.setNotificationDescription("eSign Acceptance Letter");
	        notification.setRole("ROLE_LICENSEE");

	        notificationServ.sendNotification(notification);

	        return ResponseEntity.ok("NC verification submitted. The licensee can now eSign the acceptance letter.");

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while processing the request: " + ex.getMessage());
	    }
	}

	/** Schedule named by the request's schedule header, otherwise the licensee's active audit. */
	private AnnualAuditScheduleEntity resolveLetterSchedule(String userName) {
		Long scheduleId = AnnualAuditContext.getAuditScheduleId();
		AnnualAuditScheduleEntity schedule = null;
		if (scheduleId != null) {
			schedule = licenseeAuditservice.getAnnualAuditScheduleById(scheduleId).orElse(null);
		} else {
			LicenseeAuditEntity audit = applicationAuditServ.getByApplicantUserName(userName);
			schedule = audit != null ? audit.getAuditScheduleId() : null;
		}
		return schedule != null && userName.equals(schedule.getUserName()) ? schedule : null;
	}

	private boolean hasAcceptanceLetter(AnnualAuditScheduleEntity schedule) {
		return schedule != null && schedule.getAcceptanceLetterFile() != null
				&& !schedule.getAcceptanceLetterFile().isBlank();
	}

	@GetMapping("/acceptance-letter-status")
	public ResponseEntity<?> getAcceptanceLetterStatus(@RequestParam("userName") String userName) {
		try {
			AnnualAuditScheduleEntity schedule = resolveLetterSchedule(userName.trim());
			boolean uploaded = hasAcceptanceLetter(schedule);
			java.util.Map<String, Object> response = new java.util.HashMap<>();
			response.put("auditScheduleId", schedule != null ? schedule.getAuditScheduleId() : null);
			response.put("uploaded", uploaded);
			// Without a letter, esignDocumentId is an older signature on the audit report itself.
			response.put("signedDocId", uploaded ? schedule.getEsignDocumentId() : null);
			response.put("signedReportDocId", !uploaded && schedule != null ? schedule.getEsignDocumentId() : null);
			return ResponseEntity.ok(response);
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Failed to load the acceptance letter status.");
		}
	}

	@PostMapping("/upload-acceptance-letter")
	public ResponseEntity<?> uploadAcceptanceLetter(@RequestParam("userName") String userName,
			@RequestParam("file") MultipartFile file) {
		try {
			String name = file.getOriginalFilename();
			byte[] head = file.isEmpty() ? new byte[0] : Arrays.copyOf(file.getBytes(), 5);
			if (name == null || !name.toLowerCase().endsWith(".pdf")
					|| !"%PDF-".equals(new String(head, java.nio.charset.StandardCharsets.US_ASCII))) {
				return ResponseEntity.badRequest().body("Please upload the acceptance letter as a PDF.");
			}
			AnnualAuditScheduleEntity schedule = resolveLetterSchedule(userName.trim());
			if (schedule == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Annual audit schedule not found");
			}
			if (!Constant.STATUS_PENDING_LICENSEE_ESIGN.equalsIgnoreCase(schedule.getStatus())) {
				return ResponseEntity.badRequest()
						.body("The acceptance letter can only be uploaded while the licensee eSign is pending.");
			}
			String filename = DocumentFileUtil.saveFile(file, "AuditAcceptanceLetter", null, "AuditAcceptanceLetter");
			licenseeAuditservice.saveAcceptanceLetter(schedule.getAuditScheduleId(), filename);
			return ResponseEntity.ok("Acceptance letter uploaded. You can now eSign the letter.");
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Failed to upload the acceptance letter.");
		}
	}

	@GetMapping("/download-uploaded-acceptance-letter")
	public ResponseEntity<?> downloadUploadedAcceptanceLetter(@RequestParam("userName") String userName) {
		try {
			AnnualAuditScheduleEntity schedule = resolveLetterSchedule(userName.trim());
			if (!hasAcceptanceLetter(schedule)) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
			Path filePath = Paths.get(Constant.REAL_PATH, "AuditAcceptanceLetter")
					.resolve(schedule.getAcceptanceLetterFile()).normalize();
			Resource resource = new UrlResource(filePath.toUri());
			if (!resource.exists()) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
			}
			return ResponseEntity.ok()
					.contentType(MediaType.APPLICATION_PDF)
					.header("Content-Disposition", "attachment; filename=\"AcceptanceLetter.pdf\"")
					.body(resource);
		} catch (Exception ex) {
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	/** Called by esign-service once the acceptance letter is signed; id is "userName,auditScheduleId". */
	@GetMapping("/licensee-esign-acceptance-letter")
	public ResponseEntity<?> licenseeEsignAcceptanceLetter(
	        @RequestParam("id") String id,
	        @RequestParam("did") String did) {
	    String decryptedId = EncryptionUtil.decrypt(id);
	    String[] parts = (decryptedId != null ? decryptedId : id).split(",");
	    if (parts.length != 2 || !parts[1].trim().matches("\\d+")) {
	        return ResponseEntity.badRequest().body("Licensee username and audit schedule are required");
	    }
	    String applicantUserName = parts[0].trim();
	    AnnualAuditScheduleEntity schedule = licenseeAuditservice
	            .getAnnualAuditScheduleById(Long.parseLong(parts[1].trim())).orElse(null);
	    if (schedule == null || !applicantUserName.equals(schedule.getUserName())) {
	        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Annual audit schedule not found");
	    }
	    if (!hasAcceptanceLetter(schedule)
	            || !Constant.STATUS_PENDING_LICENSEE_ESIGN.equalsIgnoreCase(schedule.getStatus())) {
	        return ResponseEntity.badRequest().body("No acceptance letter is awaiting eSign for this audit.");
	    }
	    String decryptedDid = EncryptionUtil.decrypt(did);
	    licenseeAuditservice.recordLicenseeEsign(schedule.getAuditScheduleId(),
	            EncryptionUtil.encrypt(decryptedDid != null ? decryptedDid : did));

	    NotificationsRequest notification = new NotificationsRequest();
	    notification.setUsername(applicantUserName.trim());
	    notification.setMessage(
	            "The licensee has digitally signed the acceptance letter. Please review the letter, the annual audit report, the non-conformities, and the action-taken report.");
	    notification.setSubject("Review Annual Audit Report");
	    notification.setNotificationType("Email & Dashboard");
	    notification.setNotificationDescription("Review Annual Audit Report");
	    notification.setRole("ROLE_APPLICATION_REVIEW_COMMITTEE");
	    notificationServ.sendNotification(notification);

	    return ResponseEntity.ok("Licensee eSign recorded. The report is with the Report Review Committee.");
	}

	
	@GetMapping("/get-all-data")
	public ResponseEntity<?> getAllData() {
	    try {
	       
	        List<LicenseeAuditEntity> applicationAuditEntities = applicationAuditServ.getAll();

	      
	        List<AuditReportDocumentPayload> allPayloads = new ArrayList<>();

	        for (LicenseeAuditEntity auditEntity : applicationAuditEntities) {
	        
	            List<AuditReportDocumentEntity> auditReportDocumentEntities =
	                    auditReportDocumentService.findByAuditId(auditEntity.getLicenseeAuditId());

	            if (auditReportDocumentEntities != null && !auditReportDocumentEntities.isEmpty()) {
	              
	                for (AuditReportDocumentEntity reportDocumentEntity : auditReportDocumentEntities) {
	                    AuditReportDocumentPayload payload = new AuditReportDocumentPayload();

	                  
	                    payload.setCriteriaDocId(reportDocumentEntity.getCriteriaDocId());
	                    payload.setAppAuditId(auditEntity.getLicenseeAuditId());
	                    payload.setDocument(reportDocumentEntity.getDocument());
	                    payload.setCreatedBy(reportDocumentEntity.getCreatedBy());
	                    payload.setUpdatedBy(reportDocumentEntity.getUpdatedBy());
	                    payload.setRemarks(reportDocumentEntity.getRemarks());
	                    payload.setStatus(reportDocumentEntity.getStatus());
	                   // payload.setIntentId(auditEntity.getLicenseeAuditId());
	                    payload.setApplicantUserName(auditEntity.getApplicantUserName());
	                   
	                    allPayloads.add(payload);
	                }
	            }
	        }

	       
	        return ResponseEntity.ok(allPayloads);

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while fetching the data: " + ex.getMessage());
	    }
	}
	
	
	@GetMapping("/get-All-Audit-details")
	public ResponseEntity<?> getByAuditNCReportApplicantUserName(@RequestParam("applicantUserName") String applicantUserName) {

		
		System.out.println("applicantUserName====>"+applicantUserName);
		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);

			AuditReportDocumentEntity auditNCSEntity = auditReportDocumentService.findByAuditsId(applicationAuditEntity.getLicenseeAuditId());
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Return the remarks list
			return ResponseEntity.ok(auditNCSEntity);

		} catch (Exception ex) {
			// Log and return an error response
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}
	
	
	@PostMapping("/review-by-committee")
	public ResponseEntity<?> getapplicationRejection(
	        @RequestParam("applicantUserName") String applicantUserName, 
	        @RequestParam("remarks") String remarks,
	        @RequestParam("isreject") boolean isreject) {

	    try {
	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        // Fetch the application audit entity
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(applicantUserName);
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application audit entity not found for username: " + applicantUserName);
	        }

	        // Check if document entity exists
	        AuditShortComingsEntity documentEntity = auditShortComingsService.getByAuditId(applicationAuditEntity);

	        if (documentEntity != null) {
	            // Set status to Inactive for the existing record
	            documentEntity.setStatus("Inactive");
	            documentEntity.setUpdated(new Date());
	            auditShortComingsService.updateData(documentEntity);
	        }

	        // Create a new document entity
	        AuditShortComingsEntity auditShortComingsEntity = new AuditShortComingsEntity();
	        auditShortComingsEntity.setRemarks(remarks);
	        auditShortComingsEntity.setStatus("Active");
	        auditShortComingsEntity.setLicenseeAuditId(applicationAuditEntity);
	        auditShortComingsService.saveData(auditShortComingsEntity);

	        String title = "NC Report Rejection";
	        String message = isreject
	        		? "Dear Applicant, your application has been rejected. Please check your email for more details and review it: " + remarks
	        		: "Dear Applicant, NCs observed in your Audit Report, please login and submit the clarifications at the earliest. CCA-MeitY";

	        NotificationsRequest notification = new NotificationsRequest();
	        notification.setUsername(applicantUserName);
	        notification.setMessage(message);
	        notification.setSubject(title);
	        notification.setNotificationType("Email & SMS");
	        notification.setNotificationDescription("NC Report Rejection");
	        notification.setRole("ROLE_APPLICANT");
	        if (isreject) {
	        	notification.setSmsTemplateKey(SmsTemplateKey.APPLICATION_REJECTION);
	        	notification.setSmsVars(List.of("Applicant", applicantUserName));
	        } else {
	        	notification.setSmsTemplateKey(SmsTemplateKey.AUDIT_REPORT_REVIEW);
	        	notification.setSmsVars(List.of("Applicant"));
	        }

	        notificationServ.sendNotification(notification);
	        
	        if(isreject)
	        {
	        auditReportCriteriaService.changedTheAproveOfRejection(applicantUserName);
	        }else {
	        	  auditReportCriteriaService.changedTheStatus(applicantUserName);
	        }
	        return ResponseEntity.ok("Remarks Updated.");

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while processing the request: " + ex.getMessage());
	    }
	}


	@PostMapping("/review-by-committees")
	public ResponseEntity<?> getapplicationApprove(
	        @RequestParam("applicantUserName") String applicantUserName, 
	        @RequestParam("remarks") String remarks) {

	    try {
	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        // Fetch the application audit entity
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(applicantUserName);
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application audit entity not found for username: " + applicantUserName);
	        }

	        // Check if document entity exists
	        AuditShortComingsEntity documentEntity = auditShortComingsService.getByAuditId(applicationAuditEntity);

	        if (documentEntity != null) {
	            // Set status to Inactive for the existing record
	            documentEntity.setStatus("Inactive");
	            documentEntity.setUpdated(new Date());
	            auditShortComingsService.updateData(documentEntity);
	        }

	        // Create a new document entity
	        AuditShortComingsEntity auditShortComingsEntity = new AuditShortComingsEntity();
	        auditShortComingsEntity.setRemarks(remarks);
	        auditShortComingsEntity.setStatus("Active");
	        auditShortComingsEntity.setLicenseeAuditId(applicationAuditEntity);
	        auditShortComingsService.saveData(auditShortComingsEntity);

	        String title = "NC Report Approve";
	        String message = "Dear Applicant, your application has been approved. Please check your email for more details and review it: " + remarks;

	        NotificationsRequest notification = new NotificationsRequest();
	        notification.setUsername(applicantUserName);
	        notification.setMessage(message);
	        notification.setSubject(title);
	        notification.setNotificationType("Email & SMS");
	        notification.setNotificationDescription("NC Report Approve");
	        notification.setRole("ROLE_APPLICANT");
	        notification.setSmsTemplateKey(SmsTemplateKey.AUDIT_REPORT_REVIEW);
	        notification.setSmsVars(List.of("Applicant"));

	        notificationServ.sendNotification(notification);
	        auditReportCriteriaService.changedTheStatusApprove(applicantUserName);

	        return ResponseEntity.ok("Remarks Updated.");

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while processing the request: " + ex.getMessage());
	    }
	}

	
	@GetMapping("/get-All-ShortComming")
	public ResponseEntity<?> getByAllShortCommingApplicantUserName(@RequestParam("applicantUserName") String applicantUserName) {

		
		System.out.println("applicantUserName====>"+applicantUserName);
		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);

			List<AuditShortComingsEntity> auditShortComingsEntity = auditShortComingsService.findByAuditsId(applicationAuditEntity.getLicenseeAuditId());
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Return the remarks list
			return ResponseEntity.ok(auditShortComingsEntity);

		} catch (Exception ex) {
			// Log and return an error response
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}
	@PostMapping("/reviewer-remarks-by-applicant")
	public ResponseEntity<?> getApplicantRemarksToReviewer(
	        @RequestParam("applicantUserName") String applicantUserName, 
	        @RequestParam("remarks") String remarks,
	        @RequestParam("file") MultipartFile file) {

	    try {
	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        // Fetch the application audit entity
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(applicantUserName);
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application audit entity not found for username: " + applicantUserName);
	        }

	        AuditShortComingsEntity documentEntity = auditShortComingsService.getByAuditId(applicationAuditEntity);
	        
	        // Check if document entity exists
	        ApplicantShortcomingsReportEntity documentsEntity = applicantShortcomingsReportService.getByShortIdId(documentEntity.getShortcomingId());

	        if (documentsEntity != null) {
	            // Set status to Inactive for the existing record
	        	documentsEntity.setStatus("Inactive");
	        	documentsEntity.setUpdated(new Date());
	        	applicantShortcomingsReportService.updateData(documentsEntity);
	        }

	        // Create a new document entity
	        ApplicantShortcomingsReportEntity applicantShortcomingsReportEntity = new ApplicantShortcomingsReportEntity();
	        String filename = DocumentFileUtil.saveFile(file, "ShortCommingReport", rnum.toString(), "ShortCommingReport");
	        applicantShortcomingsReportEntity.setShortcomingReport(filename);
	        applicantShortcomingsReportEntity.setRemarks(remarks);
	        applicantShortcomingsReportEntity.setStatus("Active");
	        applicantShortcomingsReportEntity.setShortcomingId(documentEntity);
	        applicantShortcomingsReportService.saveData(applicantShortcomingsReportEntity);

	        // Handle agency selection and notification
	        AuditAgencySelectionEntity agencySelectionEntity = selectionServ.findbyAuditId(applicationAuditEntity);
	        UserLoginDTO userLoginDTO = auditReportCriteriaService.findbyAgencyId(agencySelectionEntity.getAuditAgencyId());

	        String title = "Review NC Report";
	        String message = "Dear Sir, We have Attached the Document and write Our remarks in Our Application. Please Check and Review it: " + remarks;

	        NotificationsRequest notification = new NotificationsRequest();
	        notification.setUsername(userLoginDTO.getUserName());
	        notification.setMessage(message);
	        notification.setSubject(title);
	        notification.setNotificationType("Email & Dashboard");
	        notification.setNotificationDescription("Review NC Report");
	        notification.setRole("ROLE_APPLICATION_REVIEW_COMMITTEE");

	        notificationServ.sendNotification(notification);
	        auditReportCriteriaService.changedTheStatus(applicantUserName);

	        return ResponseEntity.ok("Remarks Updated.");

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while processing the request: " + ex.getMessage());
	    }
	}

	@GetMapping("/get-All-ShortCommingReport")
	public ResponseEntity<?> getByAllShortCommingReportApplicantUserName(@RequestParam("applicantUserName") String applicantUserName) {

		
		System.out.println("applicantUserName====>"+applicantUserName);
		try {
			// Fetch the application audit entity
			LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
					.getByApplicantUserName(applicantUserName);

			List<AuditShortComingsEntity> auditShortComingsEntity = auditShortComingsService.findByAuditsId(applicationAuditEntity.getLicenseeAuditId());
			if (applicationAuditEntity == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Application audit entity not found for username: " + applicantUserName);
			}

			// Return the remarks list
			return ResponseEntity.ok(auditShortComingsEntity);

		} catch (Exception ex) {
			// Log and return an error response
			ex.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while fetching remarks: " + ex.getMessage());
		}
	}
	
	
	@PostMapping("/review-by-cca")
	public ResponseEntity<?> getapplicationRejection(
	        @RequestParam("applicantUserName") String applicantUserName) {

	    try {
	        Random rand = new Random();
	        Integer rnum = rand.nextInt(1000);

	        // Fetch the application audit entity
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ
	                .getByApplicantUserName(applicantUserName);
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                    .body("Application audit entity not found for username: " + applicantUserName);
	        }

	        // Check if document entity exists
	        AuditShortComingsEntity documentEntity = auditShortComingsService.getByAuditId(applicationAuditEntity);

	        if (documentEntity != null) {
	            // Set status to Inactive for the existing record
	            documentEntity.setStatus("Inactive");
	            documentEntity.setUpdated(new Date());
	            auditShortComingsService.updateData(documentEntity);
	        }

	    

	        // Handle agency selection and notification
	        AuditAgencySelectionEntity agencySelectionEntity = selectionServ.findbyAuditId(applicationAuditEntity);
	        UserLoginDTO userLoginDTO = auditReportCriteriaService.findbyAgencyId(agencySelectionEntity.getAuditAgencyId());

	        String title = "Application Rejected";
	        String message = "Dear Applicant, your application has been rejected. Please check your email for more details and review it: " ;

	        NotificationsRequest notification = new NotificationsRequest();
	        notification.setUsername(applicantUserName);
	        notification.setMessage(message);
	        notification.setSubject(title);
	        notification.setNotificationType("Email & Dashboard");
	        notification.setNotificationDescription("NC Report Approve");
	        notification.setRole("ROLE_APPLICANT");

	        notificationServ.sendNotification(notification);
	        auditReportCriteriaService.changedTheApplicantRejection(applicantUserName);

	        return ResponseEntity.ok("Remarks Updated.");

	    } catch (Exception ex) {
	        ex.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while processing the request: " + ex.getMessage());
	    }
	}

	
	@GetMapping("/get-all-active-auditors")
	public ResponseEntity<?> getAllActiveAuditors() {
	    try {
	        List<ApplicationAuditorsEntity> activeAuditors = applicationAuditorsService.getAllActiveActiveAuditor();

	        if (activeAuditors == null || activeAuditors.isEmpty()) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No active auditors found.");
	        }

	        return ResponseEntity.ok(activeAuditors);
	    } catch (Exception e) {
	        // Log the error for debugging
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while retrieving active auditors: " + e.getMessage());
	    }
	}

	@GetMapping("/download-auditor-report")
	public ResponseEntity<?> downloadAuditorReport(@RequestParam("applicantUserName") String userName,
			@RequestParam(value = "thisScheduleOnly", defaultValue = "false") boolean thisScheduleOnly) {
	    if (userName == null || userName.trim().isEmpty()) {
	        return ResponseEntity.badRequest().body("Username is required");
	    }
	    String sanitizedUserName = userName.replaceAll("[^a-zA-Z0-9]", "");
	    if (sanitizedUserName.isEmpty()) {
	        return ResponseEntity.badRequest().body("Invalid username format");
	    }

	    try {
	        List<AuditCriteriaPayload> criteriaPayload = applicationAuditorsService.getAllDatas(sanitizedUserName);
	        LicenseeAuditEntity applicationAuditEntity = applicationAuditServ.getByApplicantUserName(sanitizedUserName);
	        List<LicenseeAuditEntity> licenseeAudits = applicationAuditServ.getByApplicantUserNames(sanitizedUserName);
	        Long requestedScheduleId = AnnualAuditContext.getAuditScheduleId();
	        if (thisScheduleOnly && requestedScheduleId != null && licenseeAudits != null) {
	            licenseeAudits = licenseeAudits.stream()
	                    .filter(audit -> audit.getAuditScheduleId() != null
	                            && requestedScheduleId.equals(audit.getAuditScheduleId().getAuditScheduleId()))
	                    .toList();
	        }
	        if (applicationAuditEntity == null && licenseeAudits != null && !licenseeAudits.isEmpty()) {
	            applicationAuditEntity = licenseeAudits.get(0);
	        }
	        if (applicationAuditEntity == null) {
	            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No audit data found for user: " + sanitizedUserName);
	        }
	        List<AuditReportCriteriaEntity> auditReportCriteriaEntities = new ArrayList<>();
	        if (licenseeAudits != null) {
	            for (LicenseeAuditEntity audit : licenseeAudits) {
	                List<AuditReportCriteriaEntity> rows =
	                        auditReportCriteriaService.findByAuditId(audit.getLicenseeAuditId());
	                if (rows != null) {
	                    auditReportCriteriaEntities.addAll(rows);
	                }
	            }
	        }
	        if (auditReportCriteriaEntities.isEmpty()) {
	            List<AuditReportCriteriaEntity> activeRows =
	                    auditReportCriteriaService.findByAuditId(applicationAuditEntity.getLicenseeAuditId());
	            if (activeRows != null) {
	                auditReportCriteriaEntities.addAll(activeRows);
	            }
	        }

	        System.out.println("abdg-=-=->" + criteriaPayload.size());

	        // Generate HTML content from the data
	        String htmlContent = generateHtmlContent(criteriaPayload, auditReportCriteriaEntities);

	        byte[] pdfBytes;

	        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
	            // Convert the HTML content to a PDF
	            ConverterProperties converterProperties = new ConverterProperties();
	            HtmlConverter.convertToPdf(htmlContent, outputStream, converterProperties);
	            pdfBytes = outputStream.toByteArray();
	        }

	        // Create a ByteArrayOutputStream to collect the merged PDF content
	        ByteArrayOutputStream mergedPdfOutputStream = new ByteArrayOutputStream();

	        // Check if auditReportCriteriaEntities is not empty or null before merging PDFs
	        if (auditReportCriteriaEntities != null && !auditReportCriteriaEntities.isEmpty()) {
	            // Loop through each audit report criteria entity and merge PDFs
	            for (AuditReportCriteriaEntity matchingEntity : auditReportCriteriaEntities) {
	                try {
	                    String documentPath = matchingEntity.getDocument();
	                    System.out.println("matchingEntity-=---0-0->" + documentPath);

	                    // Check if the document exists
	                    if (documentPath != null && !documentPath.isEmpty()) {
	                        // If the document exists, merge the PDF
	                        byte[] mergedBytes = mergeSinglePdf(pdfBytes, matchingEntity.getAuditControlId(), documentPath, Constant.REAL_PATH + "//AuditorNCFile");
	                        mergedPdfOutputStream.write(mergedBytes);
	                    } else {
	                        // If no document found, log a message and skip merging for this entity
	                        System.out.println("No document found for control ID: " + matchingEntity.getAuditControlId() + ". Skipping...");
	                    }

	                } catch (Exception e) {
	                    e.printStackTrace();
	                    throw new RuntimeException("Error occurred while merging PDFs for control ID: " + matchingEntity.getAuditControlId());
	                }
	            }
	        } else {
	            System.out.println("auditReportCriteriaEntities is empty or null, skipping PDF merge.");
	        }

	        // After all PDFs are merged, add page numbers (if needed)

	        byte[] reportBytes = mergedPdfOutputStream.toByteArray();
	        if (reportBytes.length == 0) {
	            reportBytes = pdfBytes;
	        }

	        return ResponseEntity.ok()
	                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=AuditorReport.pdf")
	                .contentType(MediaType.APPLICATION_PDF)
	                .body(reportBytes);

	    } catch (Exception e) {
	        // Handle any errors that occur during the report generation process
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body("An error occurred while generating the auditor report: " + e.getMessage());
	    }
	}


	private String generateHtmlContent(
	        List<AuditCriteriaPayload> criteriaPayload, 
	        List<AuditReportCriteriaEntity> auditReportCriteriaEntities) {

	    StringBuilder contentBuilder = new StringBuilder();

	    contentBuilder.append("<html><head><style>")
	            .append("@page { margin: 50pt; }")
	            .append("body { font-size: 12px; font-family: 'Times New Roman', serif; }")
	            .append("table { border-collapse: collapse; width: 100%; }")
	            .append("th, td { border: 1px solid black; padding: 5px; }")
	            .append("th { background-color: #d9534f; color: white; }")
	            .append("</style></head><body>");

	    contentBuilder.append("<p><b>3. Detailed Audit Controls</b></p>");

	    int subCriteriaIndex = 1;
	    for (AuditCriteriaPayload criteria : criteriaPayload) {
	        contentBuilder.append("<p><b>3.").append(subCriteriaIndex).append(". ")
	                .append(criteria.getAuditCriteria()).append("</b></p>");

	        int controlIndex = 1;
	        for (AuditSubCriteriaPayload subCriteria : criteria.getAuditSubCriteria()) {
	            contentBuilder.append("<p><b>3.").append(subCriteriaIndex).append(".")
	                    .append(controlIndex).append(". ").append(subCriteria.getAuditSubCriteria())
	                    .append("</b></p>");

	            contentBuilder.append("<table><tr>")
	                    .append("<th>Control No.</th><th>Control</th><th>Audit Checks</th>")
	                    .append("<th>Control Type</th><th>References</th>")
	                    .append("<th>Compliance</th><th>Document</th><th>Remarks</th></tr>");

	            int auditControlIndex = 1;
	            for (AuditParameterPayload parameter : subCriteria.getAuditParameterPayload()) {
	                contentBuilder.append("<tr><td colspan='6' style='font-weight: bold;'>")
	                        .append(parameter.getAuditParameter()).append("</td></tr>");

	                for (AuditControlPayload control : parameter.getAuditControlPayload()) {
	                    contentBuilder.append("<tr><td>")
	                            .append("3.").append(subCriteriaIndex).append(".")
	                            .append(controlIndex).append(".").append(auditControlIndex)
	                            .append("</td>")
	                            .append("<td>").append(control.getAuditControl()).append("</td>")
	                            .append("<td>").append(control.getAuditCheck()).append("</td>")
	                            .append("<td>").append(control.getControlType()).append("</td>")
	                            .append("<td>").append(control.getReferences()).append("</td>")
	                            .append("<td>");

	                    String controlId = "3." + subCriteriaIndex + "." + controlIndex + "." + auditControlIndex;

	                    // Add data from auditReportCriteriaEntities only if it's not empty
	                    if (auditReportCriteriaEntities != null && !auditReportCriteriaEntities.isEmpty()) {
	                        AuditReportCriteriaEntity matchingEntity = auditReportCriteriaEntities.stream()
	                                .filter(entity -> controlId.equals(entity.getAuditControlId()))
	                                .findFirst().orElse(null);

	                        if (matchingEntity != null) {
	                            contentBuilder.append(matchingEntity.getCompliance());
	                        }
	                    }

	                    contentBuilder.append("</td>");
	                    contentBuilder.append("<td>");
	                    if (auditReportCriteriaEntities != null && !auditReportCriteriaEntities.isEmpty()) {
	                        AuditReportCriteriaEntity matchingEntity = auditReportCriteriaEntities.stream()
	                                .filter(entity -> controlId.equals(entity.getAuditControlId()))
	                                .findFirst().orElse(null);

	                        if (matchingEntity != null) {
	                            contentBuilder.append(matchingEntity.getAuditControlId());
	                        }else
	                        {
	                        	contentBuilder.append("<td></td>");
	                        }
	                    }
	                    contentBuilder.append("</td>");
	                    contentBuilder.append("<td>");

	                    // You can add additional remarks or content here if required.
	                    contentBuilder.append("</td>");
	                    contentBuilder.append("</tr>");
	                    auditControlIndex++;
	                }
	            }

	            contentBuilder.append("</table><p></p>");
	            controlIndex++;
	        }
	        subCriteriaIndex++;
	    }

	    contentBuilder.append("</body></html>");
	    return contentBuilder.toString();
	}

	private byte[] mergeSinglePdf(byte[] generatedPdfBytes, String title, String fileName, String filepath) {
	    try (ByteArrayOutputStream finalOutputStream = new ByteArrayOutputStream()) {

	      
	        PdfDocument finalPdfDocument = new PdfDocument(new PdfWriter(finalOutputStream));
	        PdfDocument generatedPdf = new PdfDocument(new PdfReader(new ByteArrayInputStream(generatedPdfBytes)));
	        PdfMerger pdfMerger = new PdfMerger(finalPdfDocument);

	       
	        pdfMerger.merge(generatedPdf, 1, generatedPdf.getNumberOfPages());

	       
	        Path filePath = Paths.get(filepath).resolve(fileName).normalize();
	        if (Files.exists(filePath) && Files.isReadable(filePath)) {
	            try (PdfReader existingPdfReader = new PdfReader(filePath.toString());
	                 ByteArrayOutputStream modifiedOutputStream = new ByteArrayOutputStream()) {
	                PdfWriter modifiedWriter = new PdfWriter(modifiedOutputStream);
	                PdfDocument existingPdf = new PdfDocument(existingPdfReader, modifiedWriter);

	             
	                PdfPage firstPage = existingPdf.getPage(1);
	                PdfCanvas canvas = new PdfCanvas(firstPage);
	                PdfFont font = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
	                canvas.beginText()
	                    .setFontAndSize(font, 12)
	                    .moveText(20, firstPage.getPageSize().getTop() - 15) 
	                    .showText(title)
	                    .endText();
	                existingPdf.close();

	             
	                PdfDocument tempDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(modifiedOutputStream.toByteArray())));
	                pdfMerger.merge(tempDoc, 1, tempDoc.getNumberOfPages());
	                tempDoc.close();
	            } catch (IOException e) {
	                throw new RuntimeException("Error reading the file to merge: " + e.getMessage());
	            }
	        } else {
	            System.out.println("NC attachment not found, continuing with the audit report: " + filePath);
	        }

	    
	        finalPdfDocument.close();
	        return finalOutputStream.toByteArray();

	    } catch (IOException e) {
	        e.printStackTrace();
	        throw new RuntimeException("Error merging PDFs: " + e.getMessage());
	    }
	}

	
	
	
	private ByteArrayOutputStream addPageNumber(byte[] generatedPdfBytes) {
	    try (ByteArrayOutputStream finalOutputStream = new ByteArrayOutputStream()) {

	        // Verify if PDF is not empty or corrupted
	        if (generatedPdfBytes == null || generatedPdfBytes.length == 0) {
	            throw new IOException("Generated PDF is empty or corrupted.");
	        }

	        // Read the generated PDF into PdfDocument
	        PdfDocument generatedPdf = null;
	        try {
	            PdfReader reader = new PdfReader(new ByteArrayInputStream(generatedPdfBytes));
	            PdfWriter writer = new PdfWriter(finalOutputStream);
	            generatedPdf = new PdfDocument(reader, writer);
	        } catch (IOException e) {
	            throw new IOException("Error opening PDF: " + e.getMessage());
	        }

	        // Add page numbers to the document
	        int totalPages = generatedPdf.getNumberOfPages();
	        for (int i = 1; i <= totalPages; i++) {
	            PdfPage page = generatedPdf.getPage(i);
	            PdfCanvas canvas = new PdfCanvas(page);
	            PdfFont font = PdfFontFactory.createFont(StandardFonts.HELVETICA);
	            canvas.beginText()
	                  .setFontAndSize(font, 12)
	                  .moveText(page.getPageSize().getRight() - 100, 20)
	                  .showText("Page " + i + " of " + totalPages)
	                  .endText();
	        }

	        // Close and return the final output stream
	        generatedPdf.close();
	        return finalOutputStream;

	    } catch (IOException e) {
	        e.printStackTrace();
	        throw new RuntimeException("Error printing page number: " + e.getMessage());
	    }
	}

	private void applyOverallAuditorRemarksFallback(List<AuditReportCriteriaEntity> criteriaList,
			String overallRemarks) {
		if (criteriaList == null || criteriaList.isEmpty() || overallRemarks == null
				|| overallRemarks.isBlank()) {
			return;
		}
		String trimmed = overallRemarks.trim();
		for (AuditReportCriteriaEntity entity : criteriaList) {
			if (entity == null) {
				continue;
			}
			if (entity.getRemarks() == null || entity.getRemarks().isBlank()) {
				entity.setRemarks(trimmed);
			}
		}
	}

	private void persistOverallAuditorRemarksOntoCriteria(List<AuditReportCriteriaEntity> criteriaList,
			String overallRemarks) {
		if (criteriaList == null || criteriaList.isEmpty() || overallRemarks == null
				|| overallRemarks.isBlank()) {
			return;
		}
		String trimmed = overallRemarks.trim();
		Date now = new Date();
		for (AuditReportCriteriaEntity entity : criteriaList) {
			if (entity == null) {
				continue;
			}
			boolean hasNcPayload = (entity.getCompliance() != null && !entity.getCompliance().isBlank())
					|| (entity.getDocument() != null && !entity.getDocument().isBlank());
			if (!hasNcPayload) {
				continue;
			}
			if (entity.getRemarks() != null && !entity.getRemarks().isBlank()) {
				continue;
			}
			entity.setRemarks(trimmed);
			entity.setUpdated(now);
			auditReportCriteriaService.updateData(entity);
		}
	}

	private ApplicantActionTakenEntity createActionFromOverallNc(String applicantUserName,
			AuditReportCriteriaEntity reportCriteriaEntity) {
		LicenseeAuditEntity owner = reportCriteriaEntity.getLicenseeAuditId();
		AuditNCSEntity ncs = owner == null || owner.getLicenseeAuditId() == null ? null
				: auditNCSService.findByAuditId(owner.getLicenseeAuditId());
		if (ncs == null) {
			LicenseeAuditEntity active = applicationAuditServ.getByApplicantUserName(applicantUserName);
			if (active != null && active.getLicenseeAuditId() != null) {
				ncs = auditNCSService.findByAuditId(active.getLicenseeAuditId());
			}
		}
		if (ncs == null) {
			return null;
		}
		ApplicantActionTakenEntity actionTakenEntity = new ApplicantActionTakenEntity();
		actionTakenEntity.setCreated(new Date());
		actionTakenEntity.setActionReport(ncs.getNcs());
		actionTakenEntity.setRemarks(ncs.getRemarks());
		actionTakenEntity.setStatus("Active");
		actionTakenEntity.setUserName(applicantUserName);
		actionTakenEntity.setAuditReportCriteriaEntity(reportCriteriaEntity);
		actionTakenEntity.setAuditNCId(ncs);
		return actionTakenService.saveData(actionTakenEntity).orElse(null);
	}

	private AuditReportCriteriaEntity resolveReportCriteriaForApplicant(String applicantUserName,
			String auditControlId) {
		List<LicenseeAuditEntity> audits = applicationAuditServ.getByApplicantUserNames(applicantUserName);
		if (audits == null || audits.isEmpty()) {
			LicenseeAuditEntity active = applicationAuditServ.getByApplicantUserName(applicantUserName);
			audits = active == null ? List.of() : List.of(active);
		}
		List<LicenseeAuditEntity> ordered = new ArrayList<>(audits);
		ordered.sort((left, right) -> {
			boolean leftActive = left != null && "Active".equalsIgnoreCase(left.getStatus());
			boolean rightActive = right != null && "Active".equalsIgnoreCase(right.getStatus());
			if (leftActive == rightActive) {
				return 0;
			}
			return leftActive ? -1 : 1;
		});

		for (LicenseeAuditEntity audit : ordered) {
			if (audit == null || audit.getLicenseeAuditId() == null) {
				continue;
			}
			Long appAuditId = audit.getLicenseeAuditId();
			AuditReportCriteriaEntity exact = auditReportCriteriaService
					.findActiveByAppAuditIdAndControlId(appAuditId, auditControlId);
			if (exact != null) {
				return exact;
			}
			List<AuditReportCriteriaEntity> scoped = auditReportCriteriaService.findActiveByAppAuditId(appAuditId);
			AuditReportCriteriaEntity matched = findMatchingReportCriteria(scoped, auditControlId);
			if (matched != null) {
				return matched;
			}
		}
		return null;
	}

	private String masterControlId(String auditControlId) {
		if (auditControlId == null) {
			return "";
		}
		String value = auditControlId.trim();
		int lastDash = value.lastIndexOf('-');
		if (lastDash >= 0 && lastDash < value.length() - 1) {
			return value.substring(lastDash + 1).trim();
		}
		return "";
	}

	private AuditReportCriteriaEntity findMatchingReportCriteria(List<AuditReportCriteriaEntity> entities,
			String auditControlId) {
		if (auditControlId == null || entities == null || entities.isEmpty()) {
			return null;
		}

		for (AuditReportCriteriaEntity entity : entities) {
			if (auditControlId.equals(entity.getAuditControlId())) {
				return entity;
			}
		}

		String inputMasterId = masterControlId(auditControlId);
		if (!inputMasterId.isEmpty()) {
			for (AuditReportCriteriaEntity entity : entities) {
				String storedId = entity.getAuditControlId() == null ? "" : entity.getAuditControlId().trim();
				if (inputMasterId.equals(masterControlId(storedId)) || inputMasterId.equals(storedId)) {
					return entity;
				}
			}
		}

		Set<String> inputParts = Arrays.stream(auditControlId.split("-")).map(String::trim)
				.filter(part -> !part.isEmpty()).collect(Collectors.toSet());

		for (AuditReportCriteriaEntity entity : entities) {
			if (entity.getAuditControlId() == null) {
				continue;
			}
			Set<String> entityParts = Arrays.stream(entity.getAuditControlId().split("-")).map(String::trim)
					.filter(part -> !part.isEmpty()).collect(Collectors.toSet());

			if (entityParts.equals(inputParts) || entityParts.containsAll(inputParts)) {
				return entity;
			}
		}
		return null;
	}

	private void updateAnnualScheduleStatus(
			LicenseeAuditEntity applicationAuditEntity, String applicantUserName, String status) {
		if (status == null || status.isBlank()) {
			return;
		}
		try {
			if (applicationAuditEntity != null && applicationAuditEntity.getAuditScheduleId() != null
					&& applicationAuditEntity.getAuditScheduleId().getAuditScheduleId() != null) {
				licenseeAuditservice.updateScheduleStatus(
						applicationAuditEntity.getAuditScheduleId().getAuditScheduleId(), status);
				return;
			}
			if (applicantUserName != null && !applicantUserName.isBlank()) {
				licenseeAuditservice.updateScheduleStatusByUserName(applicantUserName.trim(), status);
			}
		} catch (Exception ex) {
			System.err.println("Unable to update annual schedule status to " + status + ": " + ex.getMessage());
		}
	}

	/**
	 * Accepts API dates (yyyy-MM-dd) and UI display dates (e.g. 17-Feb-2026 5:30 AM).
	 */
	private Date parseAnnualAuditStartDate(String raw) {
		String value = raw == null ? "" : raw.trim();
		if (value.isEmpty() || "-".equals(value)) {
			return null;
		}
		String[] patterns = {
				"yyyy-MM-dd HH:mm:ss",
				"yyyy-MM-dd",
				"dd-MMM-yyyy h:mm a",
				"d-MMM-yyyy h:mm a",
				"dd-MMM-yyyy hh:mm a",
				"d-MMM-yyyy hh:mm a",
				"dd-MMM-yyyy",
				"d-MMM-yyyy"
		};
		for (String pattern : patterns) {
			try {
				SimpleDateFormat formatter = new SimpleDateFormat(pattern, java.util.Locale.ENGLISH);
				formatter.setLenient(false);
				return formatter.parse(value);
			} catch (Exception ignored) {
				// try next pattern
			}
		}
		return null;
	}
	
}
