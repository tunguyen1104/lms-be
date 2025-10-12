package com.project.lms.modules.auth.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@RedisHash(value = "temp_users", timeToLive = 3600)
public class RedisUser implements Serializable {

    @Id
    @Indexed
    String email;
    String fullName;
    String password;
    String role;

    @Indexed
    String verificationToken;
    LocalDateTime createdAt;
    Boolean isGmailAuth;

    @JsonCreator
    public RedisUser(
                     @JsonProperty("email") String email,
                     @JsonProperty("fullName") String fullName,
                     @JsonProperty("password") String password,
                     @JsonProperty("role") String role,
                     @JsonProperty("verificationToken") String verificationToken,
                     @JsonProperty("createdAt") LocalDateTime createdAt,
                     @JsonProperty("isGmailAuth") Boolean isGmailAuth) {

        this.email = email;
        this.fullName = fullName;
        this.password = password;
        this.role = role;
        this.verificationToken = verificationToken;
        this.createdAt = createdAt;
        this.isGmailAuth = isGmailAuth;
    }
}