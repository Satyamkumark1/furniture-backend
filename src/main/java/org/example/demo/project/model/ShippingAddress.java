package org.example.demo.project.model;

import jakarta.persistence.Embeddable;
import lombok.Data;

@Embeddable
@Data
public class ShippingAddress {
    private String fullName;
    private String phoneNumber;
    private String email;
    private String streetAddress;
    private String city;
    private String state;
    private String postalCode;
    private String country = "India";
    private String landmark;

    public String getFormattedAddress() {
        return String.format("%s, %s, %s, %s - %s",
                streetAddress, city, state, postalCode, country);
    }
}