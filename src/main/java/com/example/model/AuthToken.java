package com.example.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthToken implements Serializable {
    private String token;
    private String refreshToken;
    private String username;
    private String role;
    private Long expiresIn;
    private Long issuedAt;
}
