package se.hitract.model;

import java.io.Serializable;

public class OrderItemDtoMS implements Serializable {

    private int quantity;
    private int unitPrice;
    private ProductOfferDtoMS productOffer;

    // Getters and Setters
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getUnitPrice() { return unitPrice; }
    public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

    public ProductOfferDtoMS getProductOffer() { return productOffer; }
    public void setProductOffer(ProductOfferDtoMS productOffer) { this.productOffer = productOffer; }
}