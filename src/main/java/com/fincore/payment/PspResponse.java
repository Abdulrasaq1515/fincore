package com.fincore.payment;

public record PspResponse(boolean success, String providerReference, String message) {}
