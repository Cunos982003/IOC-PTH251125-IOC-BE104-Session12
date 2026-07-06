package re.edu.productservice.model;

import java.io.Serializable;

public class FlashSaleOrderEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long productId;
    private Integer quantity;
    private Long orderId;
    private String eventType; // "FLASH_SALE_PURCHASE"

    public FlashSaleOrderEvent() {}

    public FlashSaleOrderEvent(Long productId, Integer quantity, Long orderId) {
        this.productId = productId;
        this.quantity = quantity;
        this.orderId = orderId;
        this.eventType = "FLASH_SALE_PURCHASE";
    }

    // Getters and setters
    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }
}