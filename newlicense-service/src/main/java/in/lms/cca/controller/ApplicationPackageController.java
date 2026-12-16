package in.lms.cca.controller;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;

import in.lms.cca.entity.AppLocation;
import in.lms.cca.entity.ApplicationDocument;
import in.lms.cca.entity.ESignedDocumentsEntity;
import in.lms.cca.entity.FirmPartnerDetails;
import in.lms.cca.entity.IntentApplication;
import in.lms.cca.entity.PaymentProof;
import in.lms.cca.entity.PaymentVerification;
import in.lms.cca.entity.ReviewApplication;
import in.lms.cca.repository.AppLocationRepository;
import in.lms.cca.repository.ApplicationDocumentRepository;
import in.lms.cca.repository.ESignedDocumentsRepository;
import in.lms.cca.repository.FirmPartnerRepository;
import in.lms.cca.repository.IntentApplicationRepository;
import in.lms.cca.repository.PaymentProofRepository;
import in.lms.cca.repository.PaymentVarificationRepository;
import in.lms.cca.repository.ReviewApplicationRepository;
import in.lms.cca.service.impl.ApplicantNameResolver;
import in.lms.cca.service.impl.ApplicationPackageBuilder;
import in.lms.cca.service.impl.ApplicationPackageBuilder.Entry;
import in.lms.cca.service.impl.ApplicationPackageBuilder.Remark;
import in.lms.cca.service.impl.ApplicationPackageBuilder.Source;
import in.lms.cca.util.api.NewLicenseServiceAPIs;
import in.lms.cca.util.global.Constant;
import in.lms.cca.util.global.EncryptionUtil;

/**
 * The downloads of the licensee history popup: an application, a renewal or an
 * annual audit with all its files. Read only.
 */
@RestController
@CrossOrigin
@RequestMapping(NewLicenseServiceAPIs.NEW_LICENSE_SERVICE_BASE_URL)
public class ApplicationPackageController {

	private static final Logger logger = LoggerFactory.getLogger(ApplicationPackageController.class);

	private static final String[] APPLICATION_FOLDERS = { "AdditionalDocument/Document", "CPSDocument/Document",
			"FirmDocuments/Documents", "IssuanceDocuments/Document", "BankGuaranteeProof/Document" };

	/** Renewal uploads are kept by the renewal service, next to this one. */
	private static final String[] STORAGE_ROOTS = { Constant.REAL_PATH,
			Constant.REAL_PATH.replace("newlicense-service", "renewal-service") };

	@Autowired
	private IntentApplicationRepository intentApplicationRepository;

	@Autowired
	private ESignedDocumentsRepository eSignedDocumentsRepository;

	@Autowired
	private ApplicantNameResolver applicantNameResolver;

	@Autowired
	private ApplicationDocumentRepository documentRepository;

	@Autowired
	private FirmPartnerRepository partnerRepository;

	@Autowired
	private AppLocationRepository locationRepository;

	@Autowired
	private PaymentProofRepository paymentProofRepository;

	@Autowired
	private PaymentVarificationRepository paymentVerificationRepository;

	@Autowired
	private ReviewApplicationRepository reviewRepository;

	@Autowired
	private ApplicationPackageBuilder packageBuilder;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${apigateway.service.url}")
	private String apigatewayServiceUrl;

	private record PackageFile(String group, String title, String fileName, String... folders) {
	}

	/** What an uploaded file is. */
	private record UploadInfo(String group, String title, String fileName, boolean form, boolean signed) {
	}

	private record PackageDetails(List<Entry> cover, List<Remark> remarks, List<UploadInfo> files,
			List<String> unavailable) {
	}

	/** What the PDF is about, which also decides its heading. */
	public enum PackageKind {
		APPLICATION("Application for License to act as Certifying Authority"),
		RENEWAL("Application for Renewal of License to act as Certifying Authority"),
		ANNUAL_AUDIT("Annual Audit of Certifying Authority");

		private final String heading;

		PackageKind(String heading) {
			this.heading = heading;
		}
	}

