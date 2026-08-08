package com.bvbs.dto.response;

import com.bvbs.entity.AuditLog;
import java.util.List;

public class AuditLogListResponse {

    private List<AuditLog> logs;

    private long total;

    private int limit;

    private int skip;

    public AuditLogListResponse() {}

    public AuditLogListResponse(List<AuditLog> logs, long total, int limit, int skip) {
        this.logs = logs;
        this.total = total;
        this.limit = limit;
        this.skip = skip;
    }

    public List<AuditLog> getLogs() {
        return logs;
    }

    public void setLogs(List<AuditLog> logs) {
        this.logs = logs;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    public int getSkip() {
        return skip;
    }

    public void setSkip(int skip) {
        this.skip = skip;
    }
}
