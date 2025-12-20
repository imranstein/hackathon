package com.kifiya.creditai.entity;

/**
 * User roles for the Credit Tier AI Platform.
 */
public enum Role {
    USER,   // Regular customer - can apply for credit, view own decisions
    AGENT   // Credit agent - can review queue, override decisions, view analytics
}
