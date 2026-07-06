package com.jieyue.ordercommission.salesgroupperson;

import com.jieyue.ordercommission.common.PagedResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sales-group-people")
public class SalesGroupPersonController {

    private final SalesGroupPersonService service;

    public SalesGroupPersonController(SalesGroupPersonService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<SalesGroupPersonResponse> list(
            @RequestParam(required = false) String salesGroup,
            @RequestParam(required = false) String personName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.list(salesGroup, personName, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SalesGroupPersonResponse create(@RequestBody SalesGroupPersonRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public SalesGroupPersonResponse update(@PathVariable Long id, @RequestBody SalesGroupPersonRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping
    public void delete(@RequestBody SalesGroupPersonBatchDeleteRequest request) {
        service.delete(request);
    }
}
