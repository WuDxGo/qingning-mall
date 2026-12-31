package com.qingning.mall.order.service;

import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.order.client.ProductClient;
import com.qingning.mall.order.client.ProductSnapshot;
import com.qingning.mall.order.model.AddCartRequest;
import com.qingning.mall.order.model.CartItem;
import com.qingning.mall.order.model.CartView;
import com.qingning.mall.order.model.SelectAllRequest;
import com.qingning.mall.order.model.UpdateCartRequest;
import com.qingning.mall.order.repository.CartRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class CartService {

    private static final int MAX_QUANTITY = 999;

    private final CartRepository cartRepository;
    private final ProductClient productClient;

    public CartService(CartRepository cartRepository, ProductClient productClient) {
        this.cartRepository = cartRepository;
        this.productClient = productClient;
    }

    public CartView getCart(String userId) {
        List<CartItem> items = cartRepository.findByUser(userId);
        int totalQuantity = items.stream().mapToInt(CartItem::quantity).sum();
        BigDecimal selectedAmount = items.stream()
                .filter(CartItem::selected)
                .map(CartItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean allSelected = !items.isEmpty() && items.stream().allMatch(CartItem::selected);
        return new CartView(items, totalQuantity, selectedAmount, allSelected);
    }

    /**
     * 加购时以商品服务的最新价格、规格和库存为准；同一规格已存在则累加数量。
     */
    public CartView addItem(String userId, AddCartRequest request) {
        ProductSnapshot product = productClient.getProduct(request.productId());
        ProductSnapshot.SkuSnapshot sku = ProductSnapshotSupport.requireSku(product, request.skuId());
        Optional<CartItem> existing = cartRepository.findByUserAndSku(userId, sku.id());

        if (existing.isPresent()) {
            CartItem item = existing.get();
            int newQuantity = item.quantity() + request.quantity();
            ensurePurchasable(newQuantity, sku.stock());
            cartRepository.refreshSnapshot(item.id(), userId, product.title(), ProductSnapshotSupport.specOf(sku),
                    ProductSnapshotSupport.imageOf(sku, product), sku.price(), newQuantity);
        } else {
            ensurePurchasable(request.quantity(), sku.stock());
            cartRepository.insert(userId, product.id(), sku.id(), product.title(), ProductSnapshotSupport.specOf(sku),
                    ProductSnapshotSupport.imageOf(sku, product), sku.price(), request.quantity(), true);
        }
        return getCart(userId);
    }

    public CartView updateItem(String userId, long itemId, UpdateCartRequest request) {
        CartItem item = requireItem(userId, itemId);
        int quantity = request.quantity() == null ? item.quantity() : request.quantity();
        boolean selected = request.selected() == null ? item.selected() : request.selected();
        if (request.quantity() != null) {
            ProductSnapshot product = productClient.getProduct(item.productId());
            ProductSnapshot.SkuSnapshot sku = requireExistingSku(product, item.skuId());
            ensurePurchasable(quantity, sku.stock());
        }
        cartRepository.updateItem(itemId, userId, quantity, selected);
        return getCart(userId);
    }

    public CartView removeItem(String userId, long itemId) {
        requireItem(userId, itemId);
        cartRepository.delete(itemId, userId);
        return getCart(userId);
    }

    public CartView selectAll(String userId, SelectAllRequest request) {
        cartRepository.updateAllSelected(userId, request.selected());
        return getCart(userId);
    }

    public CartView removeSelected(String userId) {
        cartRepository.deleteSelected(userId);
        return getCart(userId);
    }

    private CartItem requireItem(String userId, long itemId) {
        return cartRepository.findByIdAndUser(itemId, userId)
                .orElseThrow(() -> BusinessException.notFound("购物车商品不存在"));
    }

    private static ProductSnapshot.SkuSnapshot requireExistingSku(ProductSnapshot product, long skuId) {
        List<ProductSnapshot.SkuSnapshot> skus = product.skus() == null ? List.of() : product.skus();
        return skus.stream()
                .filter(sku -> sku.id() == skuId && sku.productId() == product.id())
                .findFirst()
                .orElseThrow(() -> BusinessException.conflict("该商品规格已下架"));
    }

    private static void ensurePurchasable(int quantity, int stock) {
        if (quantity > MAX_QUANTITY) {
            throw BusinessException.badRequest("同一规格最多购买 " + MAX_QUANTITY + " 件");
        }
        if (quantity > stock) {
            throw BusinessException.conflict(stock <= 0 ? "该规格已售罄" : "库存不足，当前仅剩 " + stock + " 件");
        }
    }
}
