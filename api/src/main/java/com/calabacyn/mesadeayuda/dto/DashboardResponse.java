package com.calabacyn.mesadeayuda.dto;

import java.util.Map;

public record DashboardResponse(
        long open,
        long inProgress,
        long waitingUser,
        long breachedActive,
        Double avgFirstResponseMinutes,
        Double avgResolutionMinutes,
        double firstResponseSlaCompliance,
        double resolutionSlaCompliance,
        Map<String, Long> activeByCategory,
        Map<String, Long> activeByPriority) {
}
