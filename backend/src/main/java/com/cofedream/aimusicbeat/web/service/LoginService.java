package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.security.authentication.UniqueCodeAuthenticationToken;
import com.cofedream.aimusicbeat.security.enums.LoginAccountType;
import com.cofedream.aimusicbeat.web.dto.AppLoginUser;
import com.cofedream.aimusicbeat.web.dto.DeviceCodeLoginDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * @date 2025-06-20
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;

    public AppLoginUser login(@Valid DeviceCodeLoginDTO dto) {
        String code = dto.getCode();
        // User authentication
        Authentication authentication;
        try {
            UniqueCodeAuthenticationToken authenticationToken = new UniqueCodeAuthenticationToken(LoginAccountType.DEVICE, dto.getDeviceName(), code);
            // This method will call UserDetailsServiceImpl.loadUserByUsername
            authentication = authenticationManager.authenticate(authenticationToken);
            // } catch (ServiceException e) {
            //     throw e;
        } catch (AccountStatusException e) {
            throw e;
        } catch (BadCredentialsException e) {
            throw new RuntimeException("Invalid code");
        }
        return (AppLoginUser) authentication.getPrincipal();
    }
}
