package com.victorvsi.stockmanager.movement.controller;

import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.time.PeriodQuery;
import com.victorvsi.stockmanager.movement.dto.StockEntryRequest;
import com.victorvsi.stockmanager.movement.dto.StockExitRequest;
import com.victorvsi.stockmanager.movement.dto.StockMovementFilter;
import com.victorvsi.stockmanager.movement.dto.StockMovementResponse;
import com.victorvsi.stockmanager.movement.service.StockMovementService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@Tag(name = "Stock movements")
@RequestMapping("/api/v1")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @PostMapping("/movements/entries")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "404", description = "Not Found")
    public ResponseEntity<StockMovementResponse> registerEntry(@Valid @RequestBody StockEntryRequest request) {
        return created(stockMovementService.registerEntry(request));
    }

    @PostMapping("/movements/exits")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "404", description = "Not Found")
    public ResponseEntity<StockMovementResponse> registerExit(@Valid @RequestBody StockExitRequest request) {
        return created(stockMovementService.registerExit(request));
    }

    @GetMapping("/movements")
    public PageResponse<StockMovementResponse> findAll(
            @RequestParam(required = false) UUID productId,
            @ParameterObject @Valid StockMovementFilter filter,
            @ParameterObject @Valid PeriodQuery period,
            @ParameterObject @Valid PageQuery page) {
        return stockMovementService.findAll(productId, filter, period, page);
    }

    @GetMapping("/products/{id}/movements")
    public PageResponse<StockMovementResponse> findByProduct(
            @PathVariable UUID id,
            @ParameterObject @Valid StockMovementFilter filter,
            @ParameterObject @Valid PeriodQuery period,
            @ParameterObject @Valid PageQuery page) {
        return stockMovementService.findByProduct(id, filter, period, page);
    }

    @GetMapping("/movements/{id}")
    public StockMovementResponse findById(@PathVariable UUID id) {
        return stockMovementService.findById(id);
    }

    private static ResponseEntity<StockMovementResponse> created(StockMovementResponse movement) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/movements/{id}")
                .buildAndExpand(movement.id())
                .toUri();
        return ResponseEntity.created(location).body(movement);
    }
}
