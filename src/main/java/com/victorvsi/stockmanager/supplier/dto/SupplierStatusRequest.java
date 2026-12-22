package com.victorvsi.stockmanager.supplier.dto;

import jakarta.validation.constraints.NotNull;

public record SupplierStatusRequest(@NotNull Boolean active) {}
