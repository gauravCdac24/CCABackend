package in.lms.cca.service.Impl;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.lms.cca.entity.AuditShortComingsEntity;
import in.lms.cca.entity.ApplicationAuditEntity;
import in.lms.cca.entity.ESignedDocumentsEntity;
import in.lms.cca.repository.ApplicationAuditRepository;
import in.lms.cca.repository.ESignedDocumentsRepository;
import in.lms.cca.util.global.AuditApplicationContext;
import in.lms.cca.service.EsignedDocumentsService;

@Service
@Transactional
public class ESignedDocumentsServiceImpl implements EsignedDocumentsService {
	
	@Autowired
	private ESignedDocumentsRepository documentsRepository;

	@Autowired
	private ApplicationAuditRepository applicationAuditRepository;

	@Override
	public ESignedDocumentsEntity getEsignDocumentById(Long eSignDocId) {
	
		return documentsRepository.getEsignDocumentById( eSignDocId);
	}

	@Override
	public Optional<ESignedDocumentsEntity> addEsignDocument(ESignedDocumentsEntity edoc) {
		if (edoc == null) {
            return Optional.empty();
        }

        try {
        	ESignedDocumentsEntity savedESignedDocumentsEntity = documentsRepository.save(edoc);
            return Optional.of(savedESignedDocumentsEntity);
        } catch (Exception e) {
            return Optional.empty();
        }
	}

	@Override
	public List<ESignedDocumentsEntity> getEsignDocumentByUserName(String eSignDocId) {
		// TODO Auto-generated method stub
		List<ESignedDocumentsEntity> documents = documentsRepository.getEsignDocumentByUserName( eSignDocId);
		if (AuditApplicationContext.getIntentAppId() == null) {
			return documents;
		}
		// Signed documents only carry the user: take the ones signed during this application's audit.
		List<ApplicationAuditEntity> audits = applicationAuditRepository.getByApplicantUserNames(eSignDocId);
		Date from = audits.stream().filter(audit -> AuditApplicationContext.matches(audit.getIntentAppId()))
				.map(ApplicationAuditEntity::getCreated).min(Comparator.naturalOrder()).orElse(null);
		if (from == null) {
			return List.of();
		}
		Date until = audits.stream().filter(audit -> !AuditApplicationContext.matches(audit.getIntentAppId()))
				.map(ApplicationAuditEntity::getCreated).filter(created -> created.after(from))
				.min(Comparator.naturalOrder()).orElse(null);
		return documents.stream()
				.filter(document -> !document.getCreated().before(from)
						&& (until == null || document.getCreated().before(until)))
				.toList();
	}
	
	

}
