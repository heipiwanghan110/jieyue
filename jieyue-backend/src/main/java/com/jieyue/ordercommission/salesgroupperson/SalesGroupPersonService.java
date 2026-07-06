package com.jieyue.ordercommission.salesgroupperson;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class SalesGroupPersonService {

    private final SalesGroupPersonRepository repository;
    private final CurrentUserService currentUserService;

    public SalesGroupPersonService(
            SalesGroupPersonRepository repository,
            CurrentUserService currentUserService
    ) {
        this.repository = repository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesGroupPersonResponse> list(String salesGroup, String personName, int page, int size) {
        currentUserService.requireCurrentUser();
        Page<SalesGroupPerson> result = repository.search(
                normalize(salesGroup),
                normalize(personName),
                PageRequestSupport.of(page, size)
        );
        return PagedResponse.from(result.map(SalesGroupPersonResponse::from));
    }

    @Transactional
    public SalesGroupPersonResponse create(SalesGroupPersonRequest request) {
        currentUserService.requireCurrentUser();
        validate(request);
        validatePersonNotInOtherSalesGroup(request, null);
        SalesGroupPerson person = new SalesGroupPerson(
                normalize(request.salesGroup()),
                normalize(request.personName()),
                normalize(request.phone()),
                request.salary(),
                request.rent(),
                request.taxAmount(),
                request.otherExpense()
        );
        return SalesGroupPersonResponse.from(repository.save(person));
    }

    @Transactional
    public SalesGroupPersonResponse update(Long id, SalesGroupPersonRequest request) {
        currentUserService.requireCurrentUser();
        validate(request);
        validatePersonNotInOtherSalesGroup(request, id);
        SalesGroupPerson person = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("销售组人员信息不存在"));
        person.update(
                normalize(request.salesGroup()),
                normalize(request.personName()),
                normalize(request.phone()),
                request.salary(),
                request.rent(),
                request.taxAmount(),
                request.otherExpense()
        );
        return SalesGroupPersonResponse.from(person);
    }

    @Transactional
    public void delete(SalesGroupPersonBatchDeleteRequest request) {
        currentUserService.requireCurrentUser();
        List<Long> ids = request == null ? List.of() : request.ids();
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的销售组人员信息");
        }
        for (Long id : new LinkedHashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            SalesGroupPerson person = repository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("销售组人员信息不存在"));
            repository.delete(person);
        }
    }

    private void validate(SalesGroupPersonRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求不能为空");
        }
        if (normalize(request.salesGroup()).isEmpty()) {
            throw new IllegalArgumentException("销售组不能为空");
        }
        if (normalize(request.personName()).isEmpty()) {
            throw new IllegalArgumentException("人员姓名不能为空");
        }
        if (isBlankAmount(request.salary())
                && isBlankAmount(request.rent())
                && isBlankAmount(request.taxAmount())
                && isBlankAmount(request.otherExpense())) {
            throw new IllegalArgumentException("工资、房租、税赋金额、其他支出必须至少填写一项");
        }
    }

    private void validatePersonNotInOtherSalesGroup(SalesGroupPersonRequest request, Long excludeId) {
        String salesGroup = normalize(request.salesGroup());
        String personName = normalize(request.personName());
        if (repository.existsInOtherSalesGroup(personName, salesGroup, excludeId)) {
            throw new IllegalArgumentException("该成员已在其他销售组录入，不能重复录入");
        }
    }

    private boolean isBlankAmount(BigDecimal value) {
        return value == null;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
