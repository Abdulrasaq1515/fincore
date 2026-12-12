package com.fincore.service;

import com.fincore.model.AuditLog;
import com.fincore.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(String actorId, String action, String entityType, String entityId, String metadata) {
        auditLogRepository.save(new AuditLog(actorId, action, entityType, entityId, metadata));
    }
}
