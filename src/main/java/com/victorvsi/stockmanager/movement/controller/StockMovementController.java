package com.victorvsi.stockmanager.movement.controller;

import com.victorvsi.stockmanager.movement.dto.StockEntryRequest;
import com.victorvsi.stockmanager.movement.dto.StockExitRequest;
import com.victorvsi.stockmanager.movement.dto.StockMovementResponse;
import com.victorvsi.stockmanager.movement.service.StockMovementService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/movements")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @PostMapping("/entries")
    public ResponseEntity<StockMovementResponse> registerEntry(@Valid @RequestBody StockEntryRequest request) {
        return created(stockMovementService.registerEntry(request));
    }

    @PostMapping("/exits")
    public ResponseEntity<StockMovementResponse> registerExit(@Valid @RequestBody StockExitRequest request) {
        return created(stockMovementService.registerExit(request));
    }

    @GetMapping("/{id}")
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
