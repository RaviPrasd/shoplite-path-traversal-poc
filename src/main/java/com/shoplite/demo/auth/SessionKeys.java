package com.shoplite.demo.auth;

public final class SessionKeys {
    /** Set once, server-side, in AuthController#login. Never written from request data. */
    public static final String ACCOUNT_ID = "ACCOUNT_ID";

    private SessionKeys() {
    }
}
