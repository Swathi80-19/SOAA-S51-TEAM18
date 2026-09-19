package com.klef.sdp.service;

import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.entity.User;

public interface UserService {

    User register(User user);

    LoginResponse login(LoginRequest request);

    User getUserByEmail(String email);
}