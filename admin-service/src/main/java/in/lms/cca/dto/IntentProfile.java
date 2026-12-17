package in.lms.cca.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import in.lms.cca.entity.Intent;
import in.lms.cca.entity.IntentUniqueCode;

/** The unique code details of an intent together with the name of the person who filled it. */
public record IntentProfile(@JsonUnwrapped IntentUniqueCode uniqueCode, String salutation, String firstName,
		String middleName, String lastName) {

	public static IntentProfile of(Intent intent, IntentUniqueCode uniqueCode) {
		return new IntentProfile(uniqueCode, intent.getSalutation(), intent.getFirstName(), intent.getMiddleName(),
				intent.getLastName());
	}
}
