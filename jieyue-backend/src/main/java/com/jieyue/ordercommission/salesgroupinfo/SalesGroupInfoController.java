package com.jieyue.ordercommission.salesgroupinfo;

import com.jieyue.ordercommission.common.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sales-group-infos")
public class SalesGroupInfoController {

    private final SalesGroupInfoService salesGroupInfoService;

    public SalesGroupInfoController(SalesGroupInfoService salesGroupInfoService) {
        this.salesGroupInfoService = salesGroupInfoService;
    }

    @GetMapping
    public PagedResponse<SalesGroupInfoResponse> list(
            @RequestParam(required = false) String companyShortName,
            @RequestParam(required = false) String groupLeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return salesGroupInfoService.list(companyShortName, groupLeader, page, size);
    }

    @GetMapping("/{id}")
    public SalesGroupInfoResponse getById(@PathVariable Long id) {
        return salesGroupInfoService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SalesGroupInfoResponse create(@Valid @RequestBody SalesGroupInfoRequest request) {
        return salesGroupInfoService.create(request);
    }

    @PutMapping("/{id}")
    public SalesGroupInfoResponse update(@PathVariable Long id, @Valid @RequestBody SalesGroupInfoRequest request) {
        return salesGroupInfoService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        salesGroupInfoService.delete(id);
    }
}
