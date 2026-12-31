package com.qingning.mall.order.service;

import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.order.client.ProductClient;
import com.qingning.mall.order.client.ProductSnapshot;
import com.qingning.mall.order.model.Address;
import com.qingning.mall.order.model.CreateOrderRequest;
import com.qingning.mall.order.model.OrderItem;
import com.qingning.mall.order.model.OrderRow;
import com.qingning.mall.order.model.OrderStatus;
import com.qingning.mall.order.model.StockChangeRequest;
import com.qingning.mall.order.repository.AddressRepository;
import com.qingning.mall.order.repository.CartRepository;
import com.qingning.mall.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private AddressRepository addressRepository;
    @Mock
    private ProductClient productClient;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, cartRepository, addressRepository, productClient,
                new BigDecimal("99"), new BigDecimal("8"));
    }

    @Test
    void createOrderChargesFreightBelowThreshold() {
        stubAddress();
        when(productClient.getProduct(7L)).thenReturn(snapshot(7L, "法式碎花连衣裙", "50.00", 10));
        when(orderRepository.findByIdAndUser(anyString(), eq("alice"))).thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_PAYMENT, "50.00", "8.00", "58.00")));
        when(orderRepository.findItems(anyString())).thenReturn(List.of());

        orderService.createOrder("alice", new CreateOrderRequest(null,
                List.of(new CreateOrderRequest.OrderItemRequest(7L, 70L, 1)), 1L, null));

        ArgumentCaptor<BigDecimal> payCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(orderRepository).insertOrder(anyString(), eq("alice"), eq(OrderStatus.PENDING_PAYMENT),
                any(), any(), payCaptor.capture(), anyString(), anyString(), anyString(), any());
        assertThat(payCaptor.getValue()).isEqualByComparingTo("58.00");
        verify(productClient).decreaseStock(7L, new StockChangeRequest(70L, 1));
    }

    @Test
    void createOrderShipsFreeAtThreshold() {
        stubAddress();
        when(productClient.getProduct(7L)).thenReturn(snapshot(7L, "法式碎花连衣裙", "99.00", 10));
        when(orderRepository.findByIdAndUser(anyString(), eq("alice"))).thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_PAYMENT, "99.00", "0.00", "99.00")));
        when(orderRepository.findItems(anyString())).thenReturn(List.of());

        orderService.createOrder("alice", new CreateOrderRequest(null,
                List.of(new CreateOrderRequest.OrderItemRequest(7L, 70L, 1)), 1L, null));

        ArgumentCaptor<BigDecimal> payCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(orderRepository).insertOrder(anyString(), eq("alice"), eq(OrderStatus.PENDING_PAYMENT),
                any(), any(), payCaptor.capture(), anyString(), anyString(), anyString(), any());
        assertThat(payCaptor.getValue()).isEqualByComparingTo("99.00");
    }

    @Test
    void createOrderCompensatesReservedStockWhenLaterLineFails() {
        stubAddress();
        when(productClient.getProduct(7L)).thenReturn(snapshot(7L, "法式碎花连衣裙", "50.00", 10));
        when(productClient.getProduct(8L)).thenReturn(snapshot(8L, "纯棉白T恤", "30.00", 10));
        org.mockito.Mockito.lenient().doThrow(new BusinessException(org.springframework.http.HttpStatus.CONFLICT, "商品库存不足或规格已下架"))
                .when(productClient).decreaseStock(8L, new StockChangeRequest(80L, 1));

        assertThatThrownBy(() -> orderService.createOrder("alice", new CreateOrderRequest(null, List.of(
                new CreateOrderRequest.OrderItemRequest(7L, 70L, 2),
                new CreateOrderRequest.OrderItemRequest(8L, 80L, 1)), 1L, null)))
                .isInstanceOf(BusinessException.class);

        verify(productClient).increaseStock(7L, new StockChangeRequest(70L, 2));
        verify(orderRepository, never()).insertOrder(anyString(), anyString(), any(), any(), any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void createOrderRejectsQuantityAboveStock() {
        stubAddress();
        when(productClient.getProduct(7L)).thenReturn(snapshot(7L, "法式碎花连衣裙", "50.00", 1));

        assertThatThrownBy(() -> orderService.createOrder("alice", new CreateOrderRequest(null,
                List.of(new CreateOrderRequest.OrderItemRequest(7L, 70L, 2)), 1L, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("库存不足");
        verify(productClient, never()).decreaseStock(anyLong(), any());
    }

    @Test
    void payMovesPendingPaymentOrderToPendingShipment() {
        when(orderRepository.findByIdAndUser("QN1", "alice"))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_PAYMENT, "99.00", "0.00", "99.00")))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_SHIPMENT, "99.00", "0.00", "99.00")));
        when(orderRepository.markPaid("alice", "QN1")).thenReturn(1);
        when(orderRepository.findItems("QN1")).thenReturn(List.of());

        var detail = orderService.pay("alice", "QN1");

        assertThat(detail.status()).isEqualTo(OrderStatus.PENDING_SHIPMENT);
    }

    @Test
    void payRejectsAlreadyPaidOrder() {
        when(orderRepository.findByIdAndUser("QN1", "alice"))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_SHIPMENT, "99.00", "0.00", "99.00")));

        assertThatThrownBy(() -> orderService.pay("alice", "QN1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("当前订单状态不可支付");
        verify(orderRepository, never()).markPaid(anyString(), anyString());
    }

    @Test
    void cancelRestoresStockOfPendingOrder() {
        when(orderRepository.findByIdAndUser("QN1", "alice"))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_PAYMENT, "50.00", "8.00", "58.00")))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.CANCELED, "50.00", "8.00", "58.00")));
        when(orderRepository.markCanceled("alice", "QN1")).thenReturn(1);
        when(orderRepository.findItems("QN1")).thenReturn(List.of(new OrderItem(1L, 7L, 70L, "法式碎花连衣裙",
                "颜色: 碎花", "/p7-1.svg", new BigDecimal("50.00"), 2, new BigDecimal("100.00"))));

        var detail = orderService.cancel("alice", "QN1");

        assertThat(detail.status()).isEqualTo(OrderStatus.CANCELED);
        verify(productClient).increaseStock(7L, new StockChangeRequest(70L, 2));
    }

    @Test
    void cancelRejectsPaidOrder() {
        when(orderRepository.findByIdAndUser("QN1", "alice"))
                .thenReturn(Optional.of(orderRow("QN1", OrderStatus.PENDING_SHIPMENT, "99.00", "0.00", "99.00")));

        assertThatThrownBy(() -> orderService.cancel("alice", "QN1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("当前订单状态不可取消");
        verify(orderRepository, never()).markCanceled(anyString(), anyString());
    }

    private void stubAddress() {
        when(addressRepository.findByIdAndUser(1L, "alice")).thenReturn(Optional.of(
                new Address(1L, "张三", "13800138000", "浙江省", "杭州市", "西湖区", "文三路 1 号", "家", true)));
    }

    private static ProductSnapshot snapshot(long id, String title, String price, int stock) {
        return new ProductSnapshot(id, title, new BigDecimal(price), stock, List.of("/p" + id + "-1.svg"),
                List.of(new ProductSnapshot.SkuSnapshot(id * 10, id, "颜色", "默认", new BigDecimal(price), stock, "/p" + id + "-1.svg")));
    }

    private static OrderRow orderRow(String id, OrderStatus status, String total, String freight, String pay) {
        return new OrderRow(id, "alice", status, new BigDecimal(total), new BigDecimal(freight), new BigDecimal(pay),
                "张三", "13800138000", "浙江省杭州市西湖区文三路 1 号", "", "2026-01-01 10:00:00", null, null, null, null);
    }
}
