package in.lms.cca.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import in.lms.cca.entity.Intent;
import in.lms.cca.entity.IntentUniqueCode;

class IntentProfileTest {

	@Test
	void addsTheNameNextToTheUniqueCodeDetails() {
		IntentUniqueCode code = new IntentUniqueCode();
		code.setEmailId("a@b.in");
		Intent intent = new Intent();
		intent.setFirstName("Asha");
		intent.setLastName("Rao");

		JsonNode json = new ObjectMapper().registerModule(new JavaTimeModule()).valueToTree(IntentProfile.of(intent, code));

		assertEquals("a@b.in", json.path("emailId").asText());
		assertEquals("Asha", json.path("firstName").asText());
		assertEquals("Rao", json.path("lastName").asText());
	}
}
