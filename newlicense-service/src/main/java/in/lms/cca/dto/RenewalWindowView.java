package in.lms.cca.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** The parts of the license service's renewal window that the renewal form depends on. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RenewalWindowView {

	private boolean canApply;
	private boolean delayDocumentRequired;
	private LocalDate issueDate;
	private String message;

	public boolean isCanApply() {
		return canApply;
	}

	public void setCanApply(boolean canApply) {
		this.canApply = canApply;
	}

	public boolean isDelayDocumentRequired() {
		return delayDocumentRequired;
	}

	public void setDelayDocumentRequired(boolean delayDocumentRequired) {
		this.delayDocumentRequired = delayDocumentRequired;
	}

	public LocalDate getIssueDate() {
		return issueDate;
	}

	public void setIssueDate(LocalDate issueDate) {
		this.issueDate = issueDate;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
}
