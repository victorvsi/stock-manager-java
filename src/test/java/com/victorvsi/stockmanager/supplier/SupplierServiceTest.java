package com.victorvsi.stockmanager.supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.supplier.dto.SupplierRequest;
import com.victorvsi.stockmanager.supplier.dto.SupplierResponse;
import com.victorvsi.stockmanager.supplier.dto.SupplierStatusRequest;
import com.victorvsi.stockmanager.supplier.entity.Supplier;
import com.victorvsi.stockmanager.supplier.repository.SupplierRepository;
import com.victorvsi.stockmanager.supplier.service.SupplierService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    private SupplierService supplierService;

    @BeforeEach
    void setUp() {
        supplierService = new SupplierService(supplierRepository);
    }

    @Test
    void createNormalizesDocumentAndOptionalFields() {
        given(supplierRepository.existsByDocument("12345678000190")).willReturn(false);
        given(supplierRepository.saveAndFlush(any(Supplier.class))).willAnswer(invocation -> invocation.getArgument(0));

        SupplierResponse response = supplierService.create(
                new SupplierRequest(" Acme Distribution ", "12.345.678/0001-90", "  ", " +55 11 4000-1000 "));

        ArgumentCaptor<Supplier> saved = ArgumentCaptor.forClass(Supplier.class);
        verify(supplierRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Acme Distribution");
        assertThat(saved.getValue().getDocument()).isEqualTo("12345678000190");
        assertThat(saved.getValue().getEmail()).isNull();
        assertThat(saved.getValue().getPhone()).isEqualTo("+55 11 4000-1000");
        assertThat(response.active()).isTrue();
    }

    @Test
    void createKeepsLettersOfAlphanumericDocumentsInUppercase() {
        given(supplierRepository.existsByDocument("12ABC34501DE35")).willReturn(false);
        given(supplierRepository.saveAndFlush(any(Supplier.class))).willAnswer(invocation -> invocation.getArgument(0));

        SupplierResponse response =
                supplierService.create(new SupplierRequest("Acme", "12.abc.345/01de-35", null, null));

        assertThat(response.document()).isEqualTo("12ABC34501DE35");
    }

    @Test
    void createWithoutDocumentSkipsUniquenessCheck() {
        given(supplierRepository.saveAndFlush(any(Supplier.class))).willAnswer(invocation -> invocation.getArgument(0));

        SupplierResponse response = supplierService.create(new SupplierRequest("Acme", "  ", null, null));

        assertThat(response.document()).isNull();
        verify(supplierRepository, never()).existsByDocument(anyString());
    }

    @Test
    void createRejectsDuplicateDocument() {
        given(supplierRepository.existsByDocument("12345678000190")).willReturn(true);

        assertThatThrownBy(() -> supplierService.create(new SupplierRequest("Acme", "12345678000190", null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("12345678000190");
        verify(supplierRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateRejectsDocumentUsedByAnotherSupplier() {
        UUID id = UUID.randomUUID();
        given(supplierRepository.findById(id)).willReturn(Optional.of(supplier()));
        given(supplierRepository.existsByDocumentAndIdNot("99999999000199", id)).willReturn(true);

        assertThatThrownBy(() -> supplierService.update(id, new SupplierRequest("Acme", "99999999000199", null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateCanRemoveDocument() {
        UUID id = UUID.randomUUID();
        Supplier supplier = supplier();
        given(supplierRepository.findById(id)).willReturn(Optional.of(supplier));
        given(supplierRepository.saveAndFlush(supplier)).willReturn(supplier);

        SupplierResponse response =
                supplierService.update(id, new SupplierRequest("Acme", null, "sales@acme.example", null));

        assertThat(response.document()).isNull();
        assertThat(response.email()).isEqualTo("sales@acme.example");
    }

    @Test
    void updateStatusDeactivatesSupplier() {
        UUID id = UUID.randomUUID();
        Supplier supplier = supplier();
        given(supplierRepository.findById(id)).willReturn(Optional.of(supplier));
        given(supplierRepository.saveAndFlush(supplier)).willReturn(supplier);

        SupplierResponse response = supplierService.updateStatus(id, new SupplierStatusRequest(false));

        assertThat(response.active()).isFalse();
    }

    @Test
    void findByIdThrowsWhenSupplierDoesNotExist() {
        UUID id = UUID.randomUUID();
        given(supplierRepository.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Supplier");
    }

    private Supplier supplier() {
        return new Supplier("Acme", "12345678000190", null, null);
    }
}
