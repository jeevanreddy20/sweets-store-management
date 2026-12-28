package com.sweetsstore.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class DailySalesReportDTO {

    private LocalDate date;

    private Long totalOrders;

    private BigDecimal totalRevenue;
}
