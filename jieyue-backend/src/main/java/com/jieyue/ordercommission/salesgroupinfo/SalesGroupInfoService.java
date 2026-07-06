package com.jieyue.ordercommission.salesgroupinfo;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.user.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SalesGroupInfoService {

    private final SalesGroupInfoRepository salesGroupInfoRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;

    public SalesGroupInfoService(
            SalesGroupInfoRepository salesGroupInfoRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService
    ) {
        this.salesGroupInfoRepository = salesGroupInfoRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesGroupInfoResponse> list(String companyShortName, String groupLeader, int page, int size) {
        Page<SalesGroupInfo> result = salesGroupInfoRepository.search(
                companyShortName,
                groupLeader,
                PageRequestSupport.of(page, size)
        );
        return PagedResponse.from(result.map(SalesGroupInfoResponse::from));
    }

    @Transactional(readOnly = true)
    public SalesGroupInfoResponse getById(Long id) {
        SalesGroupInfo info = salesGroupInfoRepository.findById(id)
                .orElseThrow(SalesGroupInfoNotFoundException::new);
        return SalesGroupInfoResponse.from(info);
    }

    @Transactional
    public SalesGroupInfoResponse create(SalesGroupInfoRequest request) {
        String shortName = request.companyShortName().trim();
        if (salesGroupInfoRepository.existsByCompanyShortName(shortName)) {
            throw new DuplicateCompanyShortNameException();
        }
        SalesGroupInfo info = new SalesGroupInfo(
                shortName,
                normalize(request.invoiceTitle()),
                normalize(request.invoiceTaxNo()),
                normalize(request.invoiceAddress()),
                normalize(request.invoicePhone()),
                normalize(request.invoiceBankName()),
                normalize(request.invoiceBankAccount()),
                normalize(request.deliveryRecipient()),
                normalize(request.deliveryPhone()),
                normalize(request.deliveryAddress()),
                normalize(request.groupLeader()),
                normalizeMembers(request.groupMembers()),
                normalize(request.warehouseContact())
        );
        info = salesGroupInfoRepository.save(info);
        UserAccount user = currentUserService.requireCurrentUser();
        operationLogService.logCreate(
                user,
                OperationLogSupport.ENTITY_SALES_GROUP_INFO,
                info.getId(),
                info.getCompanyShortName()
        );
        return SalesGroupInfoResponse.from(info);
    }

    @Transactional
    public SalesGroupInfoResponse update(Long id, SalesGroupInfoRequest request) {
        SalesGroupInfo info = salesGroupInfoRepository.findById(id)
                .orElseThrow(SalesGroupInfoNotFoundException::new);
        String shortName = request.companyShortName().trim();
        if (salesGroupInfoRepository.existsByCompanyShortNameAndIdNot(shortName, id)) {
            throw new DuplicateCompanyShortNameException();
        }
        UserAccount user = currentUserService.requireCurrentUser();
        logIfChanged(user, info.getId(), "companyShortName", info.getCompanyShortName(), shortName);
        logIfChanged(user, info.getId(), "groupLeader", info.getGroupLeader(), normalize(request.groupLeader()));
        info.update(
                shortName,
                normalize(request.invoiceTitle()),
                normalize(request.invoiceTaxNo()),
                normalize(request.invoiceAddress()),
                normalize(request.invoicePhone()),
                normalize(request.invoiceBankName()),
                normalize(request.invoiceBankAccount()),
                normalize(request.deliveryRecipient()),
                normalize(request.deliveryPhone()),
                normalize(request.deliveryAddress()),
                normalize(request.groupLeader()),
                normalizeMembers(request.groupMembers()),
                normalize(request.warehouseContact())
        );
        return SalesGroupInfoResponse.from(info);
    }

    @Transactional
    public void delete(Long id) {
        SalesGroupInfo info = salesGroupInfoRepository.findById(id)
                .orElseThrow(SalesGroupInfoNotFoundException::new);
        UserAccount user = currentUserService.requireCurrentUser();
        operationLogService.logChange(
                user,
                OperationLogSupport.ENTITY_SALES_GROUP_INFO,
                info.getId(),
                OperationLogSupport.ACTION_DELETE,
                info.getCompanyShortName(),
                null
        );
        salesGroupInfoRepository.delete(info);
    }

    private void logIfChanged(UserAccount user, Long id, String field, String oldValue, String newValue) {
        operationLogService.logChange(
                user,
                OperationLogSupport.ENTITY_SALES_GROUP_INFO,
                id,
                field,
                oldValue,
                newValue
        );
    }

    private List<String> normalizeMembers(List<String> members) {
        if (members == null) {
            return List.of();
        }
        return members.stream()
                .map(this::normalize)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
