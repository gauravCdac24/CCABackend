package in.lms.cca.util.api;

public class LicenseIssuanceServiceAPIs {
	
	//Base API
	public static final String LICENSE_ISSUANCE_SERVICE_BASE_URL = "/license-issuance-service";
	
	//In-Principle Approval
	public static final String	GRANT_IN_PRINCIPLE_APPROVAL = "/grant-in-principle-approval";

	public static final String UPLOAD_BANK_GUARANTEE_PROOF = "/upload-bank-guarantee-proof";

	public static final String ISSUE_LICENSE_TO_APPLICANT = "/issue-license-to-applicant";

	public static final String LICENSE_FORM_DEFAULTS = "/license-form-defaults";

	public static final String SUBMIT_LICENSE_DETAILS_FOR_REVIEW = "/submit-license-details-for-review";

	public static final String APPROVE_LICENSE_REVIEW = "/approve-license-review";

	public static final String SEND_LICENSE_REVIEW_TO_ADMIN = "/send-license-review-to-admin";

	public static final String GET_LICENSE_DETAILS_BY_USERNAME = "/license-details-by-username";

	public static final String VIEW_LICENSE_DOCUMENT = "/view-license-document";

	public static final String GET_ALL_ACTIVE_LICENSE_DETAILS = "/get-all-active-license-details";

	// Public (no login): allowed in api-gateway RouteValidator
	public static final String GET_PUBLIC_REGISTERED_CAS = "/public/registered-cas";
	
	public static final String GET_ALL_LICENSE_DETAILS = "/get-all-license-details";
	
	public static final String GET_ALL_LICENSE_DETAILS_BY_USERNAME = "/get-all-license-details-by-username";

	public static final String GET_ALL_INACTIVE_LICENSE_DETAILS = "/get-all-inactive-license-details";
	
	public static final String GET_LICENSE_DETAILS = "/get-all-licensee-details";

	public static final String CHANGE_STATUS_BY_LICENSEID = "/change-license-status";
	
	public static final String GET_RENEWAL_START_DATE_BY_USERNAME = "/get-renewal-start-date-by-username";

	public static final String GET_RENEWAL_WINDOW_BY_USERNAME = "/renewal-window-by-username";

	public static final String GET_RENEWAL_EXTENSION_CANDIDATES = "/renewal-extension-candidates";

	public static final String GET_RENEWAL_EXTENSIONS = "/renewal-extensions";

	public static final String GRANT_RENEWAL_EXTENSION = "/grant-renewal-extension";

}
