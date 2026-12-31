package com.qingning.mall.product.service;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.product.model.Category;
import com.qingning.mall.product.model.HomeView;
import com.qingning.mall.product.model.ProductRow;
import com.qingning.mall.product.model.ProductSearchQuery;
import com.qingning.mall.product.model.ProductSummary;
import com.qingning.mall.product.model.StockChangeRequest;
import com.qingning.mall.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
    }

    @Test
    void homeAggregatesBannersCategoriesAndProducts() {
        when(productRepository.findBanners()).thenReturn(List.of());
        when(productRepository.findCategories()).thenReturn(List.of());
        when(productRepository.findHotKeywords()).thenReturn(List.of());
        when(productRepository.findFeatured(anyInt())).thenReturn(List.of());
        when(productRepository.findHotSales(anyInt())).thenReturn(List.of());

        HomeView home = productService.getHome();

        assertThat(home.featured()).isEmpty();
        verify(productRepository).findFeatured(20);
        verify(productRepository).findHotSales(6);
    }

    @Test
    void searchNormalizesBlankKeywordAndUnknownSort() {
        when(productRepository.search(any(), anyList())).thenReturn(PageResult.of(List.of(), 0, 1, 20));

        productService.search(new ProductSearchQuery("   ", null, "drop table", null, null, 0, 500));

        ArgumentCaptor<ProductSearchQuery> captor = ArgumentCaptor.forClass(ProductSearchQuery.class);
        verify(productRepository).search(captor.capture(), anyList());
        assertThat(captor.getValue().keyword()).isNull();
        assertThat(captor.getValue().sort()).isEqualTo("default");
        assertThat(captor.getValue().page()).isEqualTo(1);
        assertThat(captor.getValue().size()).isEqualTo(50);
    }

    @Test
    void searchExpandsParentCategoryToChildren() {
        when(productRepository.findCategories()).thenReturn(List.of(
                new Category(1, 0, "女装", "", 1),
                new Category(11, 1, "连衣裙", "", 1),
                new Category(12, 1, "T恤", "", 2)));
        when(productRepository.search(any(), anyList())).thenReturn(PageResult.of(List.of(), 0, 1, 20));

        productService.search(new ProductSearchQuery(null, 1L, "sales", null, null, 1, 20));

        verify(productRepository).search(any(), eq(List.of(11L, 12L)));
    }

    @Test
    void searchReturnsEmptyPageForUnknownCategory() {
        when(productRepository.findCategories()).thenReturn(List.of(new Category(1, 0, "女装", "", 1)));

        PageResult<ProductSummary> result = productService.search(
                new ProductSearchQuery(null, 999L, null, null, null, 1, 20));

        assertThat(result.items()).isEmpty();
        verify(productRepository, never()).search(any(), anyList());
    }

    @Test
    void searchRejectsInvertedPriceRange() {
        assertThatThrownBy(() -> productService.search(
                new ProductSearchQuery(null, null, null, new BigDecimal("100"), new BigDecimal("10"), 1, 20)))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void detailMapsRowAndParsesAttributes() {
        when(productRepository.findProduct(7L)).thenReturn(Optional.of(new ProductRow(
                7L, 11L, "法式碎花连衣裙", "夏季新款", new BigDecimal("199"), new BigDecimal("299"),
                1200, 30, "/p7-1.svg", "/p7-1.svg,/p7-2.svg", "包邮,新品", "星芒旗舰店", "杭州",
                "品牌:星芒|材质:雪纺", "/d1.svg,/d2.svg", "详情文本", "7天无理由,运费险")));
        when(productRepository.findCategories()).thenReturn(List.of(new Category(11, 1, "连衣裙", "", 1)));
        when(productRepository.findSkus(7L)).thenReturn(List.of());
        when(productRepository.findReviews(7L)).thenReturn(List.of());
        when(productRepository.findRecommendations(11L, 7L, 6)).thenReturn(List.of());

        var detail = productService.getDetail(7L);

        assertThat(detail.categoryName()).isEqualTo("连衣裙");
        assertThat(detail.images()).containsExactly("/p7-1.svg", "/p7-2.svg");
        assertThat(detail.attributes()).hasSize(2);
        assertThat(detail.attributes().get(1).name()).isEqualTo("材质");
        assertThat(detail.services()).containsExactly("7天无理由", "运费险");
    }

    @Test
    void detailThrowsNotFoundWhenMissing() {
        when(productRepository.findProduct(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getDetail(404L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("宝贝不存在或已下架")
                .satisfies(error -> assertThat(((BusinessException) error).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void decreaseStockConflictsWhenRepositoryCannotReserve() {
        when(productRepository.decreaseStock(7L, 70L, 2)).thenReturn(false);

        assertThatThrownBy(() -> productService.decreaseStock(7L, new StockChangeRequest(70L, 2)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品库存不足或规格已下架");
    }

    @Test
    void stockChangeRejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> productService.decreaseStock(7L, new StockChangeRequest(70L, 0)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> productService.increaseStock(7L, new StockChangeRequest(null, 1)))
                .isInstanceOf(BusinessException.class);
        verify(productRepository, never()).decreaseStock(eq(7L), eq(70L), anyInt());
    }
}
