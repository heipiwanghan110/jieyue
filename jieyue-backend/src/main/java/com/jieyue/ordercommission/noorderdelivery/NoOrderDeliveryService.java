package com.jieyue.ordercommission.noorderdelivery;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.customer.Customer;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.supplier.Supplier;
import com.jieyue.ordercommission.supplier.SupplierRepository;
import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class NoOrderDeliveryService {

    private static final String NO_SALES_GROUP = "__NO_SALES_GROUP__";

    private final NoOrderDeliveryRepository repository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final CurrentUserService currentUserService;

    public NoOrderDeliveryService(
            NoOrderDeliveryRepository repository,
            CustomerRepository customerRepository,
            SupplierRepository supplierRepository,
            CurrentUserService currentUserService
    ) {
        this.repository = repository;
        this.customerRepository = customerRepository;
        this.supplierRepository = supplierRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public Page<NoOrderDeliveryResponse> list(
            int page,
            int size,
            Long customerId,
            String productId,
            String status
    ) {
        UserAccount user = currentUserService.requireCurrentUser();
        String salesGroup = scopedSalesGroup(user);
        return repository.search(
                salesGroup,
                customerId,
                normalize(productId),
                normalize(status),
                PageRequest.of(Math.max(page, 0), Math.max(size, 1))
        ).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public NoOrderDeliveryResponse get(Long id) {
        UserAccount user = currentUserService.requireCurrentUser();
        NoOrderDeliveryRecord record = findVisible(id, user);
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<NoOrderDeliveryResponse> listForDeliveryNote(
            Long customerId,
            String productId,
            String status,
            List<Long> ids
    ) {
        UserAccount user = currentUserService.requireCurrentUser();
        if (ids != null && !ids.isEmpty()) {
            return ids.stream()
                    .map(id -> toResponse(findVisible(id, user)))
                    .toList();
        }
        String salesGroup = scopedSalesGroup(user);
        return repository.searchAll(
                        salesGroup,
                        customerId,
                        normalize(productId),
                        normalize(status)
                ).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NoOrderDeliveryResponse create(NoOrderDeliveryRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        validateRequest(request, user);
        NoOrderDeliveryRecord record = new NoOrderDeliveryRecord(request, user.getUsername());
        return toResponse(repository.save(record));
    }

    @Transactional
    public NoOrderDeliveryResponse update(Long id, NoOrderDeliveryRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        NoOrderDeliveryRecord record = findVisible(id, user);
        validateRequest(request, user);
        record.apply(request);
        return toResponse(repository.save(record));
    }

    @Transactional
    public void delete(NoOrderDeliveryBatchDeleteRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        List<Long> ids = request == null ? List.of() : request.ids();
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的无订单送货记录");
        }
        for (Long id : ids) {
            NoOrderDeliveryRecord record = findVisible(id, user);
            repository.delete(record);
        }
    }

    private NoOrderDeliveryRecord findVisible(Long id, UserAccount user) {
        NoOrderDeliveryRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("无订单送货记录不存在"));
        String scopedGroup = scopedSalesGroup(user);
        if (!scopedGroup.isEmpty() && !scopedGroup.equals(record.getSalesGroup())) {
            throw new IllegalArgumentException("不能操作其他销售组的无订单送货记录");
        }
        return record;
    }

    private void validateRequest(NoOrderDeliveryRequest request, UserAccount user) {
        if (request == null) {
            throw new IllegalArgumentException("请求不能为空");
        }
        if (request.deliveryDate() == null) {
            throw new IllegalArgumentException("送货日期不能为空");
        }
        if (normalize(request.salesGroup()).isEmpty()) {
            throw new IllegalArgumentException("采购组不能为空");
        }
        if (normalize(request.productName()).isEmpty()) {
            throw new IllegalArgumentException("商品名称不能为空");
        }
        if (request.quantity() == null || request.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("数量必须大于0");
        }
        String status = normalize(request.status());
        if (!status.isEmpty() && !status.equals("有订单") && !status.equals("无订单")) {
            throw new IllegalArgumentException("现况只能选择有订单或无订单");
        }
        String scopedGroup = scopedSalesGroup(user);
        if (!scopedGroup.isEmpty() && !scopedGroup.equals(normalize(request.salesGroup()))) {
            throw new IllegalArgumentException("只能录入自己销售组的无订单送货记录");
        }
        validateLength("采购组", request.salesGroup(), 64);
        validateLength("客户订购部门", request.customerOrderDept(), 128);
        validateLength("客户订购人", request.customerOrderContact(), 64);
        validateLength("客户采购", request.customerPurchaser(), 64);
        validateLength("客户料号", request.customerPartNo(), 64);
        validateLength("商品ID", request.productId(), 64);
        validateLength("商品名称", request.productName(), 128);
        validateLength("商品型号", request.model(), 256);
        validateLength("品牌", request.brand(), 64);
        validateLength("单位", request.unit(), 32);
        validateLength("销售负责人", request.assignee(), 64);
        validateLength("现况", request.status(), 64);
        validateLength("附件", request.attachmentNote(), 256);
        validateLength("供应商联系人", request.supplierContact(), 64);
        validateLength("供应商联系方式", request.supplierContactInfo(), 128);
    }

    private String scopedSalesGroup(UserAccount user) {
        if (user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.WAREHOUSE) {
            return "";
        }
        String salesGroup = normalize(user.getSalesGroup());
        return salesGroup.isEmpty() ? NO_SALES_GROUP : salesGroup;
    }

    private NoOrderDeliveryResponse toResponse(NoOrderDeliveryRecord record) {
        String customerName = record.getCustomerId() == null ? "" : customerRepository.findById(record.getCustomerId())
                .map(Customer::getCustomerName)
                .orElse("");
        String supplierName = record.getSupplierId() == null ? "" : supplierRepository.findById(record.getSupplierId())
                .map(Supplier::getSupplierName)
                .orElse("");
        return new NoOrderDeliveryResponse(
                record.getId(),
                record.getDeliveryDate(),
                record.getSalesGroup(),
                record.getCustomerId(),
                customerName,
                record.getCustomerOrderDept(),
                record.getCustomerOrderContact(),
                record.getCustomerPurchaser(),
                record.getCustomerPartNo(),
                record.getProductId(),
                record.getCustomerDescription(),
                record.getProductName(),
                record.getModel(),
                record.getBrand(),
                record.getQuantity(),
                record.getUnit(),
                record.getSalesPrice(),
                record.getSalesAmount(),
                record.getAssignee(),
                record.getStatus(),
                record.getCostPrice(),
                record.getCostAmount(),
                record.getAttachmentNote(),
                record.getSupplierId(),
                supplierName,
                record.getSupplierContact(),
                record.getSupplierContactInfo(),
                record.getRemarks(),
                record.getCreatedBy(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }

    private void validateLength(String field, String value, int max) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException(field + "长度不能超过" + max + "个字符");
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
