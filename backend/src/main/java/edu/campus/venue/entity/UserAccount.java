package edu.campus.venue.entity;

/** 仅用于登录校验，禁止直接作为接口返回值。 */
public record UserAccount(long id, String username, String passwordHash, String roleCode, long sessionVersion) {}
