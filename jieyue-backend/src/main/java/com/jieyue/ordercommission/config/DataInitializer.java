package com.jieyue.ordercommission.config;

import com.jieyue.ordercommission.customer.Customer;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.customer.CustomerStatus;
import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderGroupSummaryHelper;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.SettlementStatus;
import com.jieyue.ordercommission.pricing.PricingService;
import com.jieyue.ordercommission.sku.Sku;
import com.jieyue.ordercommission.sku.SkuCommissionRate;
import com.jieyue.ordercommission.sku.SkuCommissionRateRepository;
import com.jieyue.ordercommission.sku.SkuRepository;
import com.jieyue.ordercommission.sku.SkuStatus;
import com.jieyue.ordercommission.supplier.Supplier;
import com.jieyue.ordercommission.supplier.SupplierRepository;
import com.jieyue.ordercommission.supplier.SupplierStatus;
import com.jieyue.ordercommission.salesgroupinfo.SalesGroupInfoSeeder;
import com.jieyue.ordercommission.security.ReversiblePasswordCipher;
import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserAccountRepository;
import com.jieyue.ordercommission.user.UserRole;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Component
public class DataInitializer implements ApplicationRunner {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final ReversiblePasswordCipher passwordCipher;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final SkuRepository skuRepository;
    private final OrderGroupRepository orderGroupRepository;
    private final OrderLineRepository orderLineRepository;
    private final SkuCommissionRateRepository skuCommissionRateRepository;
    private final PricingService pricingService;
    private final SalesGroupInfoSeeder salesGroupInfoSeeder;

    public DataInitializer(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            ReversiblePasswordCipher passwordCipher,
            CustomerRepository customerRepository,
            SupplierRepository supplierRepository,
            SkuRepository skuRepository,
            OrderGroupRepository orderGroupRepository,
            OrderLineRepository orderLineRepository,
            SkuCommissionRateRepository skuCommissionRateRepository,
            PricingService pricingService,
            SalesGroupInfoSeeder salesGroupInfoSeeder
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordCipher = passwordCipher;
        this.customerRepository = customerRepository;
        this.supplierRepository = supplierRepository;
        this.skuRepository = skuRepository;
        this.orderGroupRepository = orderGroupRepository;
        this.orderLineRepository = orderLineRepository;
        this.skuCommissionRateRepository = skuCommissionRateRepository;
        this.pricingService = pricingService;
        this.salesGroupInfoSeeder = salesGroupInfoSeeder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        seedUsers();
        seedDemoBusinessData();
        salesGroupInfoSeeder.seedFromExcelFile();
    }

    private void seedUsers() {
        if (userAccountRepository.count() == 0) {
            userAccountRepository.save(createUser("admin", "admin123", "管理员", UserRole.ADMIN, null, null));
            userAccountRepository.save(createUser("sales", "sales123", "销售员张三", UserRole.SALES, "王伟昭", "JY"));
            userAccountRepository.save(createUser("sales_lead", "lead123", "销售组长李四", UserRole.SALES_LEAD, null, "JY"));
            userAccountRepository.save(createUser("warehouse", "warehouse123", "仓库王五", UserRole.WAREHOUSE, null, "JY"));
        }
    }

    private UserAccount createUser(
            String username,
            String plainPassword,
            String displayName,
            UserRole role,
            String assigneeName,
            String salesGroup
    ) {
        UserAccount user = new UserAccount(
                username,
                passwordEncoder.encode(plainPassword),
                displayName,
                role,
                assigneeName,
                salesGroup
        );
        user.updatePasswordCredentials(user.getPasswordHash(), passwordCipher.encrypt(plainPassword));
        return user;
    }

