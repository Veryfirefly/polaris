package com.xsdq.polaris.application.procurement.command;

public record SavePurchasePartnerCommand(
        Long id, String name, String contact, String phone, Boolean enabled) {}
