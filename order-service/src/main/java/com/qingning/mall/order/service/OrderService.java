package com.qingning.mall.order.service;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.order.client.ProductClient;
import com.qingning.mall.order.client.ProductSnapshot;
import com.qingning.mall.order.model.Address;
import com.qingning.mall.order.model.CreateOrderRequest;
import com.qingning.mall.order.model.OrderCounts;
import com.qingning.mall.order.model.OrderDetail;
import com.qingning.mall.order.model.OrderItem;
import com.qingning.mall.order.model.OrderRow;
import com.qingning.mall.order.model.OrderStatus;
import com.qingning.mall.order.model.OrderSummary;
import com.qingning.mall.order.model.StockChangeRequest;
import com.qingning.mall.order.repository.AddressRepository;
import com.qingning.mall.order.repository.CartRepository;
import com.qingning.mall.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final DateTimeFormatter ORDER_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final int MAX_QUANTITY = 999;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final ProductClient productClient;
    private final BigDecimal freeShippingThreshold;
    private final BigDecimal freightFee;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
                        AddressRepository addressRepository, ProductClient productClient,
                        @Value("${mall.order.free-shipping-threshold:99}") BigDecimal freeShippingThreshold,
                        @Value("${mall.order.freight:8}") BigDecimal freightFee) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
        this.productClient = productClient;
        this.freeShippingThreshold = freeShippingThreshold;
        this.freightFee = freightFee;
    }

    /**
     * 先逐条预占库存（失败则补偿已预占的行），再落订单并清理已结算的购物车项；
     * 任一步骤异常都会回补远端库存，保证不出现"扣了库存没有订单"。
     */
    @Transactional
    public OrderDetail createOrder(String userId, CreateOrderRequest request) {
        Address address = addressRepository.findByIdAndUser(request.addressId(), userId)
                .orElseThrow(() -> BusinessException.notFound("收货地址不存在"));
        List<OrderLine> lines = resolveLines(userId, request);
        BigDecimal totalAmount = lines.stream().map(OrderLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal freight = totalAmount.compareTo(freeShippingThreshold) >= 0 ? BigDecimal.ZERO : freightFee;
        BigDecimal payAmount = totalAmount.add(freight);

        List<OrderLine> reserved = new ArrayList<>();
        try {
            for (OrderLine line : lines) {
                productClient.decreaseStock(line.productId(), new StockChangeRequest(line.skuId(), line.quantity()));
                reserved.add(line);
            }
            String orderId = nextOrderId();
            orderRepository.insertOrder(orderId, userId, OrderStatus.PENDING_PAYMENT, totalAmount, freight, payAmount,
                    address.receiver(), address.phone(), address.fullAddress(), request.remark());
            for (OrderLine line : lines) {
                orderRepository.insertItem(orderId, line.productId(), line.skuId(), line.title(), line.spec(),
                        line.image(), line.price(), line.quantity(), line.subtotal());
            }
            if (request.cartItemIds() != null && !request.cartItemIds().isEmpty()) {
                cartRepository.deleteByIds(userId, request.cartItemIds());
            }
            return getOrder(userId, orderId);
        } catch (RuntimeException ex) {
            releaseStock(reserved);
            throw ex;
        }
    }

    public PageResult<OrderSummary> listOrders(String userId, String status, int page, int size) {
        OrderStatus filter = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
                ? null
                : OrderStatus.parse(status);
        int safePage = Math.max(page, 1);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        long total = orderRepository.countByUser(userId, filter);
        List<OrderRow> rows = orderRepository.findByUser(userId, filter, safeSize, (safePage - 1) * safeSize);
        Map<String, List<OrderItem>> itemsByOrder = orderRepository.findItemsByOrderIds(rows.stream().map(OrderRow::id).toList());
        List<OrderSummary> summaries = rows.stream()
                .map(row -> toSummary(row, itemsByOrder.getOrDefault(row.id(), List.of())))
                .toList();
        return PageResult.of(summaries, total, safePage, safeSize);
    }

    public OrderDetail getOrder(String userId, String orderId) {
        OrderRow row = orderRepository.findByIdAndUser(orderId, userId)
                .orElseThrow(() -> BusinessException.notFound("订单不存在"));
        List<OrderItem> items = orderRepository.findItems(orderId);
        return new OrderDetail(row.id(), row.status(), row.status().label(), row.totalAmount(), row.freight(),
                row.payAmount(), row.receiver(), row.phone(), row.address(), row.remark(), row.createdAt(),
                row.paidAt(), row.shippedAt(), row.finishedAt(), row.canceledAt(), items);
    }

    public OrderCounts getCounts(String userId) {
        Map<OrderStatus, Long> counts = orderRepository.countGroupedByStatus(userId);
        long all = counts.values().stream().mapToLong(Long::longValue).sum();
        return new OrderCounts(
                counts.getOrDefault(OrderStatus.PENDING_PAYMENT, 0L),
                counts.getOrDefault(OrderStatus.PENDING_SHIPMENT, 0L),
                counts.getOrDefault(OrderStatus.PENDING_RECEIPT, 0L),
                counts.getOrDefault(OrderStatus.COMPLETED, 0L),
                counts.getOrDefault(OrderStatus.CANCELED, 0L),
                all);
    }

    /**
     * 演示项目没有真实支付渠道，模拟支付成功即进入待发货。
     */
    @Transactional
    public OrderDetail pay(String userId, String orderId) {
        OrderRow order = requireOrder(userId, orderId);
        requireStatus(order, OrderStatus.PENDING_PAYMENT, "当前订单状态不可支付");
        ensureUpdated(orderRepository.markPaid(userId, orderId));
        return getOrder(userId, orderId);
    }

    @Transactional
    public OrderDetail ship(String userId, String orderId) {
        OrderRow order = requireOrder(userId, orderId);
        requireStatus(order, OrderStatus.PENDING_SHIPMENT, "当前订单状态不可发货");
        ensureUpdated(orderRepository.markShipped(userId, orderId));
        return getOrder(userId, orderId);
    }

    @Transactional
    public OrderDetail confirmReceipt(String userId, String orderId) {
        OrderRow order = requireOrder(userId, orderId);
        requireStatus(order, OrderStatus.PENDING_RECEIPT, "当前订单状态不可确认收货");
        ensureUpdated(orderRepository.markFinished(userId, orderId));
        return getOrder(userId, orderId);
    }

    @Transactional
    public OrderDetail cancel(String userId, String orderId) {
        OrderRow order = requireOrder(userId, orderId);
        requireStatus(order, OrderStatus.PENDING_PAYMENT, "当前订单状态不可取消");
        ensureUpdated(orderRepository.markCanceled(userId, orderId));
        for (OrderItem item : orderRepository.findItems(orderId)) {
            try {
                productClient.increaseStock(item.productId(), new StockChangeRequest(item.skuId(), item.quantity()));
            } catch (RuntimeException ex) {
                log.warn("Failed to restore stock for canceled order {} sku {}", orderId, item.skuId(), ex);
            }
        }
        return getOrder(userId, orderId);
    }

    private OrderRow requireOrder(String userId, String orderId) {
        return orderRepository.findByIdAndUser(orderId, userId)
                .orElseThrow(() -> BusinessException.notFound("订单不存在"));
    }

    private static void requireStatus(OrderRow order, OrderStatus expected, String message) {
        if (order.status() != expected) {
            throw BusinessException.conflict(message);
        }
    }

    private static void ensureUpdated(int updated) {
        if (updated == 0) {
            throw BusinessException.conflict("订单状态已变化，请刷新后重试");
        }
    }

    private List<OrderLine> resolveLines(String userId, CreateOrderRequest request) {
        boolean fromCart = request.cartItemIds() != null && !request.cartItemIds().isEmpty();
        boolean direct = request.items() != null && !request.items().isEmpty();
        if (!fromCart && !direct) {
            throw BusinessException.badRequest("请选择要结算的商品");
        }
        if (fromCart) {
            return fromCartItems(userId, request.cartItemIds());
        }
        return fromDirectItems(request.items());
    }

    private List<OrderLine> fromCartItems(String userId, List<Long> cartItemIds) {
        List<Long> ids = cartItemIds.stream().distinct().toList();
        List<com.qingning.mall.order.model.CartItem> cartItems = cartRepository.findByUserAndIds(userId, ids);
        if (cartItems.size() != ids.size()) {
            throw BusinessException.badRequest("部分购物车商品已失效，请刷新后重试");
        }
        Map<Long, ProductSnapshot> snapshots = new HashMap<>();
        List<OrderLine> lines = new ArrayList<>();
        for (com.qingning.mall.order.model.CartItem cartItem : cartItems) {
            ProductSnapshot product = snapshotOf(snapshots, cartItem.productId());
            ProductSnapshot.SkuSnapshot sku = existingSku(product, cartItem.skuId());
            lines.add(toLine(product, sku, cartItem.quantity()));
        }
        return lines;
    }

    private List<OrderLine> fromDirectItems(List<CreateOrderRequest.OrderItemRequest> items) {
        Map<Long, CreateOrderRequest.OrderItemRequest> merged = mergeDirectItems(items);
        Map<Long, ProductSnapshot> snapshots = new HashMap<>();
        List<OrderLine> lines = new ArrayList<>();
        for (CreateOrderRequest.OrderItemRequest item : merged.values()) {
            ProductSnapshot product = snapshotOf(snapshots, item.productId());
            ProductSnapshot.SkuSnapshot sku = existingSku(product, item.skuId());
            lines.add(toLine(product, sku, item.quantity()));
        }
        return lines;
    }

    /**
     * 立即购买时同一规格可能出现多次，合并数量后统一校验库存。
     */
    private static Map<Long, CreateOrderRequest.OrderItemRequest> mergeDirectItems(List<CreateOrderRequest.OrderItemRequest> items) {
        Map<Long, CreateOrderRequest.OrderItemRequest> merged = new LinkedHashMap<>();
        for (CreateOrderRequest.OrderItemRequest item : items) {
            merged.merge(item.skuId(), item, (existing, added) -> {
                int quantity = existing.quantity() + added.quantity();
                if (quantity > MAX_QUANTITY) {
                    throw BusinessException.badRequest("同一规格最多购买 " + MAX_QUANTITY + " 件");
                }
                return new CreateOrderRequest.OrderItemRequest(existing.productId(), existing.skuId(), quantity);
            });
        }
        return merged;
    }

    private ProductSnapshot snapshotOf(Map<Long, ProductSnapshot> snapshots, long productId) {
        ProductSnapshot cached = snapshots.get(productId);
        if (cached != null) {
            return cached;
        }
        ProductSnapshot loaded = productClient.getProduct(productId);
        snapshots.put(productId, loaded);
        return loaded;
    }

    private static ProductSnapshot.SkuSnapshot existingSku(ProductSnapshot product, long skuId) {
        List<ProductSnapshot.SkuSnapshot> skus = product.skus() == null ? List.of() : product.skus();
        return skus.stream()
                .filter(sku -> sku.id() == skuId && sku.productId() == product.id())
                .findFirst()
                .orElseThrow(() -> BusinessException.conflict("部分商品规格已下架，请刷新后重试"));
    }

    private static OrderLine toLine(ProductSnapshot product, ProductSnapshot.SkuSnapshot sku, int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw BusinessException.badRequest("同一规格最多购买 " + MAX_QUANTITY + " 件");
        }
        if (quantity > sku.stock()) {
            String suffix = sku.stock() <= 0 ? "已售罄" : "库存不足，当前仅剩 " + sku.stock() + " 件";
            throw BusinessException.conflict("「" + product.title() + "」" + suffix);
        }
        BigDecimal price = sku.price();
        return new OrderLine(product.id(), sku.id(), product.title(), ProductSnapshotSupport.specOf(sku),
                ProductSnapshotSupport.imageOf(sku, product), price, quantity,
                price.multiply(BigDecimal.valueOf(quantity)));
    }

    private void releaseStock(List<OrderLine> reserved) {
        for (OrderLine line : reserved) {
            try {
                productClient.increaseStock(line.productId(), new StockChangeRequest(line.skuId(), line.quantity()));
            } catch (RuntimeException ex) {
                log.warn("Failed to compensate stock for product {} sku {} qty {}",
                        line.productId(), line.skuId(), line.quantity(), ex);
            }
        }
    }

    private static OrderSummary toSummary(OrderRow row, List<OrderItem> items) {
        int itemCount = items.stream().mapToInt(OrderItem::quantity).sum();
        OrderItem first = items.isEmpty() ? null : items.getFirst();
        return new OrderSummary(row.id(), row.status(), row.status().label(), row.payAmount(), itemCount,
                first == null ? "" : first.title(), first == null ? "" : first.image(), row.createdAt());
    }

    private static String nextOrderId() {
        return "QN" + ORDER_TIME_FORMAT.format(LocalDateTime.now()) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private record OrderLine(long productId, long skuId, String title, String spec, String image,
                             BigDecimal price, int quantity, BigDecimal subtotal) {
    }
}
