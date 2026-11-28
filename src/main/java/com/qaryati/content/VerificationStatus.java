package com.qaryati.content;

/**
 * Review state of any village content record.
 * New and edited records start as PENDING until a reviewer verifies or rejects them.
 */
public enum VerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED
}