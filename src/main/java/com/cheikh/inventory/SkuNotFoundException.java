package com.cheikh.inventory;

public class SkuNotFoundException  extends RuntimeException{

    public SkuNotFoundException(String message) { super(message); }
}
