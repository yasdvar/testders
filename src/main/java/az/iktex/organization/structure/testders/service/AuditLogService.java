package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuditLog;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String action, String entityName, Long entityId, AuditStatus auditStatus, String message){
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setEntityName(entityName);
        auditLog.setEntityId(entityId);
        auditLog.setStatus(auditStatus);
        auditLog.setMessage(message!=null && message.length()>500 ? message.substring(0,500):message);
        auditLogRepository.save(auditLog);

    }



}
