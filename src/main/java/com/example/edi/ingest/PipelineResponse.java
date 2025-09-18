package com.example.edi.ingest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PipelineResponse {
    private String runId;
    private String status; // DELIVERED | FAILED | VALIDATION_FAILED
    private Map<String, Object> canonical;
    private Object target;
    private List<String> logs = new ArrayList<>();

    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Map<String, Object> getCanonical() { return canonical; }
    public void setCanonical(Map<String, Object> canonical) { this.canonical = canonical; }
    public Object getTarget() { return target; }
    public void setTarget(Object target) { this.target = target; }
    public List<String> getLogs() { return logs; }
    public void setLogs(List<String> logs) { this.logs = logs; }
}

