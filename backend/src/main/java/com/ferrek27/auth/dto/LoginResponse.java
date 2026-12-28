package com.ferrek27.auth.dto;

import com.ferrek27.user.dto.UsuarioDTO;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private String token;
    private String tipo;
    private UsuarioDTO usuario;
}
