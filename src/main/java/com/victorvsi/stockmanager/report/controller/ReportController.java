package com.victorvsi.stockmanager.report.controller;

import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.time.PeriodQuery;
import com.victorvsi.stockmanager.report.dto.LowStockItem;
import com.victorvsi.stockmanager.report.dto.ProductMovementTotals;
import com.victorvsi.stockmanager.report.dto.StockSummaryResponse;
import com.victorvsi.stockmanager.report.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Reports")
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public StockSummaryResponse summarize(@ParameterObject @Valid PeriodQuery period) {
        return reportService.summarize(period);
    }

    @GetMapping("/low-stock")
    public PageResponse<LowStockItem> findLowStock(@ParameterObject @Valid PageQuery page) {
        return reportService.findLowStock(page);
    }

    @GetMapping("/movements")
    public PageResponse<ProductMovementTotals> findMovementTotals(
            @ParameterObject @Valid PeriodQuery period, @ParameterObject @Valid PageQuery page) {
        return reportService.findMovementTotals(period, page);
    }
}
