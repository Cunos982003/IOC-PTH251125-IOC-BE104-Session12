package re.edu.productservice.service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import re.edu.productservice.dto.ProductDTO;
import re.edu.productservice.model.FlashSaleOrderEvent;
import re.edu.productservice.model.Product;
import re.edu.productservice.repository.ProductRepository;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = Logger.getLogger(ProductServiceImpl.class.getName());

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public ProductDTO createProduct(ProductDTO productDTO) {
        Product product = new Product(
            productDTO.getId(),
            productDTO.getName(),
            productDTO.getDescription(),
            productDTO.getPrice(),
            productDTO.getStock()
        );
        Product savedProduct = productRepository.save(product);
        return convertToDTO(savedProduct);
    }

    @Override
    @Cacheable("products")
    public ProductDTO getProductById(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
        return convertToDTO(product);
    }

    @Override
    public List<ProductDTO> getAllProducts() {
        List<Product> products = productRepository.findAll();
        return products.stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }

    @Override
    @CacheEvict(value = "products", key = "#id")
    public ProductDTO updateProduct(Long id, ProductDTO productDTO) {
        Product existingProduct = productRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        existingProduct.setName(productDTO.getName());
        existingProduct.setDescription(productDTO.getDescription());
        existingProduct.setPrice(productDTO.getPrice());
        existingProduct.setStock(productDTO.getStock());

        Product updatedProduct = productRepository.save(existingProduct);
        return convertToDTO(updatedProduct);
    }

    @Override
    @CacheEvict(value = "products", key = "#id")
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
        productRepository.delete(product);
    }

    @Override
    public boolean purchaseProduct(Long id, int quantity) {
        String lockKey = "lock:product:" + id;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            logger.info("Attempting to acquire lock for product " + id + " with key: " + lockKey);

            // Try to acquire lock with 10 second timeout and 5 second lease time
            if (lock.tryLock(10, 5, TimeUnit.SECONDS)) {
                logger.info("Successfully acquired lock for product " + id + " with key: " + lockKey);

                try {
                    // Get current product state
                    Product product = productRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

                    logger.info("Product " + id + " stock before purchase: " + product.getStock());

                    // Check if sufficient stock is available
                    if (product.getStock() >= quantity) {
                        // Deduct stock
                        product.setStock(product.getStock() - quantity);
                        productRepository.save(product);
                        logger.info("Purchase successful for product " + id + ", new stock: " + product.getStock());

                        // Send event to Kafka for async order processing
                        FlashSaleOrderEvent event = new FlashSaleOrderEvent(id, quantity, null);
                        kafkaTemplate.send("flash-sale-orders", event);
                        logger.info("Sent flash sale order event for product " + id);

                        return true; // Purchase successful
                    } else {
                        logger.info("Purchase failed for product " + id + " - insufficient stock: " + product.getStock() + " < " + quantity);
                        return false; // Not enough stock
                    }
                } finally {
                    // Ensure lock is released even if an exception occurs during stock deduction
                    lock.unlock();
                    logger.info("Lock released for product " + id + " with key: " + lockKey);
                }
            } else {
                // Could not acquire lock within timeout - another request is processing
                logger.info("Failed to acquire lock for product " + id + " - timeout" );
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.info("Interrupted while trying to acquire lock for product " + id);
            return false;
        } finally {
            // Ensure lock is released in case of any unexpected errors
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
                logger.info("Lock forcibly released for product " + id + " with key: " + lockKey);
            }
        }
    }

    @Override
    @CacheEvict(value = "products", key = "#productId")
    public void clearProductCache(Long productId) {
        logger.info("Clearing Redis cache for product: " + productId);
    }

    private ProductDTO convertToDTO(Product product) {
        return new ProductDTO(
            product.getId(),
            product.getName(),
            product.getDescription(),
            product.getPrice(),
            product.getStock()
        );
    }
}