package com.hiresphere.auth.entity;

/**
 * The three roles in HireSphere (RBAC — FR-AUTH-05).
 *
 * <p>Administrator accounts are never created through public registration (BR-11).
 */
public enum Role {
    STUDENT,
    COMPANY,
    ADMIN
}
