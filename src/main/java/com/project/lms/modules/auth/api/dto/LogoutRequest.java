package com.project.lms.modules.auth.api.dto;

import lombok.*;

import java.io.Serializable;

@Getter
public class LogoutRequest implements Serializable {
    private String refreshToken;
}
