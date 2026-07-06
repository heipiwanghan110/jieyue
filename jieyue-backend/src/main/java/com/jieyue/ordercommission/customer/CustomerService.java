package com.jieyue.ordercommission.customer;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.user.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;
    private final OrderLineRepository orderLineRepository;
    private final OrderGroupRepository orderGroupRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService,
            OrderLineRepository orderLineRepository,
            OrderGroupRepository orderGroupRepository
    ) {
        this.customerRepository = customerRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
        this.orderLineRepository = orderLineRepository;
        this.orderGroupRepository = orderGroupRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CustomerResponse> list(String name, String code, int page, int size) {
        Page<Customer> result = customerRepository.search(name, code, PageRequestSupport.of(page, size));
        return PagedResponse.from(result.map(CustomerResponse::from));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> listSelectable() {
        return customerRepository.findByStatus(CustomerStatus.ACTIVE).stream()
                .map(CustomerResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> matchActive(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String trimmed = keyword.trim();
        return customerRepository.findByStatus(CustomerStatus.ACTIVE).stream()
                .filter(customer -> customer.matchesKeyword(trimmed))
                .map(CustomerResponse::from)
                .toList();
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByCustomerCode(request.customerCode())) {
            throw new DuplicateCustomerCodeException();
        }
        Customer customer = new Customer(
                request.customerCode().trim(),
                request.customerName().trim(),
                request.aliases(),
                normalize(request.department()),
                normalize(request.orderer()),
                normalize(request.procurementContact()),
                normalize(request.contactAddress()),
                normalize(request.contactPerson()),
                request.status(),
                normalize(request.remarks())
        );
        customer = customerRepository.save(customer);
        UserAccount user = currentUserService.requireCurrentUser();
        operationLogService.logCreate(
                user,
                OperationLogSupport.ENTITY_CUSTOMER,
                customer.getId(),
                customer.getCustomerName() + " (" + customer.getCustomerCode() + ")"
        );
        return CustomerResponse.from(customer);
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(CustomerNotFoundException::new);
        if (customerRepository.existsByCustomerCodeAndIdNot(request.customerCode(), id)) {
            throw new DuplicateCustomerCodeException();
        }
        UserAccount user = currentUserService.requireCurrentUser();
        logIfChanged(user, customer.getId(), "customerCode", customer.getCustomerCode(), request.customerCode().trim());
        logIfChanged(user, customer.getId(), "customerName", customer.getCustomerName(), request.customerName().trim());
        logIfChanged(user, customer.getId(), "status", customer.getStatus().name(), request.status().name());
        customer.update(
                request.customerCode().trim(),
                request.customerName().trim(),
                request.aliases(),
                normalize(request.department()),
                normalize(request.orderer()),
                normalize(request.procurementContact()),
                normalize(request.contactAddress()),
                normalize(request.contactPerson()),
                request.status(),
                normalize(request.remarks())
        );
        return CustomerResponse.from(customer);
    }

    @Transactional
    public void deleteCustomers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的客户");
        }
        UserAccount user = currentUserService.requireCurrentUser();
        for (Long id : new LinkedHashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            Customer customer = customerRepository.findById(id)
                    .orElseThrow(CustomerNotFoundException::new);
            ensureCustomerDeletable(customer);
            operationLogService.logChange(
                    user,
                    OperationLogSupport.ENTITY_CUSTOMER,
                    customer.getId(),
                    OperationLogSupport.ACTION_DELETE,
                    customer.getCustomerName() + " (" + customer.getCustomerCode() + ")",
                    null
            );
            customerRepository.delete(customer);
        }
    }

    private void ensureCustomerDeletable(Customer customer) {
        Long customerId = customer.getId();
        if (orderLineRepository.existsByCustomerId(customerId)
                || orderGroupRepository.existsByCustomerId(customerId)) {
            throw new IllegalArgumentException(
                    "客户「" + customer.getCustomerName() + "」已被订单引用，无法删除"
            );
        }
    }

    private void logIfChanged(UserAccount user, Long id, String field, String oldValue, String newValue) {
        operationLogService.logChange(user, OperationLogSupport.ENTITY_CUSTOMER, id, field, oldValue, newValue);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
