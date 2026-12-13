package com.ecommerce.product_service.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.product_service.dto.ProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.dto.StockUpdateRequest;
import com.ecommerce.product_service.entity.Product;
import com.ecommerce.product_service.entity.ProductStatus;
import com.ecommerce.product_service.exception.DuplicateSkuException;
import com.ecommerce.product_service.exception.InsufficientStockException;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.repository.ProductRepository;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductResponse getProductById(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product Not Found for the Product Id " + productId));
        return mapProductResponse(product);
    }

    public Map<Long, ProductResponse> getProductsByIds(List<Long> productIds) {
        return mapProductductResponseWithId(productRepository.findAllById(productIds));
    }

    public List<ProductResponse> getAllProducts() {
        return mapProductResponseList(productRepository.findAll());
    }

    public List<ProductResponse> getProductsByName(String productName) {
        return mapProductResponseList(productRepository.findByNameIgnoreCase(productName));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest productRequest) {
        ProductResponse productResponse = new ProductResponse();
        Product newProduct = new Product();
        newProduct.setProductStatus(ProductStatus.ACTIVE);
        try {
            productResponse = mapProductResponse(productRepository.save(mapProductObject(newProduct, productRequest)));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMessage().contains("uk_products_sku")) {
                throw new DuplicateSkuException("SKU " + productRequest.getSku() + " already exists");
            } else {
                throw ex;
            }
        }
        return productResponse;
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, ProductRequest productRequest) {
        Product product = productRepository.findById(productId).orElseThrow(() -> new ProductNotFoundException(
                "Can not update the product as the product id is not found, Product ID: " + productId));
        mapProductObject(product, productRequest);
        try {
            productRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMessage().contains("uk_products_sku")) {
                throw new DuplicateSkuException("SKU " + productRequest.getSku()
                        + " is already used by another product");
            } else {
                throw ex;
            }
        }

        return mapProductResponse(product);
    }

    @Transactional
    public void reduceStock(List<StockUpdateRequest> stockUpdateRequestList) {
        List<Long> notReducedList = new ArrayList<>();
        List<Long> reducedList = new ArrayList<>();
        for (StockUpdateRequest stockReduceRequest : stockUpdateRequestList) {
            int reducedRowCount = productRepository.reduceStockQuantity(stockReduceRequest.getProductId(),
                    stockReduceRequest.getQuantity(), Instant.now());
            if (reducedRowCount == 0) {
                notReducedList.add(stockReduceRequest.getProductId());
            } else {
                reducedList.add(stockReduceRequest.getProductId());
            }
        }

        if (!notReducedList.isEmpty()) {
            throw new InsufficientStockException(
                    "Can not reduce the stock of the product(s) either as the product id is not found or stock quantity is lesser than the ordered quantity. Product ID(s): "
                            + notReducedList);
        }

        /*
         * List<Product> products = productRepository.findAllById(reducedList);
         * 
         * List<ProductResponse> productResponses = new ArrayList<>();
         * for (Product product : products) {
         * productResponses.add(mapProductResponse(product));
         * }
         * return productResponses;
         */
    }

    @Transactional
    public void restoreStock(List<StockUpdateRequest> stockRestoreRequestList) {
        for (StockUpdateRequest stockRestoreRequest : stockRestoreRequestList) {
            productRepository.restoreStockQuantity(stockRestoreRequest.getProductId(), stockRestoreRequest.getQuantity(),
                    Instant.now());
        }
    }

    @Transactional
    public void deleteProduct(Long productId) {
        int deletedProductCount = productRepository.deleteProductById(productId);
        if (deletedProductCount == 0) {
            throw new ProductNotFoundException(
                    "Can not delete the product as the product id is not found, Product ID: " + productId);
        }
    }

    private List<ProductResponse> mapProductResponseList(List<Product> productList) {
        List<ProductResponse> productResponseList = new ArrayList<>();
        for (Product product : productList) {
            productResponseList.add(mapProductResponse(product));
        }
        return productResponseList;
    }

    private Map<Long, ProductResponse> mapProductductResponseWithId(List<Product> productList) {
        Map<Long, ProductResponse> productResponseMap = new HashMap<>();
        for (Product product : productList) {
            productResponseMap.put(product.getId(), mapProductResponse(product));
        }
        return productResponseMap;
    }

    private ProductResponse mapProductResponse(Product product) {
        ProductResponse productResponse = new ProductResponse();
        productResponse.setId(product.getId());
        productResponse.setName(product.getName());
        productResponse.setDescription(product.getDescription());
        productResponse.setPrice(product.getPrice());
        productResponse.setStockQuantity(product.getStockQuantity());
        productResponse.setCreatedAt(product.getCreatedAt());
        productResponse.setUpdatedAt(product.getUpdatedAt());
        productResponse.setSku(product.getSku());
        productResponse.setProductStatus(product.getProductStatus());
        return productResponse;
    }

    private Product mapProductObject(Product product, ProductRequest productRequest) {
        product.setName(productRequest.getName());
        product.setDescription(productRequest.getDescription());
        product.setPrice(productRequest.getPrice());
        product.setStockQuantity(productRequest.getStockQuantity());
        product.setSku(productRequest.getSku());
        return product;
    }
}
