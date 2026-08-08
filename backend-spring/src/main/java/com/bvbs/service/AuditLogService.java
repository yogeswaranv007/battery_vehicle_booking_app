package com.bvbs.service;

import com.bvbs.entity.AuditLog;
import com.bvbs.entity.User;
import com.bvbs.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private static final Logger logger = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void logAudit(String action, User user, User performedBy, String email, String role,
                         String details, String reason, String ipAddress, String userAgent,
                         String status, String errorMessage) {
        try {
            AuditLog log = new AuditLog();
            log.setAction(action);
            log.setUser(user);
            log.setPerformedBy(performedBy);
            log.setEmail(email != null ? email : (user != null ? user.getEmail() : null));
            log.setRole(role != null ? role : (user != null ? user.getRole() : null));
            log.setDetails(details);
            log.setReason(reason);
            log.setIpAddress(ipAddress);
            log.setUserAgent(userAgent);
            log.setStatus(status != null ? status : "success");
            log.setErrorMessage(errorMessage);

            auditLogRepository.save(log);
        } catch (Exception e) {
            logger.error("Error writing audit log for action: {}", action, e);
        }
    }
}
