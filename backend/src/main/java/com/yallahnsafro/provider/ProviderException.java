package com.yallahnsafro.provider;

/** Something went wrong while talking to a travel provider (no key, network error, bad answer). */
public class ProviderException extends Exception {
    public ProviderException(String message) { super(message); }
    public ProviderException(String message, Throwable cause) { super(message, cause); }
}
