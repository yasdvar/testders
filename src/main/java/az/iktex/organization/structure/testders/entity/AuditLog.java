package az.iktex.organization.structure.testders.entity;

import az.iktex.organization.structure.testders.enums.AuditStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @Column(name = "id", nullable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "action", nullable = false,length = 50)
    private String action;
    @Column(name = "entity_name", nullable = false,length = 50)
    private String entityName;
    @Column(name = "entity_id", nullable = true)
    private Long entityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false,length = 20)
    private AuditStatus status;

    @Column(name = "message", nullable = true,length = 500)
    private String message;

    @Column(name = "created_at", nullable = false,updatable = false,insertable = false)
    private LocalDateTime createdAt;
}
