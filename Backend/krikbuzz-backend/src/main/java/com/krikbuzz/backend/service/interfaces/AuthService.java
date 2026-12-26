package com.krikbuzz.backend.service.interfaces;

import com.krikbuzz.backend.dto.request.LoginRequest;
import com.krikbuzz.backend.dto.request.SignupRequest;
import com.krikbuzz.backend.dto.response.LoginResponse;
import com.krikbuzz.backend.entity.User;

public interface AuthService {

    User signup(SignupRequest request);
    LoginResponse signupWithToken(SignupRequest request);
    LoginResponse login(LoginRequest request);
}