    private void seedDemoBusinessData() {
        if (customerRepository.count() > 0) {
            return;
        }

        Customer csot = customerRepository.save(new Customer(
                "CSOT-MRO",
                "广州华星光电",
                List.of("华星光电", "CSOT"),
                "MRO采购部",
                "王工",
                "刘小姐",
                "广州市黄埔区科学城光谱中路1号",
                "张经理",
                CustomerStatus.ACTIVE,
                "演示客户：主力面板客户"
        ));
        Customer foxconn = customerRepository.save(new Customer(
                "FOXCONN-GZ",
                "广州富士康",
                List.of("富士康", "鸿海"),
                "设备维护部",
                "陈工",
                "黄小姐",
                "广州市增城区富士康科技园",
                "李主管",
                CustomerStatus.ACTIVE,
                "演示客户：JY"
        ));
        Customer byd = customerRepository.save(new Customer(
                "BYD-SZ",
                "深圳比亚迪",
                List.of("比亚迪", "BYD"),
                "电子采购部",
                "赵工",
                "周小姐",
                "深圳市坪山区比亚迪路3009号",
                "王联系人",
                CustomerStatus.ACTIVE,
                "演示客户：用于销售组数据隔离"
        ));

        Supplier weiqi = supplierRepository.save(new Supplier(
                "广州唯奇电源",
                "李工",
                "13800000001",
                "胶带/耗材/电源",
                SupplierStatus.ACTIVE,
                "常用供应商"
        ));
        Supplier sanm = supplierRepository.save(new Supplier(
                "深圳三美工业",
                "陈经理",
                "13800000002",
                "工业备件",
                SupplierStatus.ACTIVE,
                "价格稳定"
        ));
        Supplier huayu = supplierRepository.save(new Supplier(
                "东莞华誉包装",
                "黄小姐",
                "13800000003",
                "包装材料",
                SupplierStatus.ACTIVE,
                "交期较快"
        ));

        Sku tape = skuRepository.save(new Sku(
                "4214474015-10",
                "10257270",
                "DOUBLE TAPE",
                "DOUBLE TAPE",
                "1250;绿",
                "3M",
                "卷",
                "王伟昭",
                12,
                bd("1740.00"),
                SkuStatus.ACTIVE
        ));
        Sku power = skuRepository.save(new Sku(
                "CSOT-PWR-24V",
                "PWR-24V-10A",
                "24V工业电源",
                "24V工业电源",
                "NES-240-24",
                "MeanWell",
                "个",
                "方君玉",
                8,
                bd("1904.00"),
                SkuStatus.ACTIVE
        ));
        Sku label = skuRepository.save(new Sku(
                "FX-LABEL-8050",
                "LBL-80-50",
                "耐高温标签纸",
                "耐高温标签纸",
                "80*50mm",
                "华誉",
                "卷",
                "王伟昭",
                20,
                bd("960.00"),
                SkuStatus.ACTIVE
        ));
        Sku sensor = skuRepository.save(new Sku(
                "BYD-SENSOR-01",
                "SNS-OMRON-E3Z",
                "光电传感器",
                "光电传感器",
                "E3Z-D61",
                "OMRON",
                "个",
                "刘海峰",
                3,
                bd("894.00"),
                SkuStatus.ACTIVE
        ));
        Sku relay = createSku("RELAY-OMRON-G2R", "CSOT-RELAY-G2R", "Omron relay", "Omron relay", "G2R-1-SN", "OMRON", "PCS", "王伟昭", 15, "640.00");
        Sku breaker = createSku("BRK-SCH-C16", "CSOT-BREAKER-C16", "Mini circuit breaker", "Mini circuit breaker", "IC65N C16", "Schneider", "PCS", "方君玉", 10, "816.00");
        Sku cable = createSku("CBL-USB-3M", "CSOT-CABLE-USB3", "USB industrial cable", "USB industrial cable", "USB-3M", "JY", "PCS", "王伟昭", 25, "784.00");
        Sku terminal = createSku("TERM-PHOENIX-2P", "FX-TERM-2P", "Terminal block", "Terminal block", "UK2.5B", "Phoenix", "PCS", "王伟昭", 30, "750.00");
        Sku bearing = createSku("BRG-NSK-6203", "FX-BEARING-6203", "Deep groove bearing", "Deep groove bearing", "6203ZZ", "NSK", "PCS", "王伟昭", 18, "5280.00");
        Sku tapeFoam = createSku("TAPE-FOAM-20", "FX-FOAM-TAPE20", "Foam tape", "Foam tape", "20mm*10m", "3M", "ROLL", "方君玉", 6, "975.00");
        Sku servo = createSku("SRV-PANA-400W", "BYD-SERVO-400W", "Servo motor", "Servo motor", "MSMF042L1U2M", "Panasonic", "PCS", "刘海峰", 2, "10240.00");
        Sku switcher = createSku("SW-METAL-22", "BYD-SWITCH-22", "Metal push button", "Metal push button", "LAS1-22", "JY", "PCS", "刘海峰", 40, "1280.00");

        LocalDate today = LocalDate.now();
        createOrderLine(csot, weiqi, tape, demoOrderDate(0), "JY", "PO-DEMO-001", "10", "王伟昭", OrderLineStatus.ORDERED, bd("10"), bd("145.00"), bd("120.00"), "客户刚确认，已向供应商下单");
        createOrderLine(csot, sanm, power, demoOrderDate(1), "JY", "PO-DEMO-002", "20", "方君玉", OrderLineStatus.ORDERED, bd("6"), bd("238.00"), bd("168.00"), "已向供应商下单");
        createOrderLine(csot, weiqi, tape, demoOrderDate(2), "JY", "PO-DEMO-003", "10", "王伟昭", OrderLineStatus.ARRIVED, bd("8"), bd("145.00"), bd("120.00"), "仓库已收货");
        createOrderLine(foxconn, huayu, label, demoOrderDate(3), "JY", "PO-DEMO-004", "01", "王伟昭", OrderLineStatus.SHIPPED, bd("50"), bd("48.00"), bd("32.00"), "已发货给客户");
        OrderLine shipped = createOrderLine(csot, sanm, power, demoOrderDate(4), "JY", "PO-DEMO-005", "30", "方君玉", OrderLineStatus.SHIPPED, bd("3"), bd("238.00"), bd("168.00"), "已发货，待结算提成");
        shipped.updateInvoice(demoOrderDate(1), shipped.getSalesAmount());
        createOrderLine(byd, sanm, sensor, demoOrderDate(5), "LM", "PO-DEMO-006", "01", "刘海峰", OrderLineStatus.ORDERED, bd("4"), bd("298.00"), bd("210.00"), "LM 销售组数据，销售员张三不可见");
        createOrderLine(csot, sanm, relay, demoOrderDate(6), "JY", "PO-DEMO-007", "10", "王伟昭", OrderLineStatus.SHIPPED, bd("20"), bd("32.00"), bd("18.00"), "已发货完成");
        createOrderLine(csot, sanm, breaker, demoOrderDate(7), "JY", "PO-DEMO-008", "20", "方君玉", OrderLineStatus.ARRIVED, bd("12"), bd("68.00"), bd("42.00"), "仓库待发货");
        createOrderLine(csot, weiqi, cable, demoOrderDate(8), "JY", "PO-DEMO-009", "10", "王伟昭", OrderLineStatus.ORDERED, bd("30"), bd("28.00"), bd("16.00"), "供应商预计明天到货");
        createOrderLine(foxconn, sanm, terminal, demoOrderDate(9), "JY", "PO-DEMO-010", "01", "王伟昭", OrderLineStatus.ARRIVED, bd("100"), bd("7.50"), bd("4.20"), "仓库已收货");
        createOrderLine(foxconn, sanm, bearing, demoOrderDate(10), "JY", "PO-DEMO-011", "02", "王伟昭", OrderLineStatus.ORDERED, bd("36"), bd("22.00"), bd("12.00"), "新订单已订货");
        OrderLine shipped2 = createOrderLine(foxconn, huayu, tapeFoam, demoOrderDate(11), "JY", "PO-DEMO-012", "03", "方君玉", OrderLineStatus.SHIPPED, bd("25"), bd("39.00"), bd("24.00"), "已发货演示记录");
        shipped2.updateInvoice(demoOrderDate(2), shipped2.getSalesAmount());
        createOrderLine(byd, sanm, servo, demoOrderDate(12), "LM", "PO-DEMO-013", "01", "刘海峰", OrderLineStatus.ORDERED, bd("2"), bd("1280.00"), bd("880.00"), "LM 大额备件");
        createOrderLine(byd, weiqi, switcher, demoOrderDate(13), "LM", "PO-DEMO-014", "02", "刘海峰", OrderLineStatus.SHIPPED, bd("80"), bd("16.00"), bd("9.50"), "已发货待客户签收");

        seedSkuCommissionRates(tape, bd("0.1000"), bd("0.0200"), null, null, null);
        seedSkuCommissionRates(power, bd("0.0800"), bd("0.0150"), null, null, null);
        seedSkuCommissionRates(label, bd("0.0600"), bd("0.0100"), null, null, null);
        seedSkuCommissionRates(sensor, bd("0.0700"), bd("0.0120"), null, null, null);
        seedSkuCommissionRates(relay, bd("0.0500"), bd("0.0100"), null, null, null);
        seedSkuCommissionRates(breaker, bd("0.0550"), bd("0.0100"), null, null, null);
        seedSkuCommissionRates(cable, bd("0.0450"), bd("0.0080"), null, null, null);
        seedSkuCommissionRates(terminal, bd("0.0400"), bd("0.0080"), null, null, null);
        seedSkuCommissionRates(bearing, bd("0.0500"), bd("0.0100"), null, null, null);
        seedSkuCommissionRates(tapeFoam, bd("0.0500"), bd("0.0100"), null, null, null);
        seedSkuCommissionRates(servo, bd("0.0600"), bd("0.0120"), null, null, null);
        seedSkuCommissionRates(switcher, bd("0.0450"), bd("0.0080"), null, null, null);
    }

