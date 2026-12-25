package dev.hoangtuan.shopflow.model.chat;

/** Describe a product to the model; {@code priceRank} 1 is the cheapest candidate. */
public record Candidate(
    long id, String name, String description, String stockStatus, long priceRank) {}
