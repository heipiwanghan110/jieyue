package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.importbatch.ImportBatchResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final OrderService orderService;

    public InvoiceController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/import")
    public ImportBatchResponse importInvoices(@RequestParam("file") MultipartFile file) throws IOException {
        return orderService.importInvoices(file);
    }
}