    private Sku createSku(
            String productId,
            String customerPartNo,
            String customerDescription,
            String productName,
            String model,
            String brand,
            String unit,
            String commissionPersonnel,
            int salesCount,
            String salesUntaxedTotal
    ) {
        return skuRepository.save(new Sku(
                customerPartNo,
                productId,
                customerDescription,
                productName,
                model,
                brand,
                unit,
                commissionPersonnel,
                salesCount,
                bd(salesUntaxedTotal),
                SkuStatus.ACTIVE
        ));
    }

    private OrderLine createOrderLine(
            Customer customer,
            Supplier supplier,
            Sku sku,
            LocalDate orderDate,
            String salesGroup,
            String poNo1,
            String poNo2,
            String assignee,
            OrderLineStatus status,
            BigDecimal quantity,
            BigDecimal salesPrice,
            BigDecimal costPrice,
            String remarks
    ) {
        PricingService.AmountResult amounts = pricingService.calculate(quantity, salesPrice, costPrice);
        OrderGroup group = orderGroupRepository.save(new OrderGroup(
                customer.getId(),
                orderDate,
                assignee,
                salesGroup,
                0,
                BigDecimal.ZERO,
                "无"
        ));
        OrderLine line = orderLineRepository.save(new OrderLine(
                group.getId(),
                customer.getId(),
                orderDate,
                poNo1,
                poNo2,
                null,
                sku.getCustomerPartNo(),
                sku.getProductId(),
                sku.getProductName(),
                sku.getModel(),
                sku.getBrand(),
                quantity,
                sku.getUnit(),
                salesPrice,
                costPrice,
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                assignee,
                status,
                supplier.getId(),
                sku.getId(),
                remarks,
                PricingService.DEFAULT_TAX_RATE,
                SettlementStatus.UNSETTLED,
                salesGroup
        ));
        refreshGroup(group.getId());
        return line;
    }

