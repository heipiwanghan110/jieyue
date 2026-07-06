package com.jieyue.ordercommission.customer;



import jakarta.validation.constraints.NotBlank;

import jakarta.validation.constraints.NotNull;



import java.util.List;



public record CustomerRequest(

        @NotBlank String customerCode,

        @NotBlank String customerName,

        List<String> aliases,

        String department,

        String orderer,

        String procurementContact,

        String contactAddress,

        String contactPerson,

        @NotNull CustomerStatus status,

        String remarks

) {

}

