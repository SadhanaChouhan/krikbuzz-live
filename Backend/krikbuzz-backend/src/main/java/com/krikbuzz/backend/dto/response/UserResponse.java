package com.krikbuzz.backend.dto.response;

import com.krikbuzz.backend.enums.Role;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class UserResponse {

    private  Long id;
    private  String name;
    private  String email;
    private  Role role;

}
