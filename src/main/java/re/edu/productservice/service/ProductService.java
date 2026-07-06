package re.edu.productservice.service;

import java.util.List;
import re.edu.productservice.dto.ProductDTO;

public interface ProductService {

    ProductDTO createProduct(ProductDTO productDTO);
    ProductDTO getProductById(Long id);
    List<ProductDTO> getAllProducts();
    ProductDTO updateProduct(Long id, ProductDTO productDTO);
    void deleteProduct(Long id);
    boolean purchaseProduct(Long id, int quantity);
    void clearProductCache(Long productId);
}