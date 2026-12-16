package in.lms.cca.dto;

import java.util.Date;

/** Registered CA as shown to visitors who are not logged in. */
public record RegisteredCADTO(String caName, Date expiryDate) {
}
