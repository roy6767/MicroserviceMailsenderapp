package se.hitract.model;

import java.io.Serializable;
import java.util.List;

public class OrderDtoMS implements Serializable {

    private Long orderId;
    private String orderPaidDate; // String preferred for consistent HTML formatting
    private int orderAmount;
    private List<OrderItemDtoMS> orderItems;

    // Getters and Setters
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getOrderPaidDate() { return orderPaidDate; }
    public void setOrderPaidDate(String orderPaidDate) { this.orderPaidDate = orderPaidDate; }

    public int getOrderAmount() { return orderAmount; }
    public void setOrderAmount(int orderAmount) { this.orderAmount = orderAmount; }

    public List<OrderItemDtoMS> getOrderItems() { return orderItems; }
    public void setOrderItems(List<OrderItemDtoMS> orderItems) { this.orderItems = orderItems; }
}