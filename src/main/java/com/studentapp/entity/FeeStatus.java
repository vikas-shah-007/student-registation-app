package com.studentapp.entity;

/**
 * Core Java concept: ENUM
 * Represents the fixed set of states a student's fee payment can be in.
 * Using an enum instead of a raw boolean/string makes the code self-documenting
 * and type-safe (the compiler won't let you assign an invalid value).
 */
public enum FeeStatus {
    PAID,
    UNPAID,
    PARTIALLY_PAID
}
