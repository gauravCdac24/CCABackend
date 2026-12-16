package in.lms.cca.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import in.lms.cca.entity.IntentApplication;
import in.lms.cca.service.FirmApplicationService;
import in.lms.cca.service.GovernmentAgencyService;
import in.lms.cca.service.IIndividualApplicationFormService;

/** Finds the name an application was made in: a person, a firm or a government organization. */
@Component
public class ApplicantNameResolver {

	@Autowired
	private IIndividualApplicationFormService individualServ;

	@Autowired
	private FirmApplicationService firmServ;

	@Autowired
	private GovernmentAgencyService governmentServ;

	/** Returns null when the name has not been filled in yet. */
	public String resolve(IntentApplication app) {
		if (app == null || app.getIntentAppId() == null || app.getAppTypeMasterId() == null) {
			return null;
		}
		switch (app.getAppTypeMasterId()) {
		case "1":
			return firstFilled(individualServ.getFullNameByIntentAppId(app.getIntentAppId()));
		case "2":
		case "3":
			return firstFilled(firmServ.getFirmNameByIntentAppId(app.getIntentAppId()));
		case "4":
			return firstFilled(governmentServ.getOrganizationNameByIntentAppId(app.getIntentAppId()));
		default:
			return null;
		}
	}

	private static String firstFilled(List<String> names) {
		if (names == null) {
			return null;
		}
		return names.stream()
				.filter(name -> name != null && !name.isBlank())
				.map(name -> name.trim().replaceAll("\\s+", " "))
				.findFirst()
				.orElse(null);
	}
}
