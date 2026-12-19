package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuditLog;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void logSavesAuditEntryWithNullMessage() {
        auditLogService.log("TRANSFER", "Employee", 1L, AuditStatus.FAILED, null);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertEquals("TRANSFER", saved.getAction());
        assertEquals("Employee", saved.getEntityName());
        assertEquals(1L, saved.getEntityId());
        assertEquals(AuditStatus.FAILED, saved.getStatus());
        assertNull(saved.getMessage());
    }

    @Test
    void logKeepsShortMessageAsIs() {
        auditLogService.log("TRANSFER", "Employee", 2L, AuditStatus.SUCCESS, "ok");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertEquals("ok", captor.getValue().getMessage());
    }

    @Test
    void logTruncatesMessageLongerThan500Chars() {
        String longMessage = "a".repeat(600);
        auditLogService.log("TRANSFER", "Employee", 3L, AuditStatus.FAILED, longMessage);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertEquals(500, captor.getValue().getMessage().length());
        assertEquals("a".repeat(500), captor.getValue().getMessage());
    }
}