	/**
	 * Who applied, for the popup and for choosing the right form. A renewal is one
	 * more application of the same user: without intentAppId the latest one is
	 * used, with it also what was signed and reviewed for that application.
	 */
	@GetMapping("/get-application-package")
	public ResponseEntity<?> getApplicationPackage(@RequestParam("userName") String userName,
			@RequestParam(value = "intentAppId", required = false) Long intentAppId) {
		try {
			List<IntentApplication> applications = findApplications(userName);
			IntentApplication application = choose(applications, intentAppId);
			if (application == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application not found.");
			}
			Map<String, Object> response = new LinkedHashMap<>();
			response.put("intentAppId", application.getIntentAppId());
			response.put("appTypeMasterId", application.getAppTypeMasterId());
			response.put("acknowledgementNo", application.getAcknowledgementNo());
			response.put("applicationStatus", application.getApplicationStatus());
			response.put("applicantName", applicantNameResolver.resolve(application));
			response.put("applicationCount", applications.size());
			if (intentAppId != null) {
				response.put("signedFormId", findSignedForm(applications, application));
				response.put("reviews", reviewRepository.findByIntentesId(application).stream()
						.map(ApplicationPackageController::describe).toList());
			}
			return ResponseEntity.ok(response);
		} catch (Exception e) {
			logger.error("Unable to read the application", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Unable to read the application.");
		}
	}

	/**
	 * Builds the PDF from the files kept here plus what other services hold (the
	 * filled-in form, the audit files and the remarks), which the caller sends.
	 * Admins only.
	 */
	@PostMapping(value = "/build-application-package", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> buildApplicationPackage(@RequestParam("userName") String userName,
			@RequestParam("details") String details,
			@RequestParam(value = "intentAppId", required = false) Long intentAppId,
			@RequestParam(value = "kind", defaultValue = "APPLICATION") PackageKind kind,
			@RequestParam(value = "files", required = false) List<MultipartFile> files) {
		Path folder = null;
		try {
			if (!callerIsAdmin()) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Only an admin can download the application.");
			}
			IntentApplication application = choose(findApplications(userName), intentAppId);
			if (application == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application not found.");
			}
			PackageDetails request = objectMapper.readValue(details, PackageDetails.class);
			List<MultipartFile> uploads = files == null ? List.of() : files;
			if (uploads.size() != request.files().size()) {
				return ResponseEntity.badRequest().body("Files and their details do not match.");
			}

			folder = Files.createTempDirectory("application-package");
			List<Source> form = new ArrayList<>();
			List<Source> others = new ArrayList<>();
			for (int i = 0; i < uploads.size(); i++) {
				UploadInfo info = request.files().get(i);
				Path path = folder.resolve("upload-" + i);
				uploads.get(i).transferTo(path);
				(info.form() ? form : others).add(new Source(info.group(), info.title(),
						safeName(info.fileName()), path, info.signed()));
			}
			List<String> unavailable = new ArrayList<>(request.unavailable());
			List<Source> sources = new ArrayList<>(form);
			for (PackageFile file : kind == PackageKind.ANNUAL_AUDIT ? List.<PackageFile>of()
					: findFiles(application)) {
				Path path = resolve(file);
				if (path == null) {
					unavailable.add(file.title());
				} else {
					sources.add(new Source(file.group(), file.title(), path.getFileName().toString(), path, false));
				}
			}
			sources.addAll(others);

			Path target = Files.createTempFile("application", ".pdf");
			InputStream content;
			try {
				packageBuilder.build(kind.heading, request.cover(), request.remarks(), sources, unavailable, target);
				content = Files.newInputStream(target, StandardOpenOption.DELETE_ON_CLOSE);
			} catch (Exception | Error e) {
				Files.deleteIfExists(target);
				throw e;
			}
			return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
					.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Application.pdf\"")
					.body(new InputStreamResource(content));
		} catch (Exception e) {
			logger.error("Unable to build the application PDF", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unable to build the application PDF.");
		} finally {
			if (folder != null) {
				FileSystemUtils.deleteRecursively(folder.toFile());
			}
		}
	}

	/** The caller's token goes along with the request (see HeaderInterceptor). Any other failure is thrown. */
	private boolean callerIsAdmin() {
		try {
			return restTemplate.getForEntity(apigatewayServiceUrl + "/api/auth-service/check-admin", Void.class)
					.getStatusCode().is2xxSuccessful();
		} catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
			return false;
		}
	}

	private static String safeName(String name) {
		return text(name).isEmpty() ? "document" : name.replaceAll("[^A-Za-z0-9._ -]", "_");
	}

	/** The applications of a user, latest first. */
	private List<IntentApplication> findApplications(String userName) {
		String decrypted = EncryptionUtil.decrypt(userName);
		return intentApplicationRepository.findAllByUserName(decrypted != null ? decrypted : userName);
	}

	private static IntentApplication choose(List<IntentApplication> applications, Long intentAppId) {
		return applications.stream()
				.filter(application -> intentAppId == null || intentAppId.equals(application.getIntentAppId()))
				.findFirst().orElse(null);
	}

	/** Signed forms only carry the user, so the one signed before the next application began is taken. */
	private String findSignedForm(List<IntentApplication> applications, IntentApplication application) {
		Date from = application.getCreated();
		Date until = applications.stream()
				.filter(other -> other.getIntentAppId() > application.getIntentAppId())
				.min(Comparator.comparing(IntentApplication::getIntentAppId))
				.map(IntentApplication::getCreated).orElse(null);
		return eSignedDocumentsRepository.getEsignDocumentByUserName(application.getUserName()).stream()
				.filter(document -> !text(document.getSignedDocId()).isEmpty())
				.filter(document -> !document.getCreated().before(from)
						&& (until == null || document.getCreated().before(until)))
				.max(Comparator.comparing(ESignedDocumentsEntity::geteSignedId))
				.map(ESignedDocumentsEntity::getSignedDocId).orElse(null);
	}

