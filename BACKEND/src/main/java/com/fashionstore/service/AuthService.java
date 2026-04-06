package com.fashionstore.service;

import com.fashionstore.dto.request.LoginRequest;
import com.fashionstore.dto.request.RegisterRequest;
import com.fashionstore.dto.response.AuthResponse;
import com.fashionstore.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getProfile(String email);
    UserResponse updateProfile(String email, UserResponse request);
    void changePassword(String email, String oldPassword, String newPassword);
}
