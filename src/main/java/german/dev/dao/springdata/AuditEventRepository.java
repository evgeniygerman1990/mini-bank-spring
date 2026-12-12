package german.dev.dao.springdata;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    Page<AuditEvent> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
    List<AuditEvent> findByAccountNumberOrderByCreatedAtDescIdDesc(String accountNumber);
    List<AuditEvent> findBySuccessFalseOrderByCreatedAtDescIdDesc();
    Page<AuditEvent> findByEventTypeOrderByCreatedAtDescIdDesc(
            AuditEventType eventType, Pageable pageable);

    @Query("""
            SELECT event FROM AuditEvent event
            WHERE event.createdAt >= :from
            ORDER BY event.createdAt DESC, event.id DESC
            """)
    List<AuditEvent> findRecentEvents(@Param("from") LocalDateTime from);
}