	private static Map<String, Object> describe(ReviewApplication review) {
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("reviewId", review.getReviewId());
		result.put("reviewerUserName", review.getReviewBy());
		result.put("createdBy", review.getCreatedBy());
		result.put("remarks", review.getRemarks());
		result.put("ccaRemarks", review.getCcaRemarks());
		result.put("reviewDate", review.getReviewDate());
		result.put("created", review.getCreated());
		return result;
	}

	private List<PackageFile> findFiles(IntentApplication application) {
		Long appId = application.getIntentAppId();
		List<PackageFile> files = new ArrayList<>();

		for (ApplicationDocument document : current(documentRepository.findIntentAppById(appId),
				ApplicationDocument::getDocumentTitle, ApplicationDocument::getStatus,
				ApplicationDocument::getAppDocId)) {
			add(files, "Application documents", readable(document.getDocumentTitle()),
					document.getFileName(), APPLICATION_FOLDERS);
		}

		for (FirmPartnerDetails partner : current(partnerRepository.findIntentAppById(appId), p -> "partner",
				FirmPartnerDetails::getStatus, FirmPartnerDetails::getPartnerDetailId)) {
			String suffix = " - " + String.join(" ", List.of(text(partner.getFirstName()), text(partner.getLastName())))
					.trim();
			String group = "Partner / director documents";
			add(files, group, "Passport" + suffix, partner.getPassportDocument(),
					APPLICATION_FOLDERS);
			add(files, group, "Identity card" + suffix, partner.getVoterIdCardDocument(),
					APPLICATION_FOLDERS);
			add(files, group, "PAN card" + suffix, partner.getPanDocument(), APPLICATION_FOLDERS);
		}

		for (AppLocation location : current(locationRepository.findIntentWithoutStatusAppById(appId),
				AppLocation::getLocationName, AppLocation::getStatus, AppLocation::getLocationId)) {
			add(files, "Site certificates",
					"Certificate - " + text(location.getLocationName()), location.getCertificateFile(),
					"CertificateDocument/Document");
		}

		for (PaymentProof proof : paymentProofRepository.findAllByIntentAppId(appId)) {
			add(files, "Payment", "Payment proof", proof.getPaymentProofDoc(),
					"paymentProof");
		}
		for (PaymentVerification verification : paymentVerificationRepository.findAllByIntentAppId(appId)) {
			add(files, "Payment", "Payment verification",
					verification.getPaymentVerificationProof(), "paymentVerification");
		}
		for (ReviewApplication review : reviewRepository.findByIntentesId(application)) {
			add(files, "Scrutiny", "Minutes of meeting", review.getMomFile(),
					"MOMFile");
		}
		return files;
	}

	/**
	 * The rows in use: the active ones of each kind, or the last one saved when
	 * none of that kind is active any more.
	 */
	private static <T> List<T> current(List<T> rows, Function<T, String> kind, Function<T, String> status,
			Function<T, Long> id) {
		Collection<List<T>> byKind = rows.stream()
				.sorted(Comparator.comparing(id))
				.collect(Collectors.groupingBy(row -> text(kind.apply(row)), LinkedHashMap::new, Collectors.toList()))
				.values();
		List<T> result = new ArrayList<>();
		for (List<T> group : byKind) {
			List<T> active = group.stream().filter(row -> "active".equalsIgnoreCase(text(status.apply(row)))).toList();
			result.addAll(active.isEmpty() ? group.subList(group.size() - 1, group.size()) : active);
		}
		return result;
	}

	private static void add(List<PackageFile> files, String group, String title, String fileName,
			String... folders) {
		if (text(fileName).isEmpty() || files.stream().anyMatch(file -> file.fileName().equals(fileName))) {
			return;
		}
		files.add(new PackageFile(group, text(title).isEmpty() ? "Document" : title, fileName, folders));
	}

	private static Path resolve(PackageFile file) {
		for (String root : STORAGE_ROOTS) {
			for (String folder : file.folders()) {
				Path directory = Paths.get(root, folder).normalize();
				Path path = directory.resolve(file.fileName()).normalize();
				if (path.startsWith(directory) && Files.isRegularFile(path)) {
					return path;
				}
			}
		}
		return null;
	}

	/** "firmPanCardDocument" is shown as "Firm Pan Card Document". */
	private static String readable(String title) {
		String spaced = text(title).replace('_', ' ')
				.replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ");
		return spaced.isEmpty() ? spaced : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
	}

	private static String text(String value) {
		return value == null ? "" : value.trim();
	}
}
