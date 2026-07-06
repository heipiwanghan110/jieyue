package com.jieyue.ordercommission.customer;



import java.util.List;



public record CustomerResponse(

        Long id,

        String customerCode,

        String customerName,

        List<String> aliases,

        String department,

        String orderer,

        String procurementContact,

        String contactAddress,

        String contactPerson,

        CustomerStatus status,

        String statusLabel,

        String remarks

) {

    public static CustomerResponse from(Customer customer) {

        return new CustomerResponse(

                customer.getId(),

                customer.getCustomerCode(),

                customer.getCustomerName(),

                customer.getAliasList(),

                customer.getDepartment(),

                customer.getOrderer(),

                customer.getProcurementContact(),

                customer.getContactAddress(),

                customer.getContactPerson(),

                customer.getStatus(),

                customer.getStatus().getLabel(),

                customer.getRemarks()

        );

    }

}

