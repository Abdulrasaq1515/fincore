package com.fincore.fraud;

public record FraudResult(boolean blocked, String reason) {
    public static FraudResult pass() { return new FraudResult(false, null); }
    public static FraudResult block(String reason) { return new FraudResult(true, reason); }
}
