package re.edu.productservice.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import re.edu.productservice.service.ProductService;

@Service
public class PromotionUpdateListener {

    private static final Logger logger = LoggerFactory.getLogger(PromotionUpdateListener.class);

    @Autowired
    private ProductService productService;

    @KafkaListener(topics = "promotion-updates", groupId = "product-service-group")
    public void handlePromotionUpdate(String productId) {
        logger.info("Received promotion update for product: " + productId);

        // Clear Redis cache for this product
        // This will force the next request to fetch fresh data from database
        productService.clearProductCache(Long.valueOf(productId));

        logger.info("Cleared Redis cache for product: " + productId);
    }
}