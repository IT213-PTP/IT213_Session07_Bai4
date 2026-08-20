package com.rikkei.banking.dto;

/**
 * Java Record đại diện cho dữ liệu khiếu nại đã bóc tách từ câu chat tự do của khách hàng.
 */
public record ComplaintExtraction(
    String orderCode, 
    String issueType, 
    int delayHours, 
    String customerDemand,
    boolean requiresUrgentEscalation
) {}
