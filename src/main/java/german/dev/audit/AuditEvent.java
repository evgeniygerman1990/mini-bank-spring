package german.dev.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 100)
    private AuditEventType eventType;

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "account_number", length = 50)
    private String accountNumber;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    AuditEvent(AuditEventType eventType, String entityType, Long entityId,
               String accountNumber, String message, boolean success, LocalDateTime createdAt) {
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.accountNumber = accountNumber;
        this.message = message;
        this.success = success;
        this.createdAt = createdAt;
    }

    @Builder(builderMethodName = "fromDatabaseBuilder")
    public static AuditEvent fromDatabase(
            Long id,
            AuditEventType eventType,
            String entityType,
            Long entityId,
            String accountNumber,
            String message,
            boolean success,
            LocalDateTime createdAt) {

        AuditEvent event = new AuditEvent(
                eventType,
                entityType,
                entityId,
                accountNumber,
                message,
                success,
                createdAt
        );

        event.id = id;

        return event;
    }
}
