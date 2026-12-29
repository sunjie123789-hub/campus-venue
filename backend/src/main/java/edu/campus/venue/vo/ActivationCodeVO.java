package edu.campus.venue.vo;

import java.time.LocalDateTime;

public record ActivationCodeVO(String code, LocalDateTime expiresAt) {}