    private LocalDate demoOrderDate(int daysBefore) {
        YearMonth month = YearMonth.now();
        LocalDate today = LocalDate.now();
        int day = today.getDayOfMonth() - daysBefore;
        if (day < 1) {
            day = 1;
        }
        return month.atDay(Math.min(day, month.lengthOfMonth()));
    }

    private void refreshGroup(Long groupId) {
        List<OrderLine> lines = orderLineRepository.findByOrderGroupId(groupId);
        OrderGroup group = orderGroupRepository.findById(groupId).orElseThrow();
        group.updateSummary(
                lines.size(),
                OrderGroupSummaryHelper.totalSalesAmount(lines),
                OrderGroupSummaryHelper.summarize(lines)
        );
    }

    private void seedSkuCommissionRates(
            Sku sku,
            BigDecimal rateA,
            BigDecimal rateB,
            BigDecimal rateC,
            BigDecimal rateD,
            BigDecimal rateE
    ) {
        saveSeedRate(sku.getId(), 1, com.jieyue.ordercommission.sku.SkuCommissionFields.LABEL_A, rateA);
        saveSeedRate(sku.getId(), 2, com.jieyue.ordercommission.sku.SkuCommissionFields.LABEL_B, rateB);
        saveSeedRate(sku.getId(), 3, com.jieyue.ordercommission.sku.SkuCommissionFields.LABEL_C, rateC);
        saveSeedRate(sku.getId(), 4, com.jieyue.ordercommission.sku.SkuCommissionFields.LABEL_D, rateD);
        saveSeedRate(sku.getId(), 5, com.jieyue.ordercommission.sku.SkuCommissionFields.LABEL_E, rateE);
    }

    private void saveSeedRate(Long skuId, int sortOrder, String label, BigDecimal rate) {
        if (rate != null) {
            skuCommissionRateRepository.save(new SkuCommissionRate(skuId, label, rate, sortOrder));
        }
    }

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
