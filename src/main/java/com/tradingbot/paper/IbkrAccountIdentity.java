package com.tradingbot.paper;

import java.util.Locale;

/**
 * Classifies the account codes IBKR sends in {@code managedAccounts}.
 * Paper account codes begin with {@code DU}. A missing list is unverified.
 * The configured API port is not an account identity.
 */
public final class IbkrAccountIdentity {

    public enum Environment {
        VERIFIED_PAPER,
        LIVE_ACCOUNT,
        UNVERIFIED
    }

    private IbkrAccountIdentity() {
    }

    public static Environment classify(String managedAccounts) {
        if (managedAccounts == null || managedAccounts.isBlank()) {
            return Environment.UNVERIFIED;
        }
        boolean any = false;
        for (String raw : managedAccounts.split(",")) {
            String code = raw.trim();
            if (code.isEmpty()) {
                continue;
            }
            any = true;
            if (!code.toUpperCase(Locale.ROOT).startsWith("DU")) {
                return Environment.LIVE_ACCOUNT;
            }
        }
        return any ? Environment.VERIFIED_PAPER : Environment.UNVERIFIED;
    }
}
