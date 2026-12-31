
package com.slotsure.dto;

public class PhoneVerificationResponse {

    private String message;

    public PhoneVerificationResponse() {
    }

    public PhoneVerificationResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
