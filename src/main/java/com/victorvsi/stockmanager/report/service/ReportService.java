package com.victorvsi.stockmanager.report.service;

import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.time.PeriodQuery;
import com.victorvsi.stockmanager.common.time.PeriodQuery.Period;
import com.victorvsi.stockmanager.movement.entity.MovementType;
import com.victorvsi.stockmanager.report.dto.LowStockItem;
import com.victorvsi.stockmanager.report.dto.ProductMovementTotals;
import com.victorvsi.stockmanager.report.dto.StockSummaryResponse;
import com.victorvsi.stockmanager.report.dto.StockSummaryResponse.MovementCounts;
import com.victorvsi.stockmanager.report.repository.ReportRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final Limit LOWEST_STOCK_LIMIT = Limit.of(5);

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public StockSummaryResponse summarize(PeriodQuery query) {
        Period period = query.toPeriod();
        return new StockSummaryResponse(
                reportRepository.countActiveProducts(),
                reportRepository.countLowStockProducts(),
                MovementCounts.of(
                        reportRepository.countMovements(MovementType.ENTRY, period.start(), period.end()),
                        reportRepository.countMovements(MovementType.EXIT, period.start(), period.end())),
                reportRepository.findLowestStock(LOWEST_STOCK_LIMIT));
    }

    public PageResponse<LowStockItem> findLowStock(PageQuery page) {
        return PageResponse.from(reportRepository.findLowStock(page.unsorted()));
    }

    public PageResponse<ProductMovementTotals> findMovementTotals(PeriodQuery query, PageQuery page) {
        Period period = query.toPeriod();
        return PageResponse.from(
                reportRepository.findMovementTotals(period.start(), period.end(), page.unsorted()));
    }
}
