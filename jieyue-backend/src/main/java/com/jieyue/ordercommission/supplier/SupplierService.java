package com.jieyue.ordercommission.supplier;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.user.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;
    private final OrderLineRepository orderLineRepository;

    public SupplierService(
            SupplierRepository supplierRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService,
            OrderLineRepository orderLineRepository
    ) {
        this.supplierRepository = supplierRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
        this.orderLineRepository = orderLineRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SupplierResponse> list(String name, String contact, int page, int size) {
        Page<Supplier> result = supplierRepository.search(name, contact, PageRequestSupport.of(page, size));
        return PagedResponse.from(result.map(SupplierResponse::from));
    }

    @Transactional(readOnly = true)
    public SupplierResponse getById(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(SupplierNotFoundException::new);
        return SupplierResponse.from(supplier);
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> listSelectable() {
        return supplierRepository.findByStatus(SupplierStatus.ACTIVE).stream()
                .map(SupplierResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> matchActive(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String trimmed = keyword.trim();
        return supplierRepository.findByStatus(SupplierStatus.ACTIVE).stream()
                .filter(supplier -> supplier.matchesKeyword(trimmed))
                .map(SupplierResponse::from)
                .toList();
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        Supplier supplier = new Supplier(
                request.supplierName().trim(),
                normalize(request.contactPerson()),
                normalize(request.contactInfo()),
                normalize(request.mainCategory()),
                request.status(),
                normalize(request.remarks())
        );
        supplier = supplierRepository.save(supplier);
        UserAccount user = currentUserService.requireCurrentUser();
        operationLogService.logCreate(
                user,
                OperationLogSupport.ENTITY_SUPPLIER,
                supplier.getId(),
                supplier.getSupplierName()
        );
        return SupplierResponse.from(supplier);
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(SupplierNotFoundException::new);
        UserAccount user = currentUserService.requireCurrentUser();
        logIfChanged(user, supplier.getId(), "supplierName", supplier.getSupplierName(), request.supplierName().trim());
        logIfChanged(user, supplier.getId(), "status", supplier.getStatus().name(), request.status().name());
        supplier.update(
                request.supplierName().trim(),
                normalize(request.contactPerson()),
                normalize(request.contactInfo()),
                normalize(request.mainCategory()),
                request.status(),
                normalize(request.remarks())
        );
        return SupplierResponse.from(supplier);
    }

    @Transactional
    public void deleteSuppliers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的供应商");
        }
        UserAccount user = currentUserService.requireCurrentUser();
        for (Long id : new LinkedHashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            Supplier supplier = supplierRepository.findById(id)
                    .orElseThrow(SupplierNotFoundException::new);
            if (orderLineRepository.existsBySupplierId(supplier.getId())) {
                throw new IllegalArgumentException(
                        "供应商「" + supplier.getSupplierName() + "」已被订单行引用，无法删除"
                );
            }
            operationLogService.logChange(
                    user,
                    OperationLogSupport.ENTITY_SUPPLIER,
                    supplier.getId(),
                    OperationLogSupport.ACTION_DELETE,
                    supplier.getSupplierName(),
                    null
            );
            supplierRepository.delete(supplier);
        }
    }

    private void logIfChanged(UserAccount user, Long id, String field, String oldValue, String newValue) {
        operationLogService.logChange(user, OperationLogSupport.ENTITY_SUPPLIER, id, field, oldValue, newValue);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
